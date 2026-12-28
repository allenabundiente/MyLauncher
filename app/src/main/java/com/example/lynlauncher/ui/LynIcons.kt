package com.example.lynlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Line icons for the shell controls. They follow the palette tint, so every preset fits. */
@Composable
fun TabIcon(
    tab: LynTab,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 21.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.085f).coerceAtLeast(1.2.dp.toPx())
        val st = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            LynTab.HOME -> {
                val roof = Path().apply {
                    moveTo(s * 0.14f, s * 0.46f)
                    lineTo(s * 0.50f, s * 0.15f)
                    lineTo(s * 0.86f, s * 0.46f)
                }
                val body = Path().apply {
                    moveTo(s * 0.24f, s * 0.42f)
                    lineTo(s * 0.24f, s * 0.82f)
                    lineTo(s * 0.76f, s * 0.82f)
                    lineTo(s * 0.76f, s * 0.42f)
                }
                drawPath(roof, tint, style = st)
                drawPath(body, tint, style = st)
                drawLine(
                    color = tint,
                    start = Offset(s * 0.50f, s * 0.82f),
                    end = Offset(s * 0.50f, s * 0.58f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            LynTab.APPS -> {
                val gap = s * 0.10f
                val cell = (s * 0.78f - gap) / 2f
                val origin = s * 0.11f
                val r = CornerRadius(cell * 0.30f, cell * 0.30f)
                for (cx in 0..1) {
                    for (cy in 0..1) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(origin + cx * (cell + gap), origin + cy * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = r,
                            style = st,
                        )
                    }
                }
            }
            LynTab.MEDIA -> {
                val play = Path().apply {
                    moveTo(s * 0.30f, s * 0.18f)
                    lineTo(s * 0.84f, s * 0.50f)
                    lineTo(s * 0.30f, s * 0.82f)
                    close()
                }
                drawPath(play, tint, style = st)
            }
            LynTab.SYS -> {
                drawLine(tint, Offset(s * 0.16f, s * 0.50f), Offset(s * 0.84f, s * 0.50f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.36f, s * 0.28f), Offset(s * 0.36f, s * 0.72f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.64f, s * 0.20f), Offset(s * 0.64f, s * 0.80f), stroke, StrokeCap.Round)
            }
            LynTab.GAME -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(s * 0.09f, s * 0.27f),
                    size = Size(s * 0.82f, s * 0.46f),
                    cornerRadius = CornerRadius(s * 0.26f, s * 0.26f),
                    style = st,
                )
                drawLine(tint, Offset(s * 0.27f, s * 0.50f), Offset(s * 0.43f, s * 0.50f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.35f, s * 0.42f), Offset(s * 0.35f, s * 0.58f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = s * 0.042f, center = Offset(s * 0.64f, s * 0.45f))
                drawCircle(tint, radius = s * 0.042f, center = Offset(s * 0.72f, s * 0.55f))
            }
            LynTab.CONFIG -> {
                drawLine(tint, Offset(s * 0.14f, s * 0.27f), Offset(s * 0.86f, s * 0.27f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = s * 0.085f, center = Offset(s * 0.62f, s * 0.27f))
                drawLine(tint, Offset(s * 0.14f, s * 0.50f), Offset(s * 0.86f, s * 0.50f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = s * 0.085f, center = Offset(s * 0.36f, s * 0.50f))
                drawLine(tint, Offset(s * 0.14f, s * 0.73f), Offset(s * 0.86f, s * 0.73f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = s * 0.085f, center = Offset(s * 0.66f, s * 0.73f))
            }
        }
    }
}

@Composable
fun SearchGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 15.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        drawCircle(
            color = tint,
            radius = s * 0.27f,
            center = Offset(s * 0.42f, s * 0.42f),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = tint,
            start = Offset(s * 0.62f, s * 0.62f),
            end = Offset(s * 0.86f, s * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun PrevGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val tri = Path().apply {
            moveTo(s * 0.58f, s * 0.22f)
            lineTo(s * 0.18f, s * 0.50f)
            lineTo(s * 0.58f, s * 0.78f)
            close()
        }
        drawPath(tri, tint)
        drawLine(tint, Offset(s * 0.76f, s * 0.22f), Offset(s * 0.76f, s * 0.78f), stroke, StrokeCap.Round)
    }
}

@Composable
fun NextGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val tri = Path().apply {
            moveTo(s * 0.42f, s * 0.22f)
            lineTo(s * 0.82f, s * 0.50f)
            lineTo(s * 0.42f, s * 0.78f)
            close()
        }
        drawPath(tri, tint)
        drawLine(tint, Offset(s * 0.24f, s * 0.22f), Offset(s * 0.24f, s * 0.78f), stroke, StrokeCap.Round)
    }
}

