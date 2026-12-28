package com.example.lynlauncher.cyberglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.theme.LocalLynPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** One shortcut in the Cyber Glass radial menu. [code] is the short mark inside the ring node. */
data class CyberRadialItem(
    val code: String,
    val label: String,
    val onSelect: () -> Unit,
)

/**
 * Cyber Glass radial shortcut menu for Desktop Mode. Works with touch and with a controller:
 * tap a node to open it, tap the dim area or the center to close. A D-pad moves the selection
 * around the ring, SELECT or ENTER opens it and BACK or ESCAPE closes it.
 * All the chrome (ring, spokes, wedge and nodes) is drawn with Canvas and Compose shapes.
 */
@Composable
fun CyberRadialMenu(
    items: List<CyberRadialItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val count = items.size
    var selected by remember(count) { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val quarter = ((count + 2) / 4).coerceAtLeast(1)

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focus.requestFocus() }
    }

    val move: (Int) -> Unit = { step -> selected = ((selected + step) % count + count) % count }
    val openSelected: () -> Unit = { items[selected.coerceIn(0, count - 1)].onSelect() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight, Key.DirectionDown -> {
                        move(quarter)
                        true
                    }
                    Key.DirectionLeft, Key.DirectionUp -> {
                        move(-quarter)
                        true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        openSelected()
                        true
                    }
                    Key.Back, Key.Escape -> {
                        onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
    ) {
        // Dim backdrop: a tap outside the ring closes the menu.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val minSide = minOf(maxWidth, maxHeight)
            val radius = minOf(minSide * 0.33f, 168.dp)
            val nodeSize = 58.dp
            val innerRadius = minOf(minSide * 0.16f, 86.dp)
            val radiusPx = with(density) { radius.toPx() }
            val nodePx = with(density) { nodeSize.toPx() }

            // Ring, spokes, selected wedge and the center disc, all drawn with Canvas.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerPx = with(density) { innerRadius.toPx() }
                drawCircle(
                    color = accent.copy(alpha = 0.14f),
                    radius = radiusPx,
                    center = center,
                    style = Stroke(width = 16.dp.toPx()),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.6f),
                    radius = radiusPx,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                for (i in 0 until count) {
                    val angle = (-90.0 + i * 360.0 / count) * PI / 180.0
                    val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    if (i == selected) {
                        drawArc(
                            color = accent.copy(alpha = 0.2f),
                            startAngle = (Math.toDegrees(angle) - 360.0 / count / 2).toFloat(),
                            sweepAngle = (360.0 / count).toFloat(),
                            useCenter = true,
                            topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                            size = Size(radiusPx * 2f, radiusPx * 2f),
                        )
                    }
                    drawLine(
                        color = accent.copy(alpha = if (i == selected) 0.9f else 0.25f),
                        start = Offset(center.x + dir.x * innerPx, center.y + dir.y * innerPx),
                        end = Offset(center.x + dir.x * radiusPx, center.y + dir.y * radiusPx),
                        strokeWidth = (if (i == selected) 2.6.dp else 1.2.dp).toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = palette.surfaceContrast,
                    radius = innerPx,
                    center = center,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
                    radius = innerPx,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.35f),
                    radius = innerPx * 0.72f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            items.forEachIndexed { index, item ->
                val angle = (-90.0 + index * 360.0 / count) * PI / 180.0
                val dx = (cos(angle) * radiusPx).toFloat() - nodePx / 2f
                val dy = (sin(angle) * radiusPx).toFloat() - nodePx / 2f
                val chosen = index == selected
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(
                            if (chosen) accent else palette.surfaceContrast.copy(alpha = 0.92f),
                        )
                        .border(
                            width = if (chosen) 2.dp else 1.5.dp,
                            color = if (chosen) accent else accent.copy(alpha = 0.55f),
                            shape = CircleShape,
                        )
                        .clickable(onClickLabel = "Open ${item.label}") { item.onSelect() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.code,
                        color = if (chosen) palette.textOnLight else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                    )
                }
            }

            // Center disc: shows the selected shortcut and closes on tap.
            val centerShape = CircleShape
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(innerRadius * 2f - 6.dp)
                    .clip(centerShape)
                    .clickable(onClickLabel = "Close radial menu") { onDismiss() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                Text(
                    text = "RADIAL",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                )
                Text(
                    text = items[selected.coerceIn(0, count - 1)].label,
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Text(
                    text = "TAP OR ENTER",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
    }
}
