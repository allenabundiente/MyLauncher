package com.example.lynlauncher.cyberglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.theme.LocalLynPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** One shortcut in the Cyber Glass radial menu. [code] is the short mark inside the ring node. */
data class CyberRadialItem(
    val code: String,
    val label: String,
    val onSelect: () -> Unit,
    /** True for an on-state quick control, such as torch or Wi-Fi on. Draws the node in the accent. */
    val active: Boolean = false,
)

/** One ring of the radial menu. A menu can hold several rings, such as shortcuts and recents. */
data class CyberRadialPage(
    val name: String,
    val items: List<CyberRadialItem>,
)

/**
 * Cyber Glass radial shortcut menu for Desktop Mode. Works with touch, a mouse and a controller:
 * tap or click a node to open it, tap the dim area or the center to close. A D-pad or arrow key
 * selects the node in that direction from the center, SELECT, A or ENTER opens it and BACK or
 * ESCAPE closes it. Moving the mouse around the ring, or dragging a finger around it, highlights
 * the node in that direction (a real radial pick). L1, R1 or TAB switch rings; the small chips at
 * the bottom do the same on touch. The menu pops in with a short spring. All the chrome (halo,
 * ticks, rings, selected wedge, pointer ray and center disc) is drawn with Canvas and Compose
 * shapes. Nodes use a short spring when selected and have labels for TalkBack. Each new node
 * selection gives a light haptic tick and a short tech beep that follows the active SOUND STYLE.
 * [shape] picks CIRCLE, HEXAGON or OCTAGON for the ring and center. [opacity] fades the menu
 * chrome and backdrop. [size] scales the whole ring, its nodes and labels.
 */