@Composable
fun PlayPauseGlyph(playing: Boolean, tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        if (playing) {
            val bar = s * 0.16f
            val r = CornerRadius(bar * 0.35f, bar * 0.35f)
            drawRoundRect(tint, topLeft = Offset(s * 0.26f, s * 0.20f), size = Size(bar, s * 0.60f), cornerRadius = r)
            drawRoundRect(tint, topLeft = Offset(s * 0.58f, s * 0.20f), size = Size(bar, s * 0.60f), cornerRadius = r)
        } else {
            val tri = Path().apply {
                moveTo(s * 0.28f, s * 0.16f)
                lineTo(s * 0.84f, s * 0.50f)
                lineTo(s * 0.28f, s * 0.84f)
                close()
            }
            drawPath(tri, tint)
        }
    }
}

@Composable
fun CloseGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 14.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.15f).coerceAtLeast(1.4.dp.toPx())
        drawLine(tint, Offset(s * 0.24f, s * 0.24f), Offset(s * 0.76f, s * 0.76f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(s * 0.76f, s * 0.24f), Offset(s * 0.24f, s * 0.76f), stroke, StrokeCap.Round)
    }
}

@Composable
fun ResizeGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.12f).coerceAtLeast(1.3.dp.toPx())
        drawLine(tint, Offset(s * 0.24f, s * 0.76f), Offset(s * 0.76f, s * 0.24f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(s * 0.48f, s * 0.24f), Offset(s * 0.76f, s * 0.24f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(s * 0.76f, s * 0.24f), Offset(s * 0.76f, s * 0.52f), stroke, StrokeCap.Round)
    }
}

@Composable
fun BatteryGlyph(
    percent: Int?,
    tint: Color,
    levelColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 20.dp,
    height: Dp = 11.dp,
) {
    Canvas(modifier = modifier.size(width, height)) {
        val w = size.width
        val h = size.height
        val stroke = 1.3.dp.toPx()
        val bodyW = w * 0.86f
        val corner = CornerRadius(h * 0.28f, h * 0.28f)
        drawRoundRect(
            color = tint.copy(alpha = 0.8f),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(bodyW - stroke, h - stroke),
            cornerRadius = corner,
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.8f),
            topLeft = Offset(bodyW + stroke * 0.3f, h * 0.32f),
            size = Size((w - bodyW - stroke * 0.3f).coerceAtLeast(1f), h * 0.36f),
            cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
        )
        val level = ((percent ?: 0) / 100f).coerceIn(0f, 1f)
        if (level > 0f) {
            val inset = stroke * 1.7f
            val fillW = ((bodyW - inset * 2f) * level).coerceAtLeast(1.5f)
            drawRoundRect(
                color = levelColor,
                topLeft = Offset(inset, inset),
                size = Size(fillW, (h - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(h * 0.16f, h * 0.16f),
            )
        }
    }
}

/** Wi-Fi arcs over a dot, for the desktop menu bar. */
@Composable
fun WifiGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 14.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.12f).coerceAtLeast(1.2.dp.toPx())
        val st = Stroke(width = stroke, cap = StrokeCap.Round)
        val center = Offset(s * 0.5f, s * 0.80f)
        for (i in 1..3) {
            val r = s * (0.16f + i * 0.17f)
            drawArc(
                color = tint,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = st,
            )
        }
        drawCircle(tint, radius = s * 0.075f, center = center)
    }
}

/** Bluetooth rune drawn from lines, for the desktop menu bar. */
@Composable
fun BluetoothGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 13.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.12f).coerceAtLeast(1.2.dp.toPx())
        val st = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(s * 0.22f, s * 0.32f)
            lineTo(s * 0.78f, s * 0.68f)
            lineTo(s * 0.50f, s * 0.90f)
            lineTo(s * 0.50f, s * 0.10f)
            lineTo(s * 0.78f, s * 0.32f)
            lineTo(s * 0.22f, s * 0.68f)
        }
        drawPath(path, tint, style = st)
    }
}

