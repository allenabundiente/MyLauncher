package com.example.lynlauncher.ui

import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynGyroTilt
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

/**
 * Adaptive liquid glass shell.
 * The wallpaper is the Haze blur source. The active tab sits in one large glass window.
 * A slim top pill bar holds search, clock and battery.
 * Tablets get a narrow floating icon rail. Phones get a bottom glass icon dock.
 * CMD or the top search pill switches to APPS and focuses the search field.
 * Dock buttons and order come from the layout pack (dockPins).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LynShell(
    viewModel: AppListViewModel,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSelectSession: (String) -> Unit,
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val effects = LocalLynEffects.current
    val gyroTilt = LocalLynGyroTilt.current
    val gap = geometry.gridGapDp.dp
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val launcherState by launcherViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bridge = remember { ControllerBridge() }
    val rootFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val rootView = LocalView.current
    val lastStickNav = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val promptTracker = rememberControllerPromptTracker(
        overrideFamily = launcherState.design.promptFamily,
        style = launcherState.design.promptStyle,
    )

    // Hidden apps leave every list; renamed apps show their custom label everywhere.
    val displayApps = remember(apps, launcherState.appOverrides) {
        val overrides = launcherState.appOverrides
        apps.mapNotNull { app ->
            val override = overrides[AppOverrides.key(app.packageName, app.activityName)]
            when {
                override?.hidden == true -> null
                else -> app.copy(
                    label = override?.label ?: app.label,
                    isGame = app.isGame || override?.game == true,
                    favorite = override?.favorite == true,
                )
            }
        }
    }
    LaunchedEffect(launcherState.appOverrides) {
        val overrides = launcherState.appOverrides
        viewModel.setAppOverrides(
            hidden = overrides.filterValues { it.hidden }.keys.toSet(),
            labels = overrides.mapNotNull { (key, value) -> value.label?.let { key to it } }.toMap(),
        )
    }
    var appMenuTarget by remember { mutableStateOf<AppEntry?>(null) }

    var activeTabId by rememberSaveable { mutableStateOf(LynTab.HOME.id) }
    val activeTab = LynTab.fromId(activeTabId)
    var searchFocusRequest by rememberSaveable { mutableIntStateOf(0) }

    // Back returns to HOME from any other tab, and never leaves HOME.
    BackHandler(enabled = activeTab != LynTab.HOME) { activeTabId = LynTab.HOME.id }
    BackHandler(enabled = activeTab == LynTab.HOME) { }

    val selectTab: (LynTab) -> Unit = { activeTabId = it.id }
    val openCommand: () -> Unit = {
        activeTabId = LynTab.APPS.id
        searchFocusRequest += 1
    }
    val launchApp: (AppEntry) -> Unit = { viewModel.launch(it) }
    val keyMappings = launcherState.keyMappings
    LaunchedEffect(activeTabId) {
        runCatching { rootFocus.requestFocus() }
    }

    val hazeState = remember { HazeState() }
    val wallpaper = rememberLynWallpaper(
        palette = palette,
        design = launcherState.design,
        customPath = launcherState.wallpaperPath,
        customVersion = launcherState.wallpaperVersion,
        blur = effects.cachedBlur,
        blurStrength = geometry.mainCardBlur,
    )
    val wallpaperBitmap = wallpaper.bitmap
    // QUALITY blurs one cached wallpaper for every panel. IDGAF and PERFORMANCE keep it sharp.
    val shownWallpaper = if (effects.quality) {
        wallpaper.blurredBitmap ?: wallpaperBitmap
    } else {
        wallpaperBitmap
    }
    val wallpaperSwatches = rememberWallpaperSwatches(wallpaperBitmap)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(promptTracker.modifier)
            .background(palette.bg),
    ) {
        // Wallpaper layer. Only IDGAF panels blur this layer live with Haze.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (effects.liveBlur) Modifier.haze(state = hazeState) else Modifier),
        ) {
            // Opaque base inside the source, so panels still have a clean backdrop when no image exists.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg),
            )
            if (shownWallpaper != null) {
                Image(
                    bitmap = shownWallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (effects.parallax) {
                                val t = gyroTilt.value
                                scaleX = 1.10f
                                scaleY = 1.10f
                                translationX = -t.x * 18.dp.toPx()
                                translationY = -t.y * 12.dp.toPx()
                            }
                        },
                )
            }
            // Scrim keeps panels and text readable on any wallpaper, bright or dark.
            val scrim = if (launcherState.design.wallpaperStyle == WallpaperStyles.CUSTOM) 0.42f else 0.30f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to palette.bg.copy(alpha = scrim),
                            0.45f to palette.bg.copy(alpha = scrim * 0.78f),
                            1f to palette.bg.copy(alpha = (scrim + 0.12f).coerceAtMost(0.8f)),
                        ),
                    ),
            )
        }

        val isTablet = maxWidth >= 600.dp
        val bentoVariant = BentoLayouts.variantFor(isTablet, maxHeight >= maxWidth)
        val useRail = isTablet && geometry.dockMode != LynGeometry.DOCK_BOTTOM_SPLIT
        val windowShape = RoundedCornerShape(if (isTablet) 30.dp else 26.dp)

        CompositionLocalProvider(
            LocalLynHaze provides hazeState,
            LocalLynWallpaperColors provides wallpaperSwatches,
            LocalControllerPrompts provides promptTracker.state,
            LocalKeyMappings provides keyMappings,
            LocalControllerBridge provides bridge,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        // GAME mode handles every mapped key itself, so its intro can skip on any key.
                        if (activeTab == LynTab.GAME) return@onPreviewKeyEvent false
                        val native = event.nativeKeyEvent
                        val repeat = native.repeatCount
                        val action = keyMappings.actionFor(native.keyCode)
                        if (action == null) {
                            // LT/RT resize the selected card by one row in HOME edit mode.
                            if (activeTab == LynTab.HOME && bridge.editing) {
                                when (native.keyCode) {
                                    android.view.KeyEvent.KEYCODE_BUTTON_L2 -> {
                                        if (repeat == 0) bridge.editResize?.invoke(0, -1)
                                        return@onPreviewKeyEvent true
                                    }
                                    android.view.KeyEvent.KEYCODE_BUTTON_R2 -> {
                                        if (repeat == 0) bridge.editResize?.invoke(0, 1)
                                        return@onPreviewKeyEvent true
                                    }
                                }
                            }
                            return@onPreviewKeyEvent false
                        }
                        when (action) {
                            ControlActions.BACK -> {
                                if (repeat > 0) return@onPreviewKeyEvent true
                                when {
                                    bridge.handleBack() -> true
                                    activeTab != LynTab.HOME -> {
                                        activeTabId = LynTab.HOME.id
                                        true
                                    }
                                    else -> true
                                }
                            }
                            ControlActions.SEARCH -> {
                                if (repeat == 0) openCommand()
                                true
                            }
                            ControlActions.CONTEXT -> {
                                if (repeat == 0 && bridge.handleContext()) true else false
                            }
                            ControlActions.PREV_PAGE, ControlActions.NEXT_PAGE -> {
                                if (activeTab == LynTab.HOME) {
                                    if (repeat == 0) {
                                        val step = if (action == ControlActions.PREV_PAGE) -1 else 1
                                        if (bridge.editing) {
                                            bridge.editResize?.invoke(step, 0)
                                        } else {
                                            launcherViewModel.shiftHomePage(bentoVariant, step)
                                        }
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            ControlActions.MOVE_UP, ControlActions.MOVE_DOWN,
                            ControlActions.MOVE_LEFT, ControlActions.MOVE_RIGHT -> {
                                if (activeTab == LynTab.GAME) return@onPreviewKeyEvent false
                                val dx = when (action) {
                                    ControlActions.MOVE_LEFT -> -1
                                    ControlActions.MOVE_RIGHT -> 1
                                    else -> 0
                                }
                                val dy = when (action) {
                                    ControlActions.MOVE_UP -> -1
                                    ControlActions.MOVE_DOWN -> 1
                                    else -> 0
                                }
                                if (bridge.editing) {
                                    if (repeat == 0) bridge.editMove?.invoke(dx, dy)
                                    true
                                } else {
                                    val direction = when (action) {
                                        ControlActions.MOVE_UP -> FocusDirection.Up
                                        ControlActions.MOVE_DOWN -> FocusDirection.Down
                                        ControlActions.MOVE_LEFT -> FocusDirection.Left
                                        else -> FocusDirection.Right
                                    }
                                    focusManager.moveFocus(direction)
                                    true
                                }
                            }
                            ControlActions.SETTINGS -> {
                                if (repeat == 0) selectTab(LynTab.CONFIG)
                                true
                            }
                            ControlActions.CONFIRM -> {
                                // Game and edit mode handle SELECT themselves. Else turn the mapped key into a click.
                                if (activeTab == LynTab.GAME || bridge.editing) return@onPreviewKeyEvent false
                                if (repeat > 0) return@onPreviewKeyEvent true
                                when (native.keyCode) {
                                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                    android.view.KeyEvent.KEYCODE_ENTER,
                                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> return@onPreviewKeyEvent false
                                    else -> {
                                        rootView.dispatchKeyEvent(
                                            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER),
                                        )
                                        rootView.dispatchKeyEvent(
                                            android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER),
                                        )
                                        true
                                    }
                                }
                            }
                            else -> false
                        }
                    }
                    .pointerInteropFilter { event ->
                        if (event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK) {
                            return@pointerInteropFilter false
                        }
                        if (activeTab == LynTab.GAME) return@pointerInteropFilter false
                        if (event.actionMasked != MotionEvent.ACTION_MOVE && event.actionMasked != MotionEvent.ACTION_DOWN) {
                            return@pointerInteropFilter true
                        }
                        val x = event.getAxisValue(MotionEvent.AXIS_X) + event.getAxisValue(MotionEvent.AXIS_HAT_X)
                        val y = event.getAxisValue(MotionEvent.AXIS_Y) + event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                        val now = android.os.SystemClock.uptimeMillis()
                        if (now - lastStickNav.longValue >= 180L) {
                            val dx = when {
                                kotlin.math.abs(x) > kotlin.math.abs(y) && kotlin.math.abs(x) > 0.6f ->
                                    if (x > 0) 1 else -1
                                else -> 0
                            }
                            val dy = when {
                                kotlin.math.abs(y) > 0.6f -> if (y > 0) 1 else -1
                                else -> 0
                            }
                            if (dx != 0 || dy != 0) {
                                lastStickNav.longValue = now
                                if (bridge.editing) {
                                    bridge.editMove?.invoke(dx, dy)
                                } else {
                                    val direction = when {
                                        dx > 0 -> FocusDirection.Right
                                        dx < 0 -> FocusDirection.Left
                                        dy > 0 -> FocusDirection.Down
                                        else -> FocusDirection.Up
                                    }
                                    focusManager.moveFocus(direction)
                                }
                            }
                        }
                        true
                    }
                    .focusRequester(rootFocus)
                    .focusable()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = if (isTablet) 16.dp else 10.dp, vertical = 8.dp),
            ) {
                LynTopBar(onSearch = openCommand)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (useRail) {
                        CommandRailDock(
                            pins = launcherState.dockPins,
                            activeTab = activeTab,
                            onSelectTab = selectTab,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        Spacer(Modifier.width(gap))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .glass(
                                fill = palette.surfaceContrast,
                                shape = windowShape,
                                elevation = 22.dp,
                                opacityScale = geometry.mainCardOpacity,
                                blurScale = geometry.mainCardBlur,
                            ),
                    ) {
                        // Inner panels sit on the blurred window, so they skip a second Haze blur pass.
                        CompositionLocalProvider(LocalLynGlassDepth provides 1) {
                            TabContent(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                apps = displayApps,
                                bentoVariant = bentoVariant,
                                launcherState = launcherState,
                                launcherViewModel = launcherViewModel,
                                musicState = musicState,
                                media = media,
                                searchFocusRequest = searchFocusRequest,
                                onPrev = onPrev,
                                onTogglePlay = onTogglePlay,
                                onNext = onNext,
                                onSelectSession = onSelectSession,
                                onPickArt = onPickArt,
                                onPickWallpaper = onPickWallpaper,
                                onImportPack = onImportPack,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onPickIntroVideo = onPickIntroVideo,
                                onLaunchApp = launchApp,
                                onAppLongPress = { appMenuTarget = it },
                                onSelectTab = selectTab,
                                onSearch = openCommand,
                                showWallpaperPrompt = wallpaper.customMissing,
                            )
                        }
                    }
                }
                if (!useRail) {
                    Spacer(Modifier.height(8.dp))
                    SplitPillDock(
                        pins = launcherState.dockPins,
                        activeTab = activeTab,
                        onSelectTab = selectTab,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        appMenuTarget?.let { target ->
            AppActionDialog(
                app = target,
                onDismiss = { appMenuTarget = null },
                onOpen = {
                    viewModel.launch(target)
                    appMenuTarget = null
                },
                onOpenInfo = {
                    openAppInfo(context, target)
                    appMenuTarget = null
                },
                onRename = { newLabel ->
                    launcherViewModel.renameApp(target.packageName, target.activityName, newLabel)
                    appMenuTarget = null
                },
                onHide = {
                    launcherViewModel.setAppHidden(target.packageName, target.activityName, target.label, true)
                    appMenuTarget = null
                },
                onPin = {
                    val ok = launcherViewModel.addBentoCard(
                        bentoVariant,
                        BentoCardTypes.APP,
                        packageName = target.packageName,
                        activityName = target.activityName,
                    )
                    if (ok) appMenuTarget = null
                    ok
                },
                onFavorite = {
                    launcherViewModel.setAppFavorite(target.packageName, target.activityName, !target.favorite)
                    appMenuTarget = null
                },
            )
        }
    }
}

@Composable
private fun TabContent(
    activeTab: LynTab,
    viewModel: AppListViewModel,
    apps: List<AppEntry>,
    bentoVariant: String,
    launcherState: LauncherUiState,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    searchFocusRequest: Int,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSelectSession: (String) -> Unit,
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSelectTab: (LynTab) -> Unit,
    onSearch: () -> Unit,
    showWallpaperPrompt: Boolean,
) {
    when (activeTab) {
        LynTab.HOME -> BentoHomeScreen(
            musicState = musicState,
            apps = apps,
            folders = launcherState.folders,
            artPath = launcherState.artPath,
            artVersion = launcherState.artVersion,
            heroArts = launcherState.heroArts,
            homePages = launcherState.homePages,
            pageIndices = launcherState.homePageIndex,
            homeOrientation = launcherState.homeOrientation,
            variant = bentoVariant,
            viewModel = launcherViewModel,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onPickArt = onPickArt,
            onPickWallpaper = onPickWallpaper,
            showWallpaperPrompt = showWallpaperPrompt,
            onLaunchApp = onLaunchApp,
            onAppLongPress = onAppLongPress,
        )
        LynTab.APPS -> AppListScreen(
            viewModel = viewModel,
            focusRequest = searchFocusRequest,
            onAppLongPress = onAppLongPress,
        )
        LynTab.MEDIA -> MediaTabScreen(
            state = media,
            onSelectSession = onSelectSession,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
        )
        LynTab.SYS -> SystemTabScreen()
        LynTab.GAME -> GameTabScreen(
            apps = apps,
            intro = launcherState.gameIntro,
            keyMappings = launcherState.keyMappings,
            onSearch = onSearch,
            onLaunchApp = onLaunchApp,
            onAppLongPress = onAppLongPress,
            onSetGame = { app, isGame ->
                launcherViewModel.setAppGame(app.packageName, app.activityName, isGame)
            },
            onSetFavorite = { app, favorite ->
                launcherViewModel.setAppFavorite(app.packageName, app.activityName, favorite)
            },
            onGoHome = { onSelectTab(LynTab.HOME) },
            onSelectTab = onSelectTab,
        )
        LynTab.CONFIG -> ConfigTabScreen(
            state = launcherState,
            apps = apps,
            viewModel = launcherViewModel,
            onPickArt = { onPickArt(null) },
            onPickWallpaper = onPickWallpaper,
            onImportPack = onImportPack,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onPickIntroVideo = onPickIntroVideo,
        )
    }
}
