package com.example.rigellauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.plugin.AppOverrides
import com.example.rigellauncher.theme.LocalRigelEffects
import com.example.rigellauncher.theme.LocalRigelPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Searchable grid of all launchable apps.
 * When [focusRequest] grows, the search field takes focus and the keyboard opens (dock CMD key).
 * Long press an icon and drag to reorder the grid. The order is saved and survives restarts.
 * A long press without a drag still opens the app action menu. Search hides drag-to-reorder.
 */
@Composable
fun AppListScreen(
    viewModel: AppListViewModel,
    modifier: Modifier = Modifier,
    focusRequest: Int = 0,
    onAppLongPress: (AppEntry) -> Unit = {},
) {
    val palette = LocalRigelPalette.current
    val effects = LocalRigelEffects.current
    val apps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val dragState = remember { AppGridDragState() }
    val latestApps = rememberUpdatedState(apps)
    val latestOnAppLongPress = rememberUpdatedState(onAppLongPress)
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val reorderEnabled = query.isBlank()
    val latestReorderEnabled = rememberUpdatedState(reorderEnabled)
    val actionSlop = with(density) { 8.dp.toPx() }

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    // Auto-scroll the grid while a tile is held near the top or bottom edge.
    LaunchedEffect(dragState.key) {
        if (dragState.key == null) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        val maxStep = with(density) { 14.dp.toPx() }
        while (isActive) {
            val draggingKey = dragState.key
            if (draggingKey == null || dragState.settling) break
            val height = gridSize.height
            if (height > 0 && latestReorderEnabled.value) {
                val y = dragState.pointer.y
                val upDepth = ((edge - y) / edge).coerceIn(0f, 1f)
                val downDepth = ((y - (height - edge)) / edge).coerceIn(0f, 1f)
                val step = when {
                    upDepth > 0f -> -maxStep * upDepth
                    downDepth > 0f -> maxStep * downDepth
                    else -> 0f
                }
                if (step != 0f) {
                    gridState.scrollBy(step)
                    val reordered = updateGridHoverTarget(dragState, gridState) { next ->
                        viewModel.applyVisibleOrder(next)
                    }
                    if (!reordered) {
                        gridState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.key == draggingKey }
                            ?.let { dragState.slotTopLeft = it.offset.toViewportOffset() }
                    }
                }
            }
            delay(16L)
        }
    }

    // Ends the drag: snap to the slot, save the order, or open the app actions menu for a plain long press.
    val finishDrag: (AppEntry) -> Unit = { app ->
        val draggedKey = dragState.key
        if (draggedKey != null) {
            val plainLongPress = !dragState.didReorder && dragState.movedDistance <= actionSlop
            if (plainLongPress) {
                val current = dragState.workingApps.firstOrNull { appKey(it) == draggedKey } ?: app
                dragState.stop()
                latestOnAppLongPress.value(current)
            } else {
                val reordered = dragState.didReorder
                val slot = dragState.slotTopLeft
                if (reordered) viewModel.commitAppOrder()
                dragState.settling = true
                scope.launch {
                    val target = if (reordered) {
                        slot
                    } else {
                        gridState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.key == draggedKey }
                            ?.offset?.toViewportOffset() ?: slot
                    }
                    val start = dragState.topLeft
                    if (start != target) {
                        Animatable(start, Offset.VectorConverter).animateTo(
                            targetValue = target,
                            animationSpec = if (effects.shortFades) {
                                tween(durationMillis = 110)
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                )
                            },
                        ) {
                            dragState.topLeft = value
                        }
                    }
                    dragState.stop()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 12.dp),
    ) {
        Column {
            Text(
                text = "APP INDEX",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${apps.size.toString().padStart(2, '0')} FOUND",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
        }
        Spacer(Modifier.height(14.dp))

        SearchPill(
            value = query,
            onValueChange = viewModel::onQueryChange,
            focusRequester = focusRequester,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (query.isBlank()) "NO LAUNCHABLE APPS FOUND" else "NO MATCH FOR \"${query.trim()}\"",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 96.dp),
                    state = gridState,
                    userScrollEnabled = !dragState.active,
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { gridSize = it.size },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(
                        items = apps,
                        key = { AppOverrides.key(it.packageName, it.activityName) },
                    ) { app ->
                        val key = appKey(app)
                        val dragging = dragState.key == key
                        val interactionSource = remember { MutableInteractionSource() }
                        AppTile(
                            app = app,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                    placementSpec = if (effects.shortFades) {
                                        tween(durationMillis = 110)
                                    } else {
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        )
                                    },
                                )
                                .then(
                                    if (dragging) {
                                        Modifier.graphicsLayer { alpha = 0f }
                                    } else {
                                        Modifier
                                    },
                                )
                                .semantics {
                                    role = Role.Button
                                    onClick(label = "Open ${app.label}") {
                                        viewModel.launch(app)
                                        true
                                    }
                                    onLongClick(label = "App actions") {
                                        latestOnAppLongPress.value(app)
                                        true
                                    }
                                },
                            gestureModifier = Modifier.appGridItemGestures(
                                appKey = key,
                                interactionSource = interactionSource,
                                canReorder = reorderEnabled,
                                onTap = { viewModel.launch(app) },
                                onLongPress = { latestOnAppLongPress.value(app) },
                                onDragStart = { localOffset ->
                                    if (dragState.key == null) {
                                        val info = gridState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == key }
                                        if (info != null) {
                                            dragState.start(
                                                key = key,
                                                origin = info.offset.toViewportOffset(),
                                                grab = localOffset,
                                                size = info.size,
                                                apps = latestApps.value,
                                            )
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                },
                                onDrag = { delta ->
                                    if (dragState.key == key) {
                                        dragState.dragBy(delta)
                                        updateGridHoverTarget(dragState, gridState) { next ->
                                            viewModel.applyVisibleOrder(next)
                                        }
                                    }
                                },
                                onDragEnd = { finishDrag(app) },
                                onDragCancel = {
                                    if (dragState.key == key) {
                                        val restore = dragState.initialApps
                                        dragState.stop()
                                        if (restore.isNotEmpty()) viewModel.applyVisibleOrder(restore)
                                    }
                                },
                            ),
                        )
                    }
                }

                DraggedAppOverlay(dragState = dragState, apps = apps)
            }
        }
    }
}