/** Small chevron for menu buttons. */
@Composable
fun ChevronGlyph(down: Boolean, tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 10.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.18f).coerceAtLeast(1.2.dp.toPx())
        val path = Path().apply {
            if (down) {
                moveTo(s * 0.15f, s * 0.32f)
                lineTo(s * 0.50f, s * 0.68f)
                lineTo(s * 0.85f, s * 0.32f)
            } else {
                moveTo(s * 0.15f, s * 0.68f)
                lineTo(s * 0.50f, s * 0.32f)
                lineTo(s * 0.85f, s * 0.68f)
            }
        }
        drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Simple folder outline for desktop folder tiles. */
/** Window control: minimize, a short line low in the square. */
@Composable
fun MinimizeGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 12.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.14f).coerceAtLeast(1.3.dp.toPx())
        drawLine(tint, Offset(s * 0.20f, s * 0.72f), Offset(s * 0.80f, s * 0.72f), stroke, StrokeCap.Round)
    }
}

/** Window control: maximize, an open square outline. */
@Composable
fun MaximizeGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 12.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.12f).coerceAtLeast(1.2.dp.toPx())
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.18f, s * 0.18f),
            size = Size(s * 0.64f, s * 0.64f),
            cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
            style = Stroke(width = stroke),
        )
    }
}

/** Window control: restore from maximized, two overlapping square outlines. */
@Composable
fun RestoreGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 12.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.1.dp.toPx())
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.14f, s * 0.34f),
            size = Size(s * 0.52f, s * 0.52f),
            cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.34f, s * 0.14f),
            size = Size(s * 0.52f, s * 0.52f),
            cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
            style = Stroke(width = stroke),
        )
    }
}

/** Three slider lines: opens the desktop quick controls. */
@Composable
fun ControlsGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 14.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val ys = floatArrayOf(0.24f, 0.50f, 0.76f)
        val knobs = floatArrayOf(0.64f, 0.36f, 0.58f)
        ys.forEachIndexed { i, y ->
            drawLine(tint, Offset(s * 0.12f, s * y), Offset(s * 0.88f, s * y), stroke, StrokeCap.Round)
            drawCircle(tint, radius = s * 0.10f, center = Offset(s * knobs[i], s * y))
        }
    }
}

@Composable
fun FolderGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 24.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.09f).coerceAtLeast(1.2.dp.toPx())
        val st = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(s * 0.12f, s * 0.28f)
            lineTo(s * 0.42f, s * 0.28f)
            lineTo(s * 0.52f, s * 0.40f)
            lineTo(s * 0.88f, s * 0.40f)
            lineTo(s * 0.88f, s * 0.80f)
            lineTo(s * 0.12f, s * 0.80f)
            close()
        }
        drawPath(path, tint, style = st)
    }
}

/** Dock shortcut: native home, a house outline. */
@Composable
fun HomeGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val st = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val roof = Path().apply {
            moveTo(s * 0.12f, s * 0.48f)
            lineTo(s * 0.50f, s * 0.14f)
            lineTo(s * 0.88f, s * 0.48f)
        }
        val body = Path().apply {
            moveTo(s * 0.22f, s * 0.44f)
            lineTo(s * 0.22f, s * 0.86f)
            lineTo(s * 0.78f, s * 0.86f)
            lineTo(s * 0.78f, s * 0.44f)
        }
        drawPath(roof, tint, style = st)
        drawPath(body, tint, style = st)
        drawLine(tint, Offset(s * 0.50f, s * 0.86f), Offset(s * 0.50f, s * 0.60f), stroke, StrokeCap.Round)
    }
}

/** Dock shortcut: native recent apps, two overlapping cards. */
@Composable
fun RecentsGlyph(tint: Color, modifier: Modifier = Modifier, iconSize: Dp = 16.dp) {
    Canvas(modifier = modifier.size(iconSize)) {
        val s = size.minDimension
        val stroke = (s * 0.11f).coerceAtLeast(1.2.dp.toPx())
        val r = CornerRadius(s * 0.10f, s * 0.10f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.14f, s * 0.32f),
            size = Size(s * 0.54f, s * 0.54f),
            cornerRadius = r,
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.32f, s * 0.14f),
            size = Size(s * 0.54f, s * 0.54f),
            cornerRadius = r,
            style = Stroke(width = stroke),
        )
    }
}
