package com.example.lynlauncher.cyberglass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Draws the Cyber Glass decoration over a glass panel with Canvas only: a soft accent wash and
 * top gloss inside the frame, a glowing gradient edge with notched or angled corners, bright
 * corner brackets with two small HUD dots, and a slim hazard stripe band with fading ends.
 * The glow, wash and stripes soften in performance mode. Works on every Android version because
 * it needs no blur shader; the glass fill under it falls back to a translucent fill when blur is off.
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
    val perf = style.performance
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
    val stroke = 1.35.dp.toPx()
    val bracket = 10.dp.toPx().coerceAtMost(minOf(w, h) * 0.18f)
    val cornerSpan = if (style.corner == CyberCorners.ROUND) bracket else cut + bracket
    val innerInset = 3.5.dp.toPx()
    val innerCut = (cut - innerInset * 0.6f).coerceAtLeast(0f)
    val innerRadius = (radius - innerInset).coerceAtLeast(0f)
    val innerFrame = cyberFramePath(
        Rect(inset + innerInset, inset + innerInset, w - inset - innerInset, h - inset - innerInset),
        style.corner,
        innerCut,
        innerRadius,
    )
    // Accent wash in the top-left corner and a faint light gloss along the top edge.
    val washAlpha = if (perf) 0.06f else 0.14f
    val wash = Brush.radialGradient(
        colors = listOf(accent.copy(alpha = washAlpha), accent.copy(alpha = washAlpha * 0.28f), Color.Transparent),
        center = Offset(inset, inset),
        radius = maxOf(w, h) * 0.92f,
    )
    val gloss = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = if (perf) 0.04f else 0.12f), Color.Transparent),
        start = Offset(0f, inset),
        end = Offset(0f, h * 0.40f),
    )
    val edge = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.98f),
            accent.copy(alpha = 0.42f),
            accent.copy(alpha = 0.20f),
            accent.copy(alpha = 0.72f),
        ),
        start = Offset.Zero,
        end = Offset(w, h),
    )
    // Slim hazard band: a rounded capsule with stripes and colors that fade out at both ends.
    val bandH = 4.dp.toPx().coerceAtMost(h * 0.14f)
    val bandLeft = (w * 0.10f).coerceAtLeast(cut + 10.dp.toPx())
    val bandRight = (w * 0.90f).coerceAtMost(w - cut - 10.dp.toPx())
    val bandTop = h - inset - bandH - 3.dp.toPx()
    val bandWidth = bandRight - bandLeft
    val bandBrush = Brush.horizontalGradient(
        colors = listOf(
            accent.copy(alpha = 0f),
            accent.copy(alpha = if (perf) 0.08f else 0.15f),
            accent.copy(alpha = if (perf) 0.08f else 0.15f),
            accent.copy(alpha = 0f),
        ),
        startX = bandLeft,
        endX = bandRight,
    )
    val stripeBrush = Brush.horizontalGradient(
        colors = listOf(
            accent.copy(alpha = 0f),
            accent.copy(alpha = if (perf) 0.34f else 0.68f),
            accent.copy(alpha = if (perf) 0.34f else 0.68f),
            accent.copy(alpha = 0f),
        ),
        startX = bandLeft,
        endX = bandRight,
    )
    val dotInset = 9.dp.toPx()
    val showDots = minOf(w, h) > 72.dp.toPx()
    onDrawBehind {
        // Inner wash and gloss stay inside the frame path, so every corner style matches.
        clipPath(frame) {
            drawRect(brush = wash, topLeft = Offset.Zero, size = Size(w, h))
            drawRect(brush = gloss, topLeft = Offset.Zero, size = Size(w, h * 0.40f))
        }
        if (showEdge) {
            if (softGlow && !perf) {
                drawPath(
                    path = frame,
                    color = accent.copy(alpha = 0.15f),
                    style = Stroke(width = stroke * 6f, join = StrokeJoin.Round),
                )
            }
            drawPath(path = frame, brush = edge, style = Stroke(width = stroke, join = StrokeJoin.Miter))
            drawPath(
                path = innerFrame,
                color = accent.copy(alpha = if (perf) 0.10f else 0.20f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
            )
            val bracketStroke = Stroke(width = stroke * 1.9f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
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
            drawPath(bottomRight, color = accent.copy(alpha = 0.80f), style = bracketStroke)
            if (showDots) {
                val dotR = 1.6.dp.toPx()
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
                    radius = dotR,
                    center = Offset(w - inset - dotInset, inset + dotInset),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
                    radius = dotR,
                    center = Offset(inset + dotInset, h - inset - dotInset),
                )
            }
        }
        if (showHazard && bandWidth > bandH * 2.5f) {
            val capsule = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(bandLeft, bandTop, bandRight, bandTop + bandH),
                        CornerRadius(bandH / 2f, bandH / 2f),
                    ),
                )
            }
            clipPath(capsule) {
                drawRect(brush = bandBrush, topLeft = Offset(bandLeft, bandTop), size = Size(bandWidth, bandH))
                val step = bandH * 2.1f
                var x = bandLeft - bandH * 2f
                while (x < bandRight + bandH) {
                    val stripe = Path().apply {
                        moveTo(x, bandTop + bandH)
                        lineTo(x + bandH * 0.85f, bandTop + bandH)
                        lineTo(x + bandH * 1.85f, bandTop)
                        lineTo(x + bandH, bandTop)
                        close()
                    }
                    drawPath(stripe, brush = stripeBrush)
                    x += step
                }
            }
            // Short bright end ticks on both ends of the band.
            val capW = 2.2.dp.toPx()
            val capColor = accent.copy(alpha = if (perf) 0.35f else 0.78f)
            drawRoundRect(
                color = capColor,
                topLeft = Offset(bandLeft - 1.dp.toPx(), bandTop + bandH * 0.15f),
                size = Size(capW, bandH * 0.7f),
                cornerRadius = CornerRadius(capW, capW),
            )
            drawRoundRect(
                color = capColor,
                topLeft = Offset(bandRight - capW + 1.dp.toPx(), bandTop + bandH * 0.15f),
                size = Size(capW, bandH * 0.7f),
                cornerRadius = CornerRadius(capW, capW),
            )
        }
    }
}
