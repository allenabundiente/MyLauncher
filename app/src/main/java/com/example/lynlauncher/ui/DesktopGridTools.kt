package com.example.lynlauncher.ui

import com.example.lynlauncher.plugin.DesktopItem
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets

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
