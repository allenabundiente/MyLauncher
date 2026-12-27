package com.example.lynlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.ControllerPromptInput
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynDesign
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Searchable index of all launchable apps.
 * When [focusRequest] grows, the search field takes focus and the keyboard opens (dock CMD key).
 * Layout comes from CONFIG: GRID (drag to reorder), WATERFALL (staggered tiles) and CAROUSEL (console style).
 * Icons can be turned off for title tiles with a theme color fill. PERFORMANCE mode always uses titles only.
 * Long press an app opens its action menu. Tap opens the app.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListScreen(
    viewModel: AppListViewModel,
    modifier: Modifier = Modifier,
    focusRequest: Int = 0,
    onAppLongPress: (AppEntry) -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val design = LocalLynDesign.current
    val clean = LocalLynClean.current
    val apps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var searchActive by remember { mutableStateOf(false) }
    val firstResultFocus = remember { FocusRequester() }
    var exitSearchTick by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val gridState = rememberPageLazyGrid("apps")
    val waterfallState = rememberPageLazyStaggeredGrid("apps")
    val carouselState = rememberPageLazyList("apps")
    val dragState = remember { AppGridDragState() }
    val latestApps = rememberUpdatedState(apps)
    val latestOnAppLongPress = rememberUpdatedState(onAppLongPress)
    val bridge = LocalControllerBridge.current
    val bridgeOwner = remember { Any() }
    var focusedApp by remember { mutableStateOf<AppEntry?>(null) }
    // Leaves the search field, hides the keyboard and focuses the first result tile.
    val exitSearch: () -> Boolean = exit@{
        if (!searchActive) return@exit false
        searchActive = false
        keyboard?.hide()
        focusManager.clearFocus()
        exitSearchTick += 1
        true
    }
    SideEffect {
        bridge.setContext(
            bridgeOwner,
            context@{
                val target = focusedApp
                if (target != null) {
                    latestOnAppLongPress.value(target)
                    true
                } else {
                    false
                }
            },
        )
        bridge.setBack(bridgeOwner, back@{ exitSearch() })
    }
    DisposableEffect(bridge, bridgeOwner) {
        onDispose {
            bridge.setContext(bridgeOwner, null)
            bridge.setBack(bridgeOwner, null)
        }
    }
    BackHandler(enabled = searchActive) { exitSearch() }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val reorderEnabled = query.isBlank()
    val latestReorderEnabled = rememberUpdatedState(reorderEnabled)
    val actionSlop = with(density) { 8.dp.toPx() }
    val layout = AppIndexLayouts.clean(design.appIndexLayout)
    val gridColumns = GridColumns.clean(design.gridColumns)
    // Titles only when the user turns icons off, or in PERFORMANCE mode.
    val titlesOnly = !design.appIndexShowIcons || effects.performance

    // Only an explicit search action opens the search field. A normal tab switch keeps it closed.
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) searchActive = true
    }

    LaunchedEffect(searchActive) {
        if (searchActive) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    // After search, focus the first app that the query shows.
    LaunchedEffect(exitSearchTick) {
        if (exitSearchTick == 0) return@LaunchedEffect
        val hasResult = latestApps.value.isNotEmpty()
        if (hasResult) {
            runCatching {
                when (layout) {
                    AppIndexLayouts.WATERFALL -> waterfallState.scrollToItem(0)
                    AppIndexLayouts.CAROUSEL -> carouselState.scrollToItem(0)
                    else -> gridState.scrollToItem(0)
                }
            }
        }
        withFrameNanos { }
        withFrameNanos { }
        val target = if (hasResult) firstResultFocus else focusRequester
        runCatching { target.requestFocus() }
    }

    // Clear a drag when the layout changes, so no lifted tile stays on screen.
    LaunchedEffect(layout) {
        if (dragState.active) {
            dragState.stop()
            gridState.scrollToItem(0)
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
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = event.nativeKeyEvent.keyCode
                if (code != android.view.KeyEvent.KEYCODE_DPAD_UP && code != android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                    return@onPreviewKeyEvent false
                }
                val focused = focusedApp ?: return@onPreviewKeyEvent false
                if (dragState.active || layout == AppIndexLayouts.CAROUSEL) return@onPreviewKeyEvent false
                val index = apps.indexOfFirst { appKey(it) == appKey(focused) }
                if (index < 0) return@onPreviewKeyEvent false
                val down = code == android.view.KeyEvent.KEYCODE_DPAD_DOWN
                if (layout == AppIndexLayouts.WATERFALL) {
                    val visible = waterfallState.layoutInfo.visibleItemsInfo
                    if (visible.isEmpty()) return@onPreviewKeyEvent false
                    val atEdge = if (down) index >= visible.last().index - 2 else index <= visible.first().index + 2
                    if (!atEdge) return@onPreviewKeyEvent false
                    val amount = with(density) { 160.dp.toPx() }
                    scope.launch { waterfallState.scrollBy(if (down) amount else -amount) }
                    return@onPreviewKeyEvent true
                }
                val info = gridState.layoutInfo
                val visible = info.visibleItemsInfo
                if (visible.isEmpty()) return@onPreviewKeyEvent false
                // Scroll the grid when focus is on the first or last visible row, so controller users can reach every app.
                val cols = gridColumns.coerceAtLeast(1)
                val atEdge = if (down) {
                    index > visible.last().index - cols
                } else {
                    index < visible.first().index + cols
                }
                if (!atEdge) return@onPreviewKeyEvent false
                val amount = info.viewportSize.height * 0.6f
                scope.launch { gridState.scrollBy(if (down) amount else -amount) }
                true
            }
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 12.dp),
    ) {
        if (!clean.hideTitles || !clean.hideSubtitles) {
            Column {
                if (!clean.hideTitles) {
                    Text(
                        text = "APP INDEX",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp,
                    )
                }
                if (!clean.hideSubtitles) {
                    if (!clean.hideTitles) Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${apps.size.toString().padStart(2, '0')} FOUND · ${AppIndexLayouts.label(layout)}" +
                            if (titlesOnly) " · TITLES ONLY" else "",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        SearchPill(
            value = query,
            onValueChange = viewModel::onQueryChange,
            active = searchActive,
            onActivate = { searchActive = true },
            focusRequester = focusRequester,
            onSearchFocus = { focusedApp = null },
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
                val backKey = LocalKeyMappings.current.actionLabel(ControlActions.BACK)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (query.isBlank()) "NO LAUNCHABLE APPS FOUND" else "NO MATCH FOR \"${query.trim()}\"",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "PRESS $backKey TO GO BACK",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            when (layout) {
                AppIndexLayouts.WATERFALL -> WaterfallApps(
                    apps = apps,
                    columns = gridColumns,
                    state = waterfallState,
                    titlesOnly = titlesOnly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onLaunch = viewModel::launch,
                    onLongPress = { latestOnAppLongPress.value(it) },
                    onFocus = { focusedApp = it },
                    onBlur = { if (focusedApp == it) focusedApp = null },
                    firstFocusRequester = firstResultFocus,
                )

                AppIndexLayouts.CAROUSEL -> CarouselApps(
                    apps = apps,
                    state = carouselState,
                    titlesOnly = titlesOnly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onLaunch = viewModel::launch,
                    onLongPress = { latestOnAppLongPress.value(it) },
                    onFocus = { focusedApp = it },
                    onBlur = { if (focusedApp == it) focusedApp = null },
                    firstFocusRequester = firstResultFocus,
                )

                else -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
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
                            val index = apps.indexOf(app).coerceAtLeast(0)
                            val dragging = dragState.key == key
                            val interactionSource = remember { MutableInteractionSource() }
                            AppTile(
                                app = app,
                                titlesOnly = titlesOnly,
                                accent = tileAccent(index, palette.accentCoral, palette.accentAmber, palette.accentRose),
                                onFocused = { focusedApp = app },
                                onBlur = { if (focusedApp == app) focusedApp = null },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (index == 0) {
                                            Modifier.focusRequester(firstResultFocus)
                                        } else {
                                            Modifier
                                        },
                                    )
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

                    DraggedAppOverlay(dragState = dragState, apps = apps, titlesOnly = titlesOnly)
                }
            }
        }
    }
}

private fun tileAccent(index: Int, coral: Color, amber: Color, rose: Color): Color = when (index % 3) {
    0 -> coral
    1 -> amber
    else -> rose
}

/** Waterfall layout: staggered columns with tiles of different heights. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WaterfallApps(
    apps: List<AppEntry>,
    columns: Int,
    state: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    titlesOnly: Boolean,
    modifier: Modifier = Modifier,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onFocus: (AppEntry) -> Unit = {},
    onBlur: (AppEntry) -> Unit = {},
    firstFocusRequester: FocusRequester? = null,
) {
    val palette = LocalLynPalette.current
    val heights = listOf(138.dp, 112.dp, 164.dp, 126.dp, 150.dp, 118.dp)
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columns.coerceAtLeast(1)),
        state = state,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        staggeredItemsIndexed(
            items = apps,
            key = { _, app -> AppOverrides.key(app.packageName, app.activityName) },
        ) { index, app ->
            val interactionSource = remember { MutableInteractionSource() }
            AppTile(
                app = app,
                titlesOnly = titlesOnly,
                accent = tileAccent(index, palette.accentCoral, palette.accentAmber, palette.accentRose),
                tileHeight = heights[index % heights.size],
                index = index,
                onFocused = { onFocus(app) },
                onBlur = { onBlur(app) },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (index == 0 && firstFocusRequester != null) {
                            Modifier.focusRequester(firstFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
                gestureModifier = Modifier.appGridItemGestures(
                    appKey = appKey(app),
                    interactionSource = interactionSource,
                    canReorder = false,
                    onTap = { onLaunch(app) },
                    onLongPress = { onLongPress(app) },
                    onDragStart = {},
                    onDrag = {},
                    onDragEnd = {},
                    onDragCancel = {},
                ),
            )
        }
    }
}

/** Console-style carousel: one large card in the center, neighbors scaled down and snapped. */
@Composable
private fun CarouselApps(
    apps: List<AppEntry>,
    state: androidx.compose.foundation.lazy.LazyListState,
    titlesOnly: Boolean,
    modifier: Modifier = Modifier,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onFocus: (AppEntry) -> Unit = {},
    onBlur: (AppEntry) -> Unit = {},
    firstFocusRequester: FocusRequester? = null,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val prompts = LocalControllerPrompts.current
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val centeredIndex by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
        }
    }
    LaunchedEffect(apps.size) {
        if (state.firstVisibleItemIndex > apps.lastIndex) {
            state.scrollToItem(apps.lastIndex.coerceAtLeast(0))
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val cardWidth = (maxWidth * 0.72f).coerceIn(210.dp, 360.dp)
        val side = ((maxWidth - cardWidth) / 2f).coerceAtLeast(0.dp)
        LazyRow(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(horizontal = side, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            lazyItemsIndexed(
                items = apps,
                key = { _, app -> AppOverrides.key(app.packageName, app.activityName) },
            ) { index, app ->
                val isCentered = index == centeredIndex
                val scale by animateFloatAsState(
                    targetValue = if (isCentered) 1f else 0.84f,
                    animationSpec = if (effects.shortFades) tween(110) else spring(dampingRatio = 0.82f),
                    label = "carouselScale",
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isCentered) 1f else 0.6f,
                    animationSpec = if (effects.shortFades) tween(110) else spring(dampingRatio = 0.82f),
                    label = "carouselAlpha",
                )
                val interactionSource = remember { MutableInteractionSource() }
                val accent = tileAccent(index, palette.accentCoral, palette.accentAmber, palette.accentRose)
                CarouselAppCard(
                    app = app,
                    index = index,
                    accent = accent,
                    titlesOnly = titlesOnly,
                    selected = isCentered,
                    showControllerPrompt = isCentered && prompts.lastInput != ControllerPromptInput.TOUCH,
                    modifier = Modifier
                        .then(
                            if (index == 0 && firstFocusRequester != null) {
                                Modifier.focusRequester(firstFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .navFocus(RoundedCornerShape(28.dp))
                        .onFocusChanged {
                            if (it.isFocused) onFocus(app)
                            else if (!it.hasFocus) onBlur(app)
                        }
                        .width(cardWidth)
                        .height(286.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                        .semantics {
                            this.selected = isCentered
                            contentDescription = "${app.label}, ${index + 1} of ${apps.size}"
                            onClick(label = "Open ${app.label}") {
                                onLaunch(app)
                                true
                            }
                            onLongClick(label = "App actions") {
                                onLongPress(app)
                                true
                            }
                        },
                    gestureModifier = Modifier.appGridItemGestures(
                        appKey = appKey(app),
                        interactionSource = interactionSource,
                        canReorder = false,
                        onTap = { onLaunch(app) },
                        onLongPress = { onLongPress(app) },
                        onDragStart = {},
                        onDrag = {},
                        onDragEnd = {},
                        onDragCancel = {},
                    ),
                )
            }
        }
    }
}

@Composable
private fun CarouselAppCard(
    app: AppEntry,
    index: Int,
    accent: Color,
    titlesOnly: Boolean,
    selected: Boolean,
    showControllerPrompt: Boolean,
    modifier: Modifier = Modifier,
    gestureModifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val radius = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    val fill = if (titlesOnly) {
        Modifier
            .clip(radius)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.95f),
                        accent.copy(alpha = 0.62f),
                        palette.surfaceContrast.copy(alpha = 0.92f),
                    ),
                ),
            )
    } else {
        Modifier.glass(palette.surfaceContrast, radius, elevation = 14.dp)
    }
    Column(
        modifier = modifier
            .navFocus(radius)
            .then(fill)
            .then(gestureModifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (!clean.hideStatusLabels) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    color = if (titlesOnly) themeContentOn(accent, palette.bg, palette.textOnDark) else accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = if (selected) "SELECTED" else "APP",
                    color = if (titlesOnly) themeContentOn(accent, palette.bg, palette.textOnDark).copy(alpha = 0.75f) else palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }
        }

        if (titlesOnly) {
            Text(
                text = app.label.uppercase(),
                color = themeContentOn(accent, palette.bg, palette.textOnDark),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                letterSpacing = 0.6.sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(112.dp)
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
                        fontSize = 40.sp,
                    )
                }
            }
            if (!clean.hideAppNames) {
                Text(
                    text = app.label,
                    color = palette.textOnDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (!clean.hideControllerHelp) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (titlesOnly) palette.surfaceContrast.copy(alpha = 0.72f) else palette.accentCoral)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (showControllerPrompt) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PromptGlyph(
                            family = LocalControllerPrompts.current.resolvedFamily,
                            style = LocalControllerPrompts.current.style,
                            action = "confirm",
                            size = 15.dp,
                        )
                        Text(
                            text = "LAUNCH",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                } else {
                    Text(
                        text = "TAP TO OPEN",
                        color = if (titlesOnly) palette.textOnDark else palette.bg,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}

private fun themeContentOn(accent: Color, dark: Color, light: Color): Color =
    if (accent.luminance() > 0.42f) dark else light

/** The lifted tile. It follows the pointer with graphicsLayer and sits over the grid. */
@Composable
private fun DraggedAppOverlay(
    dragState: AppGridDragState,
    apps: List<AppEntry>,
    titlesOnly: Boolean,
) {
    val palette = LocalLynPalette.current
    val key = dragState.key ?: return
    val size = dragState.tileSize
    if (size == IntSize.Zero) return
    val index = apps.indexOfFirst { appKey(it) == key }
    val app = apps.getOrNull(index) ?: return
    val density = LocalDensity.current
    val width = with(density) { size.width.toDp() }
    val height = with(density) { size.height.toDp() }
    val x = dragState.topLeft.x
    val y = dragState.topLeft.y
    AppTile(
        app = app,
        titlesOnly = titlesOnly,
        accent = tileAccent(index.coerceAtLeast(0), palette.accentCoral, palette.accentAmber, palette.accentRose),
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
    active: Boolean,
    onActivate: () -> Unit,
    focusRequester: FocusRequester,
    onSearchFocus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, shape, elevation = 8.dp)
            .then(
                if (active) {
                    Modifier
                } else {
                    Modifier
                        .focusRequester(focusRequester)
                        .navFocus(shape)
                        .clip(shape)
                        .navClickable(onClickLabel = "Open app search") { onActivate() }
                },
            )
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
            if (active) {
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
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) onSearchFocus() },
                )
            } else {
                Text(
                    text = value.ifEmpty { "SEARCH APPS" },
                    color = if (value.isEmpty()) palette.surfaceSecondary else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    fontSize = if (value.isEmpty()) 12.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
    titlesOnly: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp,
    gestureModifier: Modifier = Modifier,
    tileHeight: Dp? = null,
    index: Int = 0,
    onFocused: () -> Unit = {},
    onBlur: () -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val heightModifier = if (tileHeight != null) Modifier.height(tileHeight) else Modifier
    if (titlesOnly) {
        val content = themeContentOn(accent, palette.bg, palette.textOnDark)
        val shape = RoundedCornerShape(if (tileHeight != null) 22.dp else 20.dp)
        Column(
            modifier = modifier
                .then(heightModifier)
                .onFocusChanged {
                    if (it.isFocused) onFocused()
                    else if (!it.hasFocus) onBlur()
                }
                .navFocus(shape)
                .heightIn(min = if (tileHeight == null) 112.dp else 0.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.96f),
                            accent.copy(alpha = 0.68f),
                            palette.surfaceContrast.copy(alpha = 0.90f),
                        ),
                    ),
                )
                .then(gestureModifier)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!clean.hideStatusLabels) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    color = content.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }
            Text(
                text = app.label.uppercase(),
                color = content,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.4.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    Column(
        modifier = modifier
            .then(heightModifier)
            .onFocusChanged {
                if (it.isFocused) onFocused()
                else if (!it.hasFocus) onBlur()
            }
            .navFocus(RoundedCornerShape(22.dp))
            .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = elevation)
            .then(gestureModifier)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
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
            AppNotificationDot(
                packageName = app.packageName,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
        if (!clean.hideAppNames) {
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
}