@Composable
fun CyberRadialMenu(
    pages: List<CyberRadialPage>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: String = CyberRadialShapes.CIRCLE,
    opacity: Float = 1f,
    menuSize: Float = 1f,
) {
    val safePages = pages.filter { it.items.isNotEmpty() }
    if (safePages.isEmpty()) return
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val feedback = LocalLynFeedback.current
    val pageCount = safePages.size
    var page by remember(pageCount) { mutableIntStateOf(0) }
    val currentPage = safePages[page.coerceIn(0, pageCount - 1)]
    val items = currentPage.items
    val count = items.size
    var cursor by remember(page, count) { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val pop = remember { Animatable(0f) }
    val pagePop = remember { Animatable(1f) }
    val shapeId = CyberRadialShapes.clean(shape)
    val sides = CyberRadialShapes.sides(shapeId)
    val menuOpacity = opacity.takeIf { it.isFinite() }?.coerceIn(0.35f, 1f) ?: 1f
    val sizeScale = menuSize.takeIf { it.isFinite() }?.coerceIn(0.75f, 1.35f) ?: 1f
    val closeMenu: () -> Unit = {
        feedback?.radialClose()
        onDismiss()
    }

    LaunchedEffect(Unit) {
        feedback?.radialOpen()
        runCatching { pop.animateTo(1f, CyberMotion.springSpec()) }
    }
    LaunchedEffect(page) {
        runCatching {
            pagePop.snapTo(0.92f)
            pagePop.animateTo(1f, CyberMotion.springSpec())
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focus.requestFocus() }
    }

    // A new selection gives one light haptic tick and a short tech beep.
    val selectNode: (Int) -> Unit = { index ->
        val next = index.coerceIn(0, count - 1)
        if (next != cursor) {
            cursor = next
            feedback?.radialTick()
        }
    }
    // Select the node closest to a compass direction. 0 degrees is right, 90 is down.
    val pickDirection: (Float) -> Unit = { targetDeg ->
        val sweep = 360f / count
        var best = 0
        var bestDiff = Float.MAX_VALUE
        for (i in 0 until count) {
            val itemDeg = -90f + i * sweep
            val diff = abs(((itemDeg - targetDeg + 540f) % 360f) - 180f)
            if (diff < bestDiff) {
                bestDiff = diff
                best = i
            }
        }
        selectNode(best)
    }
    val switchPage: (Int) -> Unit = { delta ->
        if (pageCount > 1) {
            page = ((page + delta) % pageCount + pageCount) % pageCount
            feedback?.radialSwitch()
        }
    }
    val openSelected: () -> Unit = { items[cursor.coerceIn(0, count - 1)].onSelect() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        pickDirection(0f)
                        true
                    }
                    Key.DirectionDown -> {
                        pickDirection(90f)
                        true
                    }
                    Key.DirectionLeft -> {
                        pickDirection(180f)
                        true
                    }
                    Key.DirectionUp -> {
                        pickDirection(-90f)
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.ButtonA -> {
                        openSelected()
                        true
                    }
                    Key.ButtonL1 -> {
                        switchPage(-1)
                        true
                    }
                    Key.ButtonR1, Key.Tab -> {
                        switchPage(1)
                        true
                    }
                    Key.Back, Key.Escape -> {
                        closeMenu()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            // Radial pointer pick: the node in the direction of the mouse hover or finger drag
            // lights up, so the ring follows the pointer direction. Events pass to children.
            .pointerInput(count, page, sizeScale) {
                val density = this
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.lastOrNull() ?: continue
                        val active = event.type == PointerEventType.Move ||
                            event.type == PointerEventType.Enter ||
                            event.type == PointerEventType.Press
                        if (!active) continue
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = change.position.x - cx
                        val dy = change.position.y - cy
                        val dist = hypot(dx, dy)
                        val minSide = minOf(size.width, size.height).toFloat()
                        val innerPx = with(density) { 86.dp.toPx() } * sizeScale
                        val ringPx = with(density) { 168.dp.toPx() } * sizeScale
                        val innerCut = minOf(minSide * 0.16f, innerPx) * 0.9f
                        val outerCut = minOf(minSide * 0.33f, ringPx) * 1.9f
                        if (dist < innerCut || dist > outerCut) continue
                        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        val sweep = 360f / count
                        var best = 0
                        var bestDiff = Float.MAX_VALUE
                        for (i in 0 until count) {
                            val itemDeg = -90f + i * sweep
                            val diff = abs(((itemDeg - deg + 540f) % 360f) - 180f)
                            if (diff < bestDiff) {
                                bestDiff = diff
                                best = i
                            }
                        }
                        if (best != cursor) {
                            cursor = best
                            feedback?.radialTick()
                        }
                    }
                }
            },
    ) {
        // Dim backdrop with a soft radial falloff. A tap outside the ring closes the menu.
        val dim = (0.58f * pop.value.coerceIn(0f, 1f) * menuOpacity)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { closeMenu() } },
        ) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = dim * 0.62f),
                        Color.Black.copy(alpha = dim),
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = maxOf(size.width, size.height) * 0.62f,
                ),
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = pop.value.coerceIn(0f, 1.08f)
                    alpha = pop.value.coerceIn(0f, 1f)
                    val s = (0.70f + 0.30f * p) * pagePop.value
                    scaleX = s
                    scaleY = s
                    rotationZ = (1f - pop.value.coerceIn(0f, 1.1f)) * -14f
                },
        ) {
            val density = LocalDensity.current
            val minSide = minOf(maxWidth, maxHeight)
            val radius = minOf(minSide * 0.33f, 168.dp) * sizeScale
            val nodeSize = 62.dp * (0.85f + 0.15f * sizeScale)
            val innerRadius = minOf(minSide * 0.16f, 86.dp) * sizeScale
            val radiusPx = with(density) { radius.toPx() }
            val nodePx = with(density) { nodeSize.toPx() }
            val sweep = 360f / count
            val cursorDeg = -90f + cursor * sweep
            val chrome = menuOpacity
            val nodeAlpha = (0.5f + 0.5f * menuOpacity).coerceIn(0f, 1f)
            val centerFill = (0.45f + 0.55f * menuOpacity).coerceIn(0f, 1f)
            val centerShape: Shape = remember(sides) {
                if (sides <= 0) {
                    CircleShape
                } else {
                    GenericShape { area, _ ->
                        val cx = area.width / 2f
                        val cy = area.height / 2f
                        val r = minOf(area.width, area.height) / 2f
                        for (i in 0 until sides) {
                            val a = Math.toRadians(-90.0 + i * 360.0 / sides)
                            val x = cx + cos(a).toFloat() * r
                            val y = cy + sin(a).toFloat() * r
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                }
            }

            // Halo, ticks, rings, selected wedge, pointer ray and center disc with Canvas.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerPx = with(density) { innerRadius.toPx() }
                val cAngle = cursorDeg * PI / 180.0
                val cDir = Offset(cos(cAngle).toFloat(), sin(cAngle).toFloat())
                val cPerp = Offset(-cDir.y, cDir.x)

                // Soft halo behind the ring.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f * chrome),
                            accent.copy(alpha = 0.06f * chrome),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radiusPx * 1.55f,
                    ),
                    radius = radiusPx * 1.55f,
                    center = center,
                )
                // Compass-style ticks around the outside of the ring.
                val tickInner = radiusPx * 1.16f + 5.dp.toPx()
                val ticks = 48
                for (i in 0 until ticks) {
                    val a = (i * 360.0 / ticks) * PI / 180.0
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    val major = i % 4 == 0
                    drawLine(
                        color = accent.copy(alpha = (if (major) 0.55f else 0.22f) * chrome),
                        start = center + dir * tickInner,
                        end = center + dir * (tickInner + (if (major) 8.dp else 4.dp).toPx()),
                        strokeWidth = (if (major) 1.6.dp else 1.dp).toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Dashed inner guide ring or polygon.
                if (sides > 0) {
                    drawPath(
                        path = polygonPath(center, radiusPx * 0.60f, sides, -90f),
                        color = accent.copy(alpha = 0.30f * chrome),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 7.dp.toPx())),
                        ),
                    )
                } else {
                    drawCircle(
                        color = accent.copy(alpha = 0.30f * chrome),
                        radius = radiusPx * 0.60f,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 7.dp.toPx())),
                        ),
                    )
                }
                // Selected sector: a soft wedge with a brighter core.
                if (sides > 0) {
                    drawPath(
                        path = polygonSectorPath(center, radiusPx, sides, -90f, cursorDeg - sweep / 2f, sweep),
                        color = accent.copy(alpha = 0.17f * chrome),
                    )
                    drawPath(
                        path = polygonSectorPath(center, radiusPx, sides, -90f, cursorDeg - sweep / 4f, sweep / 2f),
                        color = accent.copy(alpha = 0.13f * chrome),
                    )
                } else {
                    drawArc(
                        color = accent.copy(alpha = 0.17f * chrome),
                        startAngle = cursorDeg - sweep / 2f,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                        size = Size(radiusPx * 2f, radiusPx * 2f),
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.13f * chrome),
                        startAngle = cursorDeg - sweep / 4f,
                        sweepAngle = sweep / 2f,
                        useCenter = true,
                        topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                        size = Size(radiusPx * 2f, radiusPx * 2f),
                    )
                }
                // Spokes from the center to the ring.
                for (i in 0 until count) {
                    val deg = -90f + i * sweep
                    val angle = deg * PI / 180.0
                    val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    val edge = if (sides > 0) {
                        polygonEdgePoint(center, deg, radiusPx, sides, -90f)
                    } else {
                        center + dir * radiusPx
                    }
                    val edgeDist = hypot(edge.x - center.x, edge.y - center.y)
                    drawLine(
                        color = accent.copy(alpha = (if (i == cursor) 0.85f else 0.22f) * chrome),
                        start = center + dir * (innerPx + 2.dp.toPx()),
                        end = center + dir * (edgeDist - nodePx / 2f - 4.dp.toPx()),
                        strokeWidth = (if (i == cursor) 2.2.dp else 1.2.dp).toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Ring: soft track, sweep-gradient rim and the selected arc segment.
                if (sides > 0) {
                    drawPath(
                        path = polygonPath(center, radiusPx, sides, -90f),
                        color = accent.copy(alpha = 0.08f * chrome),
                        style = Stroke(width = 18.dp.toPx(), join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = polygonPath(center, radiusPx, sides, -90f),
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.90f * chrome),
                                accent.copy(alpha = 0.35f * chrome),
                                accent.copy(alpha = 0.75f * chrome),
                            ),
                            start = center - Offset(radiusPx, radiusPx),
                            end = center + Offset(radiusPx, radiusPx),
                        ),
                        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = polygonArcPath(center, radiusPx, sides, -90f, cursorDeg - sweep * 0.36f, sweep * 0.72f),
                        color = accent.copy(alpha = chrome),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                } else {
                    drawCircle(
                        color = accent.copy(alpha = 0.08f * chrome),
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 18.dp.toPx()),
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.90f * chrome),
                                accent.copy(alpha = 0.25f * chrome),
                                accent.copy(alpha = 0.75f * chrome),
                                accent.copy(alpha = 0.28f * chrome),
                                accent.copy(alpha = 0.90f * chrome),
                            ),
                            center = center,
                        ),
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawArc(
                        color = accent.copy(alpha = chrome),
                        startAngle = cursorDeg - sweep * 0.36f,
                        sweepAngle = sweep * 0.72f,
                        useCenter = false,
                        topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                        size = Size(radiusPx * 2f, radiusPx * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                // Pointer ray and arrow toward the selected node.
                val ringEdge = if (sides > 0) {
                    polygonEdgePoint(center, cursorDeg, radiusPx, sides, -90f)
                } else {
                    center + cDir * radiusPx
                }
                val ringDist = hypot(ringEdge.x - center.x, ringEdge.y - center.y)
                val rayEnd = center + cDir * (ringDist - nodePx / 2f - 12.dp.toPx())
                val rayStart = center + cDir * (innerPx + 7.dp.toPx())
                drawLine(
                    color = accent.copy(alpha = 0.55f * chrome),
                    start = rayStart,
                    end = rayEnd,
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val arrowBack = rayEnd - cDir * 8.dp.toPx()
                drawLine(
                    color = accent.copy(alpha = chrome),
                    start = rayEnd,
                    end = arrowBack + cPerp * 5.dp.toPx(),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accent.copy(alpha = chrome),
                    start = rayEnd,
                    end = arrowBack - cPerp * 5.dp.toPx(),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Center disc: deep panel, top light sheen, sweep rim and dashed inner ring.
                if (sides > 0) {
                    val centerPath = polygonPath(center, innerPx, sides, -90f)
                    drawPath(centerPath, color = palette.surfaceContrast.copy(alpha = centerFill))
                    clipPath(centerPath) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.10f * chrome), Color.Transparent),
                                center = center + Offset(0f, -innerPx * 0.35f),
                                radius = innerPx,
                            ),
                            radius = innerPx,
                            center = center,
                        )
                    }
                    drawPath(
                        path = centerPath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.85f * chrome),
                                accent.copy(alpha = 0.35f * chrome),
                                accent.copy(alpha = 0.80f * chrome),
                            ),
                            start = center - Offset(innerPx, innerPx),
                            end = center + Offset(innerPx, innerPx),
                        ),
                        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = polygonPath(center, innerPx * 0.87f, sides, -90f),
                        color = accent.copy(alpha = 0.38f * chrome),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx())),
                        ),
                    )
                } else {
                    drawCircle(
                        color = palette.surfaceContrast.copy(alpha = centerFill),
                        radius = innerPx,
                        center = center,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.10f * chrome), Color.Transparent),
                            center = center + Offset(0f, -innerPx * 0.35f),
                            radius = innerPx,
                        ),
                        radius = innerPx,
                        center = center,
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.85f * chrome),
                                accent.copy(alpha = 0.35f * chrome),
                                accent.copy(alpha = 0.80f * chrome),
                                accent.copy(alpha = 0.35f * chrome),
                                accent.copy(alpha = 0.85f * chrome),
                            ),
                            center = center,
                        ),
                        radius = innerPx,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.38f * chrome),
                        radius = innerPx * 0.87f,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx())),
                        ),
                    )
                }
            }

            items.forEachIndexed { index, item ->
                val angle = (-90.0 + index * sweep) * PI / 180.0
                val dx = (cos(angle) * radiusPx).toFloat() - nodePx / 2f
                val dy = (sin(angle) * radiusPx).toFloat() - nodePx / 2f
                val chosen = index == cursor
                val scale by animateFloatAsState(
                    targetValue = if (chosen) 1.16f else 1f,
                    animationSpec = CyberMotion.springSpec(),
                    label = "cyberRadialNode",
                )
                val nodeFill = when {
                    chosen -> Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.38f * nodeAlpha),
                            accent.copy(alpha = nodeAlpha),
                        ),
                    )
                    item.active -> Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.86f * nodeAlpha),
                            accent.copy(alpha = 0.58f * nodeAlpha),
                        ),
                    )
                    else -> Brush.linearGradient(
                        colors = listOf(
                            palette.surfaceSecondary.copy(alpha = 0.94f * nodeAlpha),
                            palette.surfaceContrast.copy(alpha = 0.98f * nodeAlpha),
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
                        .size(nodeSize)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(brush = nodeFill, shape = CircleShape)
                        .border(
                            width = when {
                                chosen -> 2.6.dp
                                item.active -> 2.dp
                                else -> 1.4.dp
                            },
                            color = when {
                                chosen -> Color.White.copy(alpha = 0.70f)
                                item.active -> accent.copy(alpha = 0.95f)
                                else -> accent.copy(alpha = 0.55f)
                            },
                            shape = CircleShape,
                        )
                        .semantics {
                            contentDescription = "${item.label} shortcut"
                            selected = chosen
                        }
                        .clickable(onClickLabel = "Open ${item.label}") {
                            if (cursor != index) selectNode(index) else feedback?.radialTick()
                            item.onSelect()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.code,
                        color = if (chosen || item.active) palette.textOnLight else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                    )
                }
            }

            // Center disc: shows the ring name and the selected shortcut, and closes on tap.
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(innerRadius * 2f - 8.dp)
                    .clip(centerShape)
                    .clickable(onClickLabel = "Close radial menu") { closeMenu() }
                    .semantics { contentDescription = "Radial menu. Tap to close." },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (pageCount > 1) "RADIAL ${page + 1}/$pageCount" else "RADIAL",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(22.dp)
                        .height(1.5.dp)
                        .background(accent.copy(alpha = 0.65f), RoundedCornerShape(999.dp)),
                )
                Text(
                    text = items[cursor.coerceIn(0, count - 1)].label,
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Text(
                    text = if (pageCount > 1) "HOVER · TAP · L1 R1" else "HOVER · TAP · ENTER",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }

            // Touch ring switcher. Controller and keyboard users use L1, R1 or TAB.
            if (pageCount > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceContrast.copy(alpha = 0.94f * (0.6f + 0.4f * menuOpacity)))
                        .border(1.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadialPageChip(label = "‹", description = "Previous ring") { switchPage(-1) }
                    Text(
                        text = currentPage.name,
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                    )
                    RadialPageChip(label = "›", description = "Next ring") { switchPage(1) }
                }
            }
        }
    }
}

