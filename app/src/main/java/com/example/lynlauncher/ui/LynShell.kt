package com.example.lynlauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
            bentoLayouts = launcherState.bentoLayouts,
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
