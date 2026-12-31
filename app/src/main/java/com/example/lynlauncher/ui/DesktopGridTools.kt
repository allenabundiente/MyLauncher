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

/** Number of desktop edit snapshots that stay available for UNDO. */
private const val MAX_UNDO_STEPS = 5

/** Holds the last desktop edit snapshots for the UNDO chip. */
internal class DesktopUndoStore {
    private var snapshots by mutableStateOf<List<DesktopUndo>>(emptyList())

    /** Most recent snapshot, or null when the stack is empty. */
    val snapshot: DesktopUndo?
        get() = snapshots.lastOrNull()

    fun push(
        label: String,
        grid: List<DesktopItem>,
        widgets: List<DesktopWidget>,
        folders: List<FolderSpec>,
        dockPins: List<String>?,
        dockFolders: List<DockFolder>,
    ) {
        val next = DesktopUndo(label, grid, widgets, folders, dockPins, dockFolders)
        snapshots = (snapshots + next).takeLast(MAX_UNDO_STEPS)
    }

    fun dismiss() {
        snapshots = emptyList()
    }

    fun take(): DesktopUndo? {
        val current = snapshots.lastOrNull() ?: return null
        snapshots = snapshots.dropLast(1)
        return current
    }
}

/** Stable key for a desktop grid item. */
internal fun desktopItemKey(item: DesktopItem): String = item.kind + ":" + item.ref

/** Multi-select state for desktop icon edit mode. */
internal class DesktopSelectionStore {
    var active by mutableStateOf(false)
        private set
    var selected by mutableStateOf<Set<String>>(emptySet())
        private set

    fun start(initial: String? = null) {
        active = true
        selected = initial?.let { setOf(it) } ?: emptySet()
    }

    fun toggle(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun selectAll(keys: Collection<String>) {
        if (active) selected = keys.toSet()
    }

    fun selectNone() {
        selected = emptySet()
    }

    fun clear() {
        active = false
        selected = emptySet()
    }
}

/**
 * Moves every selected icon by the same cell offset as the dragged icon. Selected icons keep
 * their shape. Unselected icons in the way move to the nearest free cells. Returns null when
 * the move cannot fit, so the caller can leave the grid as it is.
 */
internal fun moveGridSelection(
    items: List<DesktopItem>,
    selectedKeys: Set<String>,
    from: DesktopItem,
    targetCol: Int,
    targetRow: Int,
    cols: Int,
    rows: Int,
): List<DesktopItem>? {
    if (cols <= 0 || rows <= 0 || desktopItemKey(from) !in selectedKeys) return null
    val selected = items.filter {
        desktopItemKey(it) in selectedKeys && it.col in 0 until cols && it.row in 0 until rows
    }
    if (selected.isEmpty()) return null
    val minCol = selected.minOf { it.col }
    val maxCol = selected.maxOf { it.col }
    val minRow = selected.minOf { it.row }
    val maxRow = selected.maxOf { it.row }
    val dc = (targetCol - from.col).coerceIn(-minCol, cols - 1 - maxCol)
    val dr = (targetRow - from.row).coerceIn(-minRow, rows - 1 - maxRow)
    if (dc == 0 && dr == 0) return null
    val targets = selected.associate { desktopItemKey(it) to (it.col + dc to it.row + dr) }
    val targetCells = targets.values.toHashSet()
    val occupied = HashSet(targetCells)
    // Unselected items that stay put reserve their cells before displaced items move.
    items.forEach { item ->
        if (desktopItemKey(item) in targets) return@forEach
        val cell = item.col to item.row
        if (cell !in targetCells && cell.first in 0 until cols && cell.second in 0 until rows) occupied.add(cell)
    }
    val placed = HashMap<String, DesktopItem>()
    for (item in items) {
        val key = desktopItemKey(item)
        val target = targets[key]
        if (target != null) {
            placed[key] = item.copy(col = target.first, row = target.second)
            continue
        }
        val cell = item.col to item.row
        if (cell in targetCells) {
            var best: Pair<Int, Int>? = null
            var bestDist = Int.MAX_VALUE
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    val free = col to row
                    if (free in occupied) continue
                    val dist = (col - item.col) * (col - item.col) + (row - item.row) * (row - item.row)
                    if (dist < bestDist) {
                        bestDist = dist
                        best = free
                    }
                }
            }
            val free = best ?: return null
            occupied.add(free)
            placed[key] = item.copy(col = free.first, row = free.second)
        } else {
            if (cell.first in 0 until cols && cell.second in 0 until rows) occupied.add(cell)
            placed[key] = item
        }
    }
    return items.map { placed[desktopItemKey(it)] ?: it }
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
/**
 * Returns [desired] when free, else the nearest free grid spot for the same widget size.
 * Returns null when no free spot holds the widget.
 */
internal fun freeWidgetSpot(
    desired: DesktopWidget,
    widgets: List<DesktopWidget>,
    cols: Int,
    rows: Int,
): DesktopWidget? {
    if (!widgetOverlaps(desired, widgets)) return desired
    if (cols <= 0 || rows <= 0) return null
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
    return best
}

/** Uses the snapped move spot when it is free, else the nearest free grid spot, else [current]. */
internal fun moveWidgetWithoutOverlap(
    current: DesktopWidget,
    desired: DesktopWidget,
    widgets: List<DesktopWidget>,
    cols: Int,
    rows: Int,
): DesktopWidget = freeWidgetSpot(desired, widgets, cols, rows) ?: current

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

/**
 * Snaps widget bounds to the current icon grid when the grid columns or rows change.
 * Widgets keep their reading order. A widget that overlaps an earlier widget moves to the
 * nearest free grid cell. When the grid is full it stays at its snapped cell.
 */
internal fun fitWidgetsToGrid(widgets: List<DesktopWidget>, cols: Int, rows: Int): List<DesktopWidget> {
    if (cols <= 0 || rows <= 0 || widgets.isEmpty()) return widgets
    val ordered = widgets.sortedWith(compareBy<DesktopWidget> { it.y }.thenBy { it.x })
    val placed = ArrayList<DesktopWidget>(ordered.size)
    val byId = HashMap<String, DesktopWidget>()
    for (widget in ordered) {
        val w = snapWidgetGridSize(widget.w, DesktopWidgets.MIN_W, 1f, cols)
        val h = snapWidgetGridSize(widget.h, DesktopWidgets.MIN_H, 1f, rows)
        val x = snapWidgetGridAxis(widget.x, w, cols)
        val y = snapWidgetGridAxis(widget.y, h, rows)
        val snapped = if (x == widget.x && y == widget.y && w == widget.w && h == widget.h) {
            widget
        } else {
            widget.copy(x = x, y = y, w = w, h = h)
        }
        val target = freeWidgetSpot(snapped, placed, cols, rows) ?: snapped
        placed.add(target)
        byId[widget.id] = target
    }
    val out = widgets.map { byId[it.id] ?: it }
    return if (out == widgets) widgets else out
}