/** Builds a regular polygon path with one vertex at [offsetDeg]. */
private fun polygonPath(center: Offset, radius: Float, sides: Int, offsetDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val a = Math.toRadians(offsetDeg + i * 360.0 / sides)
        val x = center.x + cos(a).toFloat() * radius
        val y = center.y + sin(a).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Point on the polygon edge along [angleDeg] from the center. */
private fun polygonEdgePoint(center: Offset, angleDeg: Float, radius: Float, sides: Int, offsetDeg: Float): Offset {
    val step = 2.0 * PI / sides
    val offset = Math.toRadians(offsetDeg.toDouble())
    val theta = Math.toRadians(angleDeg.toDouble())
    val edgeIndex = floor((theta - offset) / step)
    val normal = offset + (edgeIndex + 0.5) * step
    val delta = theta - normal
    val apothem = radius * cos(PI / sides).toFloat()
    val fit = cos(delta).toFloat()
    val dist = if (abs(fit) < 0.0001f) radius else apothem / fit
    return Offset(center.x + cos(theta).toFloat() * dist, center.y + sin(theta).toFloat() * dist)
}

/** Open path that follows the polygon edge from [startDeg] through [sweepDeg]. */
private fun polygonArcPath(
    center: Offset,
    radius: Float,
    sides: Int,
    offsetDeg: Float,
    startDeg: Float,
    sweepDeg: Float,
    steps: Int = 24,
): Path {
    val path = Path()
    for (i in 0..steps) {
        val p = polygonEdgePoint(center, startDeg + sweepDeg * i / steps, radius, sides, offsetDeg)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    return path
}

/** Closed wedge from the center out to the polygon edge. */
private fun polygonSectorPath(
    center: Offset,
    radius: Float,
    sides: Int,
    offsetDeg: Float,
    startDeg: Float,
    sweepDeg: Float,
    steps: Int = 24,
): Path {
    val path = Path()
    path.moveTo(center.x, center.y)
    for (i in 0..steps) {
        val p = polygonEdgePoint(center, startDeg + sweepDeg * i / steps, radius, sides, offsetDeg)
        path.lineTo(p.x, p.y)
    }
    path.close()
    return path
}

@Composable
private fun RadialPageChip(label: String, description: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.18f))
            .semantics { contentDescription = description }
            .clickable(onClickLabel = description) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            maxLines = 1,
        )
    }
}
