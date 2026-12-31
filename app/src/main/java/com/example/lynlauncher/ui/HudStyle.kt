package com.example.lynlauncher.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.ThemeStyles
import kotlin.math.min

/**
 * HUD poster backdrop for the HORIZON, SPY SPIDER, T-BOT and KING palettes and custom HUD themes.
 * Draws an oversized headline, thin HUD lines, corner brackets and a barcode. Decorative only:
 * it looks like a printed technical poster, but copies no logo or brand mark.
 */
@Composable
internal fun HudBackdrop(
    palette: LynPalette,
    label: String,
    style: String,
    modifier: Modifier = Modifier,
) {
    if (ThemeStyles.clean(style) != ThemeStyles.HUD) return
    val headline = label.trim().uppercase().ifEmpty { "LYN" }
    // One Paint and typeface reused for every draw of the poster backdrop.
    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.02f
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w < 2f || h < 2f) return@Canvas
        val accent = palette.accentCoral
        val ink = palette.surfaceContrast
        // Thin technical lines: one across the top, one near the lower third, short rulers.
        drawLine(
            color = accent.copy(alpha = 0.55f),
            start = Offset(w * 0.05f, h * 0.07f),
            end = Offset(w * 0.42f, h * 0.07f),
            strokeWidth = 1.4.dp.toPx(),
        )
        drawLine(
            color = ink.copy(alpha = 0.22f),
            start = Offset(w * 0.58f, h * 0.07f),
            end = Offset(w * 0.95f, h * 0.07f),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = accent.copy(alpha = 0.35f),
            start = Offset(w * 0.05f, h * 0.66f),
            end = Offset(w * 0.95f, h * 0.66f),
            strokeWidth = 1.dp.toPx(),
        )
        // Vertical tick ruler along the left edge.
        val tickX = w * 0.04f
        var tickY = h * 0.18f
        var tick = 0
        while (tickY < h * 0.60f && tick < 24) {
            val long = tick % 5 == 0
            drawLine(
                color = ink.copy(alpha = 0.35f),
                start = Offset(tickX, tickY),
                end = Offset(tickX + (if (long) 14.dp.toPx() else 7.dp.toPx()), tickY),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Square,
            )
            tickY += 12.dp.toPx()
            tick += 1
        }
        // Corner brackets.
        val inset = 10.dp.toPx()
        val arm = min(w, h) * 0.05f + 14.dp.toPx()
        val stroke = 2.dp.toPx()
        val bracket = accent.copy(alpha = 0.80f)
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(bracket, Offset(x, y), Offset(x + dx * arm, y), strokeWidth = stroke)
            drawLine(bracket, Offset(x, y), Offset(x, y + dy * arm), strokeWidth = stroke)
        }
        corner(inset, inset, 1f, 1f)
        corner(w - inset, inset, -1f, 1f)
        corner(inset, h - inset, 1f, -1f)
        corner(w - inset, h - inset, -1f, -1f)

        // Oversized headline, scaled to fit the width.
        paint.letterSpacing = 0.02f
        paint.textSize = (w * 0.23f).coerceAtLeast(48f)
        val measured = paint.measureText(headline).coerceAtLeast(1f)
        if (measured > w * 0.90f) paint.textSize *= (w * 0.90f) / measured
        paint.color = accent.copy(alpha = 0.20f).toArgb()
        val baseline = h * 0.34f
        drawContext.canvas.nativeCanvas.drawText(headline, w * 0.05f, baseline, paint)
        // Small technical caption line above the headline.
        paint.textSize = 10.dp.toPx().coerceAtLeast(12f)
        paint.letterSpacing = 0.14f
        paint.color = ink.copy(alpha = 0.72f).toArgb()
        drawContext.canvas.nativeCanvas.drawText("LYN // HUD // ${headline.take(18)}", w * 0.05f, h * 0.115f, paint)

        // Barcode block near the bottom right.
        val barAreaW = (w * 0.26f).coerceIn(90.dp.toPx(), 220.dp.toPx())
        val barH = 16.dp.toPx()
        var x = w - inset - barAreaW - 12.dp.toPx()
        val startX = x
        val endX = w - inset - 12.dp.toPx()
        val barY = h * 0.855f
        var i = 0
        while (x < endX && i < 64) {
            val unit = ((i * 7 + 3) % 5)
            val barW = when (unit) {
                0 -> 1.dp.toPx()
                1 -> 2.5.dp.toPx()
                2 -> 4.dp.toPx()
                3 -> 1.8.dp.toPx()
                else -> 3.dp.toPx()
            }
            if (x + barW > endX) break
            drawRect(
                color = if (i % 4 == 0) accent.copy(alpha = 0.78f) else ink.copy(alpha = 0.72f),
                topLeft = Offset(x, barY),
                size = Size(barW, barH),
            )
            x += barW + (if (unit == 2) 3.dp.toPx() else 2.dp.toPx())
            i += 1
        }
        if (i == 0) drawRect(ink.copy(alpha = 0.6f), Offset(startX, barY), Size(40.dp.toPx(), 2.dp.toPx()))
        // Small block of grid marks above the barcode.
        val markSize = 3.dp.toPx()
        for (row in 0..2) {
            for (col in 0..9) {
                val on = ((row * 3 + col * 5 + 1) % 4) < 2
                if (on) {
                    drawRect(
                        color = ink.copy(alpha = 0.45f),
                        topLeft = Offset(endX - (col + 1) * (markSize + 3.dp.toPx()), barY - 14.dp.toPx() - row * (markSize + 3.dp.toPx())),
                        size = Size(markSize, markSize),
                    )
                }
            }
        }
        // HUD readout tag at the lower left.
        paint.textSize = 9.dp.toPx().coerceAtLeast(11f)
        paint.color = accent.copy(alpha = 0.90f).toArgb()
        drawContext.canvas.nativeCanvas.drawText("SYS // 01", w * 0.05f, h * 0.90f, paint)
    }
}
