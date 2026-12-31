package com.example.lynlauncher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.lynlauncher.plugin.DesktopItem
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.DockFolder
import com.example.lynlauncher.plugin.FolderSpec

/** Saved desktop layout before an edit, so one UNDO chip can put it back. */
internal data class DesktopUndo(
    val label: String,
    val grid: List<DesktopItem>,
    val widgets: List<DesktopWidget>,
    val folders: List<FolderSpec>,
    val dockPins: List<String>?,
    val dockFolders: List<DockFolder>,
)

/** Holds the last desktop edit snapshot for the UNDO chip. */
internal class DesktopUndoStore {
    var snapshot by mutableStateOf<DesktopUndo?>(null)
        private set

    fun push(
        label: String,
        grid: List<DesktopItem>,
        widgets: List<DesktopWidget>,
        folders: List<FolderSpec>,
        dockPins: List<String>?,
        dockFolders: List<DockFolder>,
    ) {
        snapshot = DesktopUndo(label, grid, widgets, folders, dockPins, dockFolders)
    }

    fun dismiss() {
        snapshot = null
    }

    fun take(): DesktopUndo? {
        val current = snapshot
        snapshot = null
        return current
    }
}

private const val WIDGET_GAP = 0.004f

/** True when [candidate] shares area with another widget. */
internal fun widgetOverlaps(candidate: DesktopWidget, widgets: List<DesktopWidget>): Boolean =
    widgets.any { other ->
        other.id != candidate.id &&
            candidate.x + WIDGET_GAP < other.x + other.w &&
            other.x + WIDGET_GAP < candidate.x + candidate.w &&
            candidate.y + WIDGET_GAP < other.y + other.h &&
            other.y + WIDGET_GAP < candidate.y + candidate.h
    }

/**
 * Uses the snapped move spot when it is free. When another widget is in the way, picks the
 * nearest free grid spot. Returns [current] when no free spot exists.
 */
internal fun moveWidgetWithoutOverlap(
    current: DesktopWidget,
    desired: DesktopWidget,
    widgets: List<DesktopWidget>,
    cols: Int,
    rows: Int,
): DesktopWidget {
    if (!widgetOverlaps(desired, widgets)) return desired
    if (cols <= 0 || rows <= 0) return current
    val xs = ArrayList<Float>()
    for (col in 0..cols) {
        val x = col / cols.toFloat()
        if (x + desired.w <= 1.0001f) xs.add(x)
    }
    val maxX = (1f - desired.w).coerceAtLeast(0f)
    if (xs.none { kotlin.math.abs(it - maxX) < 0.0001f }) xs.add(maxX)
    val ys = ArrayList<Float>()
    for (row in 0..rows) {
        val y = row / rows.toFloat()
        if (y + desired.h <= 1.0001f) ys.add(y)
    }
    val maxY = (1f - desired.h).coerceAtLeast(0f)
    if (ys.none { kotlin.math.abs(it - maxY) < 0.0001f }) ys.add(maxY)
    var best: DesktopWidget? = null
    var bestDist = Float.MAX_VALUE
    for (y in ys) {
        for (x in xs) {
            val moved = desired.copy(x = x.coerceIn(0f, maxX), y = y.coerceIn(0f, maxY))
            if (widgetOverlaps(moved, widgets)) continue
            val dx = moved.x - desired.x
            val dy = moved.y - desired.y
            val dist = dx * dx + dy * dy
            if (dist < bestDist) {
                bestDist = dist
                best = moved
            }
        }
    }
    return best ?: current
}

/** Keeps the resized widget only when it does not cover another widget. */
internal fun resizeWidgetWithoutOverlap(
    current: DesktopWidget,
    desired: DesktopWidget,
    widgets: List<DesktopWidget>,
): DesktopWidget = if (widgetOverlaps(desired, widgets)) current else desired

/** Packs widgets in reading order on free grid spots, with no overlap where there is room. */
internal fun tidyWidgets(widgets: List<DesktopWidget>, cols: Int, rows: Int): List<DesktopWidget> {
    if (widgets.isEmpty() || cols <= 0 || rows <= 0) return widgets
    val ordered = widgets.sortedWith(compareBy<DesktopWidget> { it.y }.thenBy { it.x })
    val placed = ArrayList<DesktopWidget>()
    var changed = false
    ordered.forEach { widget ->
        val w = snapWidgetGridSize(widget.w, DesktopWidgets.MIN_W, 1f, cols)
        val h = snapWidgetGridSize(widget.h, DesktopWidgets.MIN_H, 1f, rows)
        val maxX = (1f - w).coerceAtLeast(0f)
        val maxY = (1f - h).coerceAtLeast(0f)
        var spot: DesktopWidget? = null
        outer@ for (row in 0..rows) {
            for (col in 0..cols) {
                val x = (col / cols.toFloat()).coerceAtMost(maxX)
                val y = (row / rows.toFloat()).coerceAtMost(maxY)
                val candidate = widget.copy(x = x, y = y, w = w, h = h)
                if (widgetOverlaps(candidate, placed)) continue
                spot = candidate
                break@outer
            }
        }
        val chosen = spot
        if (chosen != null) {
            placed.add(chosen)
            if (chosen != widget) changed = true
        } else {
            placed.add(widget)
        }
    }
    if (!changed) return widgets
    val byId = placed.associateBy { it.id }
    return widgets.map { byId[it.id] ?: it }
}

/**
 * Moves desktop icons that sit outside the current grid into free cells near their old place.
 * Items that already fit are not changed. Items stay out of the grid when it is full.
 */
internal fun fitGridToBounds(items: List<DesktopItem>, cols: Int, rows: Int): List<DesktopItem> {
    if (cols <= 0 || rows <= 0) return items
    val inside = items.map { it.col in 0 until cols && it.row in 0 until rows }
    val occupied = HashSet<Int>()
    items.forEachIndexed { index, item ->
        if (inside[index]) occupied.add(item.row * cols + item.col)
    }
    var changed = false
    val out = items.toMutableList()
    items.forEachIndexed { index, item ->
        if (inside[index]) return@forEachIndexed
        val anchorCol = item.col.coerceIn(0, cols - 1)
        val anchorRow = item.row.coerceIn(0, rows - 1)
        var best: Pair<Int, Int>? = null
        var bestDist = Int.MAX_VALUE
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                if (row * cols + col in occupied) continue
                val dist = (col - anchorCol) * (col - anchorCol) + (row - anchorRow) * (row - anchorRow)
                if (dist < bestDist) {
                    bestDist = dist
                    best = col to row
                }
            }
        }
        val free = best
        if (free != null) {
            occupied.add(free.second * cols + free.first)
            out[index] = item.copy(col = free.first, row = free.second)
            changed = true
        }
    }
    return if (changed) out else items
}

/** Snaps widget bounds to the current icon grid when the grid columns or rows change. */
internal fun fitWidgetsToGrid(widgets: List<DesktopWidget>, cols: Int, rows: Int): List<DesktopWidget> {
    if (cols <= 0 || rows <= 0) return widgets
    val out = widgets.map { widget ->
        val w = snapWidgetGridSize(widget.w, DesktopWidgets.MIN_W, 1f, cols)
        val h = snapWidgetGridSize(widget.h, DesktopWidgets.MIN_H, 1f, rows)
        val x = snapWidgetGridAxis(widget.x, w, cols)
        val y = snapWidgetGridAxis(widget.y, h, rows)
        if (x == widget.x && y == widget.y && w == widget.w && h == widget.h) {
            widget
        } else {
            widget.copy(x = x, y = y, w = w, h = h)
        }
    }
    return if (out == widgets) widgets else out
}