/** The lifted tile. It follows the pointer with graphicsLayer and sits over the grid. */
@Composable
private fun DraggedAppOverlay(
    dragState: AppGridDragState,
    apps: List<AppEntry>,
) {
    val key = dragState.key ?: return
    val size = dragState.tileSize
    if (size == IntSize.Zero) return
    val app = apps.firstOrNull { appKey(it) == key } ?: return
    val density = LocalDensity.current
    val width = with(density) { size.width.toDp() }
    val height = with(density) { size.height.toDp() }
    val x = dragState.topLeft.x
    val y = dragState.topLeft.y
    AppTile(
        app = app,
        elevation = 22.dp,
        modifier = Modifier
            .size(width, height)
            .graphicsLayer {
                translationX = x
                translationY = y
                scaleX = 1.06f
                scaleY = 1.06f
            },
    )
}

@Composable
private fun SearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = ">",
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
        Spacer(Modifier.size(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = "SEARCH APPS",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                ),
                cursorBrush = SolidColor(palette.accentAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        if (value.isNotEmpty()) {
            Text(
                text = "CLEAR",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onValueChange("") }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun AppTile(
    app: AppEntry,
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp,
    gestureModifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = elevation)
            .then(gestureModifier)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(iconShape)
                .background(palette.surfacePrimary),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = icon
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(iconShape),
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = palette.textOnLight,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.label,
            color = palette.textOnDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
