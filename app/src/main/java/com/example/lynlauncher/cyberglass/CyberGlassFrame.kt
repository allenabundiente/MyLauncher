package com.example.lynlauncher.cyberglass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/**
 * Builds the frame path for a Cyber Glass panel: a rounded rectangle for ROUND, or a rectangle
 * with all four corners cut for NOTCH and ANGLE.
 */
fun cyberFramePath(rect: Rect, corner: String, cut: Float, radius: Float): Path {
    val path = Path()
    if (rect.width <= 0f || rect.height <= 0f) return path
    if (corner == CyberCorners.ROUND) {
        val r = radius.coerceAtMost(minOf(rect.width, rect.height) / 2f)
        path.addRoundRect(RoundRect(rect, CornerRadius(r, r)))
        return path
    }
    val left = rect.left
    val top = rect.top
    val right = rect.right
    val bottom = rect.bottom
    val c = cut.coerceIn(0f, minOf(rect.width, rect.height) / 2f)
    path.moveTo(left + c, top)
    path.lineTo(right - c, top)
    path.lineTo(right, top + c)
    path.lineTo(right, bottom - c)
    path.lineTo(right - c, bottom)
    path.lineTo(left + c, bottom)
    path.lineTo(left, bottom - c)
    path.lineTo(left, top + c)
    path.close()
    return path
}

/**
 * Draws the Cyber Glass decoration over a glass panel with Canvas only: an accent edge with a
 * notched or angled shape, bright corner brackets and optional hazard stripes along the bottom.
 * The glow and stripes soften in performance mode. Works on every Android version because it
 * needs no blur shader; the glass fill under it falls back to a translucent fill when blur is off.
 */
fun Modifier.cyberOverlay(
    style: CyberSurfaceStyle,
    borderEnabled: Boolean = true,
    softGlow: Boolean = true,
    radiusDp: Float = 22f,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    if (w <= 2f || h <= 2f) return@drawWithCache onDrawBehind {}
    val accent = style.accent
    val inset = 1.5.dp.toPx()
    val cut = when (style.corner) {
        CyberCorners.ANGLE -> 16.dp.toPx().coerceAtMost(minOf(w, h) * 0.20f)
        CyberCorners.NOTCH -> 9.dp.toPx().coerceAtMost(minOf(w, h) * 0.12f)
        else -> 0f
    }
    val radius = radiusDp.dp.toPx().coerceAtMost(minOf(w, h) / 2f)
    val frame = cyberFramePath(Rect(inset, inset, w - inset, h - inset), style.corner, cut, radius)
    val showEdge = borderEnabled && CyberBorders.hasEdge(style.border)
    val showHazard = borderEnabled && CyberBorders.hasHazard(style.border)
    val stroke = 1.4.dp.toPx()
    val bracket = 9.dp.toPx().coerceAtMost(minOf(w, h) * 0.18f)
    val cornerSpan = if (style.corner == CyberCorners.ROUND) bracket else cut + bracket
    onDrawBehind {
        if (showEdge) {
            if (softGlow && !style.performance) {
                drawPath(
                    path = frame,
                    color = accent.copy(alpha = 0.18f),
                    style = Stroke(width = stroke * 4f, join = StrokeJoin.Miter),
                )
            }
            val edge = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.95f),
                    accent.copy(alpha = 0.40f),
                    accent.copy(alpha = 0.16f),
                    accent.copy(alpha = 0.60f),
                ),
                start = Offset.Zero,
                end = Offset(w, h),
            )
            drawPath(path = frame, brush = edge, style = Stroke(width = stroke, join = StrokeJoin.Miter))
            val bracketStroke = Stroke(width = stroke * 1.8f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
            val topLeft = Path().apply {
                if (style.corner == CyberCorners.ROUND) {
                    moveTo(inset, inset + cornerSpan)
                    lineTo(inset, inset)
                    lineTo(inset + cornerSpan, inset)
                } else {
                    moveTo(inset, inset + cornerSpan)
                    lineTo(inset, inset + cut)
                    lineTo(inset + cut, inset)
                    lineTo(inset + cornerSpan, inset)
                }
            }
            drawPath(topLeft, color = accent, style = bracketStroke)
            val bottomRight = Path().apply {
                if (style.corner == CyberCorners.ROUND) {
                    moveTo(w - inset, h - inset - cornerSpan)
                    lineTo(w - inset, h - inset)
                    lineTo(w - inset - cornerSpan, h - inset)
                } else {
                    moveTo(w - inset, h - inset - cornerSpan)
                    lineTo(w - inset, h - inset - cut)
                    lineTo(w - inset - cut, h - inset)
                    lineTo(w - inset - cornerSpan, h - inset)
                }
            }
            drawPath(bottomRight, color = accent.copy(alpha = 0.75f), style = bracketStroke)
        }
        if (showHazard) {
            val bandH = 5.dp.toPx().coerceAtMost(h * 0.16f)
            val bandLeft = (w * 0.12f).coerceAtLeast(cut + 8.dp.toPx())
            val bandRight = (w * 0.88f).coerceAtMost(w - cut - 8.dp.toPx())
            if (bandRight - bandLeft > bandH * 2f) {
                val top = h - inset - bandH - 2.dp.toPx()
                val band = Path().apply { addRect(Rect(bandLeft, top, bandRight, top + bandH)) }
                clipPath(band) {
                    drawRect(
                        color = accent.copy(alpha = 0.14f),
                        topLeft = Offset(bandLeft, top),
                        size = Size(bandRight - bandLeft, bandH),
                    )
                    val stripeAlpha = if (style.performance) 0.40f else 0.72f
                    val step = bandH * 1.7f
                    var x = bandLeft - bandH * 2f
                    while (x < bandRight + bandH) {
                        val stripe = Path().apply {
                            moveTo(x, top + bandH)
                            lineTo(x + bandH, top + bandH)
                            lineTo(x + bandH * 2f, top)
                            lineTo(x + bandH, top)
                            close()
                        }
                        drawPath(stripe, color = accent.copy(alpha = stripeAlpha))
                        x += step
                    }
                }
            }
        }
    }
}
