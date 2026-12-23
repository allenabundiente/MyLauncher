package com.example.rigellauncher.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.plugin.RigelGeometry
import com.example.rigellauncher.plugin.WallpaperStyles
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette

/**
 * Adaptive shell.
 * Tablets get a floating left rail. Phones get a fixed split dock outside the scroll area.
 * CMD switches to APPS and focuses the search field.
 * Dock buttons, labels and order come from the layout pack (dockPins).
 */
@Composable
fun RigelShell(
    viewModel: AppListViewModel,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSelectSession: (String) -> Unit,
    onPickArt: () -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val geometry = LocalRigelGeometry.current
    val gap = geometry.gridGapDp.dp
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val launcherState by launcherViewModel.uiState.collectAsStateWithLifecycle()

    var activeTabId by rememberSaveable { mutableStateOf(RigelTab.HOME.id) }
    val activeTab = RigelTab.fromId(activeTabId)
    var searchFocusRequest by rememberSaveable { mutableIntStateOf(0) }

    // Back returns to HOME from any other tab, and never leaves HOME.
    BackHandler(enabled = activeTab != RigelTab.HOME) { activeTabId = RigelTab.HOME.id }
    BackHandler(enabled = activeTab == RigelTab.HOME) { }

    val selectTab: (RigelTab) -> Unit = { activeTabId = it.id }
    val openCommand: () -> Unit = {
        activeTabId = RigelTab.APPS.id
        searchFocusRequest += 1
    }
    val launchApp: (AppEntry) -> Unit = { viewModel.launch(it) }

    val wallpaper = rememberRigelWallpaper(
        palette = palette,
        design = launcherState.design,
        customPath = launcherState.wallpaperPath,
        customVersion = launcherState.wallpaperVersion,
    )
    // CUSTOM mode without a picked image shows a pick prompt on HOME instead of a drawn backdrop.
    val customWallpaperMissing = launcherState.design.wallpaperStyle == WallpaperStyles.CUSTOM &&
        launcherState.wallpaperPath == null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Light scrim keeps the header text and glass edges readable.
            val scrim = if (launcherState.design.wallpaperStyle == WallpaperStyles.CUSTOM) 0.38f else 0.22f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg.copy(alpha = scrim)),
            )
        }
        val isTablet = maxWidth >= 600.dp
        val useRail = isTablet && geometry.dockMode != RigelGeometry.DOCK_BOTTOM_SPLIT

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                CommandRailDock(
                    pins = launcherState.dockPins,
                    activeTab = activeTab,
                    onSelectTab = selectTab,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                Spacer(Modifier.width(gap))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    TabContent(
                        activeTab = activeTab,
                        viewModel = viewModel,
                        apps = apps,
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
                        onLaunchApp = launchApp,
                        onSelectTab = selectTab,
                        customWallpaperMissing = customWallpaperMissing,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    TabContent(
                        activeTab = activeTab,
                        viewModel = viewModel,
                        apps = apps,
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
                        onLaunchApp = launchApp,
                        onSelectTab = selectTab,
                        customWallpaperMissing = customWallpaperMissing,
                    )
                }
                // The dock sits below the tab content, so it never scrolls away.
                SplitPillDock(
                    pins = launcherState.dockPins,
                    activeTab = activeTab,
                    onSelectTab = selectTab,
                    onCommand = openCommand,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    activeTab: RigelTab,
    viewModel: AppListViewModel,
    apps: List<AppEntry>,
    launcherState: LauncherUiState,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    searchFocusRequest: Int,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSelectSession: (String) -> Unit,
    onPickArt: () -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onSelectTab: (RigelTab) -> Unit,
    customWallpaperMissing: Boolean,
) {
    when (activeTab) {
        RigelTab.HOME -> BentoHomeScreen(
            musicState = musicState,
            apps = apps,
            folders = launcherState.folders,
            artPath = launcherState.artPath,
            artVersion = launcherState.artVersion,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onPickArt = onPickArt,
            onPickWallpaper = onPickWallpaper,
            showWallpaperPrompt = customWallpaperMissing,
            onLaunchApp = onLaunchApp,
        )
        RigelTab.APPS -> AppListScreen(
            viewModel = viewModel,
            focusRequest = searchFocusRequest,
        )
        RigelTab.MEDIA -> MediaTabScreen(
            state = media,
            onSelectSession = onSelectSession,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
        )
        RigelTab.SYS -> SystemTabScreen()
        RigelTab.GAME -> GameTabScreen(
            apps = apps,
            onLaunchApp = onLaunchApp,
            onGoHome = { onSelectTab(RigelTab.HOME) },
            onSelectTab = onSelectTab,
        )
        RigelTab.CONFIG -> ConfigTabScreen(
            state = launcherState,
            apps = apps,
            viewModel = launcherViewModel,
            onPickArt = onPickArt,
            onPickWallpaper = onPickWallpaper,
            onImportPack = onImportPack,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
        )
    }
}
