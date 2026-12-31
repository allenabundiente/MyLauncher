package com.example.lynlauncher.ui

import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.AppShortcuts
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.BackupMediaOptions
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.cyberglass.CyberAccents
import com.example.lynlauncher.cyberglass.CyberWallpaperAccents
import com.example.lynlauncher.cyberglass.LocalCyberAutoAccent
import com.example.lynlauncher.cyberglass.LocalCyberDesktopScope
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.cyberglass.LocalCyberWallpaperAccents
import com.example.lynlauncher.cyberglass.cyberContrastAccent
import com.example.lynlauncher.cyberglass.cyberPalette
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.HomePageThemes
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.PageTransitions
import com.example.lynlauncher.plugin.TabThemes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynGyroTilt
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import com.example.lynlauncher.theme.LynPaletteScope
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onSeek: (Float) -> Unit = {},
    onSelectSession: (String) -> Unit,
    onSelectMusicApp: (String, String) -> Unit,
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: (BackupMediaOptions) -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    onExportPack: (String) -> Unit = {},
    homeRequest: Int = 0,
    command: LynCommand? = null,
    commandId: Int = 0,
    searchShortcutTick: Int = 0,
    finderShortcutTick: Int = 0,
    appsShortcutTick: Int = 0,
    panelShortcutTick: Int = 0,
    radialShortcutTick: Int = 0,
    clearRecentsShortcutTick: Int = 0,
    clearOneRecentShortcutTick: Int = 0,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val feedback = LocalLynFeedback.current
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
    val displayApps = remember(apps, launcherState.appOverrides, launcherState.packApps) {
        val overrides = launcherState.appOverrides
        val packApps = launcherState.packApps
        apps.mapNotNull { app ->
            // User overrides beat layout pack rules, and layout pack rules beat the real app data.
            val packRule = packApps[app.packageName]
            val override = overrides[AppOverrides.key(app.packageName, app.activityName)]
            val hidden = override?.hidden ?: packRule?.hidden ?: false
            when {
                hidden -> null
                else -> app.copy(
                    label = override?.label ?: packRule?.label ?: app.label,
                    isGame = app.isGame || override?.game == true || packRule?.game == true,
                    favorite = override?.favorite == true || packRule?.favorite == true,
                )
            }
        }
    }
    LaunchedEffect(launcherState.appOverrides) {
        val overrides = launcherState.appOverrides
        viewModel.setAppOverrides(
            hidden = overrides.filterValues { it.hidden == true }.keys.toSet(),
            labels = overrides.mapNotNull { (key, value) -> value.label?.let { key to it } }.toMap(),
        )
    }
    var appMenuTarget by remember { mutableStateOf<AppEntry?>(null) }

    var activeTabId by rememberSaveable { mutableStateOf(LynTab.HOME.id) }
    val activeTab = LynTab.fromId(activeTabId)
    val systemDark = isSystemInDarkTheme()
    var searchFocusRequest by rememberSaveable { mutableIntStateOf(0) }
    // A HOME note asked for by an Android search suggestion or a lyn://note/ link.
    var noteRequest by remember { mutableStateOf<String?>(null) }
    var noteRequestTick by remember { mutableIntStateOf(0) }
    // A web app asked for by EDIT in the long-press menu: CONFIG > WEB APPS opens ready to edit it.
    var webAppEditRequest by remember { mutableStateOf<String?>(null) }
    var webAppEditTick by remember { mutableIntStateOf(0) }
    // Page history for BACK: each step keeps the tab, HOME page, open folder and scroll positions.
    val backStack = remember { mutableStateListOf<PageStep>() }
    val scrollMemory = remember { PageScrollMemory() }
    val scope = rememberCoroutineScope()
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    // Controller focus starts on the active dock button, a full-size focus target never blocks movement.
    var rootFocused by remember { mutableStateOf(false) }
    val dockFocus = remember { FocusRequester() }
    var dockFocusTick by remember { mutableIntStateOf(0) }
    var focusDockOnTab by remember { mutableStateOf(true) }
    val currentStep: () -> PageStep = {
        PageStep(
            tabId = activeTabId,
            homePages = launcherState.homePageIndex,
            folderId = openFolderId,
            scroll = scrollMemory.snapshot(),
        )
    }
    val sameStep: (PageStep, PageStep) -> Boolean = { a, b ->
        a.tabId == b.tabId && a.homePages == b.homePages && a.folderId == b.folderId
    }
    // Saves the current page so BACK can return to it with its scroll position and open folder.
    val pushHistory: () -> Unit = {
        val step = currentStep()
        if (backStack.lastOrNull()?.let { sameStep(it, step) } != true) {
            if (backStack.size >= 24) backStack.removeAt(0)
            backStack.add(step)
        }
    }
    val restoreStep: (PageStep) -> Unit = { step ->
        if (step.tabId != activeTabId) {
            focusDockOnTab = true
            activeTabId = step.tabId
        }
        openFolderId = step.folderId
        val livePages = launcherState.homePageIndex
        step.homePages.forEach { (variant, index) ->
            if ((livePages[variant] ?: 0) != index) launcherViewModel.setHomePage(variant, index)
        }
        scope.launch { scrollMemory.restore(step.scroll) }
    }
    val selectTab: (LynTab) -> Unit = { tab ->
        // Leaving the tab while editing decorations finishes edit mode and locks the layout.
        if (launcherState.decorEditMode) launcherViewModel.setDecorEditMode(false)
        if (tab.id != activeTabId) {
            pushHistory()
            openFolderId = null
            focusDockOnTab = true
        }
        activeTabId = tab.id
    }
    val openCommand: () -> Unit = {
        if (launcherState.decorEditMode) launcherViewModel.setDecorEditMode(false)
        if (activeTabId != LynTab.APPS.id) {
            pushHistory()
            focusDockOnTab = false
        }
        openFolderId = null
        activeTabId = LynTab.APPS.id
        searchFocusRequest += 1
    }
    // A desktop search result that is a setting: leave desktop mode and open CONFIG at that section.
    var configSectionRequest by remember { mutableStateOf<String?>(null) }
    var configSectionTick by remember { mutableIntStateOf(0) }
    val openConfigSection: (String) -> Unit = { id ->
        launcherViewModel.setDesktopEnabled(false)
        openFolderId = null
        selectTab(LynTab.CONFIG)
        configSectionRequest = id
        configSectionTick += 1
    }
    // Every launch from LYN goes into the desktop recent list. No Usage access is needed.
    // In desktop mode, with the option on and freeform supported, Android gets launch bounds.
    val launchApp: (AppEntry) -> Unit = launchApp@{ app ->
        // Apps, folders and widgets are disabled while the decoration editor is open.
        if (launcherState.decorEditMode) return@launchApp
        val bounds = if (launcherState.desktop.enabled &&
            launcherState.desktop.freeformBounds &&
            DesktopExtras.canSetLaunchBounds(context)
        ) {
            val (screenW, screenH) = DesktopExtras.screenSize(context)
            DesktopExtras.launchBounds(screenW, screenH)
        } else {
            null
        }
        viewModel.launch(app, bounds)
        launcherViewModel.recordRecentApp(app.packageName, app.activityName)
    }
    // HOME pressed while the launcher is open: go to HOME and clear history.
    // Desktop mode stays on until the user turns it off.
    LaunchedEffect(homeRequest) {
        if (homeRequest > 0 && !launcherState.desktop.enabled) {
            if (activeTabId != LynTab.HOME.id || openFolderId != null) {
                openFolderId = null
                if (activeTabId != LynTab.HOME.id) {
                    focusDockOnTab = true
                    activeTabId = LynTab.HOME.id
                }
                backStack.clear()
            }
        }
    }
    // External lyn:// links: start an app, open search or switch tab.
    LaunchedEffect(commandId, command) {
        val action = command ?: return@LaunchedEffect
        action.packageName?.let { pkg -> viewModel.launchPackage(pkg) }
        action.noteId?.let { id ->
            openFolderId = null
            selectTab(LynTab.HOME)
            noteRequest = id
            noteRequestTick += 1
        }
        action.search?.let { text ->
            viewModel.onQueryChange(text)
            openCommand()
        }
        action.tabId?.let { id ->
            val tab = LynTab.entries.firstOrNull { it.id == id }
            if (tab != null) {
                openFolderId = null
                selectTab(tab)
            }
        }
    }
    // Opening a HOME folder adds a history step, so BACK returns to the page before it.
    val openFolderStep: (FolderSpec) -> Unit = { folder ->
        if (openFolderId == null) {
            pushHistory()
            openFolderId = folder.id
            feedback?.folderOpen()
        }
    }
    val openFolderSpec = openFolderId?.let { id -> launcherState.folders.firstOrNull { it.id == id } }
    LaunchedEffect(openFolderId, launcherState.folders) {
        if (openFolderId != null && launcherState.folders.none { it.id == openFolderId }) {
            openFolderId = null
        }
    }
    // Closes the folder dialog and goes back to the step saved when the folder opened.
    val closeFolderStep: () -> Unit = {
        if (openFolderId != null) {
            openFolderId = null
            val top = backStack.lastOrNull()
            if (top != null && top.folderId == null && top.tabId == activeTabId) {
                restoreStep(backStack.removeAt(backStack.lastIndex))
            }
        }
    }
    // Keeps the opened folder as a history step, then shows app actions over HOME.
    val openAppMenuFromFolder: (AppEntry) -> Unit = { app ->
        pushHistory()
        openFolderId = null
        appMenuTarget = app
    }
    val keyMappings = launcherState.keyMappings
    val desktopOn = launcherState.desktop.enabled
    val desktopFocus = remember { FocusRequester() }
    // Each bump opens the desktop center search overlay and focuses its field.
    var desktopSearchTick by remember { mutableIntStateOf(0) }
    // Each bump opens or closes the Cyber Glass radial menu.
    var desktopRadialTick by remember { mutableIntStateOf(0) }
    // Each bump opens or closes the desktop app finder card.
    var desktopFinderTick by remember { mutableIntStateOf(0) }
    // Desktop shortcuts sent by the activity work even when no Compose item has focus.
    var lastSearchShortcutTick by remember { mutableIntStateOf(searchShortcutTick) }
    LaunchedEffect(searchShortcutTick) {
        if (searchShortcutTick <= lastSearchShortcutTick) return@LaunchedEffect
        lastSearchShortcutTick = searchShortcutTick
        if (!desktopOn) return@LaunchedEffect
        if (bridge.desktopSearchKeys) {
            bridge.handleBack()
        } else {
            feedback?.dockTap()
            desktopSearchTick += 1
        }
    }
    var lastFinderShortcutTick by remember { mutableIntStateOf(finderShortcutTick) }
    LaunchedEffect(finderShortcutTick) {
        if (finderShortcutTick <= lastFinderShortcutTick) return@LaunchedEffect
        lastFinderShortcutTick = finderShortcutTick
        if (desktopOn && launcherState.desktop.finder) {
            feedback?.dockTap()
            desktopFinderTick += 1
        }
    }
    // Ctrl + the chosen radial key opens or closes the Cyber Glass radial menu.
    var lastRadialShortcutTick by remember { mutableIntStateOf(radialShortcutTick) }
    LaunchedEffect(radialShortcutTick) {
        if (radialShortcutTick <= lastRadialShortcutTick) return@LaunchedEffect
        lastRadialShortcutTick = radialShortcutTick
        if (desktopOn && launcherState.cyberGlass.desktopOn) {
            feedback?.dockTap()
            desktopRadialTick += 1
        }
    }
    LaunchedEffect(activeTabId) {
        // Search focus is one-shot: leaving APPS clears it, so a later visit does not open search.
        if (activeTabId != LynTab.APPS.id) searchFocusRequest = 0
        if (focusDockOnTab) {
            focusDockOnTab = false
            // GAME takes focus itself, so A and B work on the deck right away.
            if (activeTab != LynTab.GAME) dockFocusTick += 1
        } else {
            runCatching { rootFocus.requestFocus() }
        }
    }
    LaunchedEffect(dockFocusTick, activeTabId) {
        if (dockFocusTick > 0) runCatching { dockFocus.requestFocus() }
    }
    // Desktop Mode takes focus itself. Leaving it starts again on the active dock button.
    var desktopWasOn by remember { mutableStateOf(desktopOn) }
    LaunchedEffect(desktopOn) {
        val wasOn = desktopWasOn
        desktopWasOn = desktopOn
        if (desktopOn) {
            runCatching { focusManager.clearFocus() }
            runCatching { rootFocus.requestFocus() }
        } else if (wasOn) {
            if (activeTab != LynTab.GAME) {
                dockFocusTick += 1
            } else {
                runCatching { rootFocus.requestFocus() }
            }
        }
    }
    val focusDock: () -> Unit = { dockFocusTick += 1 }
    val navMove: (FocusDirection) -> Boolean = { direction ->
        if (desktopOn) {
            focusManager.moveFocus(direction)
        } else if (rootFocused) {
            focusDock()
            true
        } else {
            val moved = focusManager.moveFocus(direction)
            if (!moved && direction == FocusDirection.Down) {
                focusDock()
                true
            } else {
                moved
            }
        }
    }
    val cycleTab: (Int) -> Unit = { step ->
        val order = LynTab.entries
        val next = order[((order.indexOf(activeTab) + step) % order.size + order.size) % order.size]
        selectTab(next)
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
    // FROSTED and LIQUID blur one cached wallpaper for every panel. IDGAF and SOLID keep it sharp.
    // The wallpaper blur toggle keeps the wallpaper crisp; panel glass blur is separate.
    val shownWallpaper = if (effects.cachedBlur && launcherState.design.wallpaperBlur) {
        wallpaper.blurredBitmap ?: wallpaperBitmap
    } else {
        wallpaperBitmap
    }
    val wallpaperSwatches = rememberWallpaperSwatches(wallpaperBitmap)

    // Window size picks the HOME layout variant before the first theme resolve.
    val config = LocalConfiguration.current
    val isTablet = config.screenWidthDp >= 600 || config.smallestScreenWidthDp >= 600
    val bentoVariant = BentoLayouts.variantFor(isTablet, config.screenHeightDp >= config.screenWidthDp)
    // Each tab and each HOME page can use its own theme. No choice follows the global palette.
    val homePages = launcherState.homePages[bentoVariant]
    val homeIndex = (launcherState.homePageIndex[bentoVariant] ?: 0).coerceAtLeast(0)
    val homePageId = (homePages?.getOrNull(homeIndex) ?: homePages?.firstOrNull())?.id
        ?: BentoPages.FIRST_PAGE_ID
    val pageThemeId = if (activeTabId == LynTab.HOME.id) {
        HomePageThemes.selectedFor(launcherState.design.homePageThemes, homePageId, launcherState.customThemes)
    } else {
        HomePageThemes.FOLLOW
    }
    val tabThemeId = TabThemes.selectedFor(launcherState.design.tabThemes, activeTabId, launcherState.customThemes)
    val themeId = when {
        pageThemeId != HomePageThemes.FOLLOW -> pageThemeId
        tabThemeId != TabThemes.FOLLOW -> tabThemeId
        else -> null
    }
    val tabBasePalette = remember(palette, themeId, launcherState.packPalette, launcherState.customThemes, systemDark) {
        if (themeId == null) {
            palette
        } else {
            ThemeProfiles.paletteFor(themeId, launcherState.packPalette, launcherState.customThemes, systemDark)
        }
    }
    // Cyber Glass theme add-on on every tab and HOME page, with the AUTO accent from the wallpaper.
    val cyberForShell = LocalCyberGlass.current
    val wallpaperAuto = remember(wallpaperSwatches) { wallpaperSwatches.firstOrNull() }
    val wallpaperContrast = remember(wallpaperAuto) { cyberContrastAccent(wallpaperAuto) }
    val wallpaperBrightness = rememberWallpaperBrightness(wallpaperBitmap)
    val wallpaperAccents = remember(wallpaperAuto, wallpaperContrast, wallpaperBrightness) {
        CyberWallpaperAccents(wallpaperAuto, wallpaperContrast, wallpaperBrightness)
    }
    val autoAccent = remember(wallpaperAuto, wallpaperContrast, cyberForShell.accent) {
        when (cyberForShell.accent) {
            // CONTRAST takes the hue opposite the wallpaper color, so widgets stand out.
            CyberAccents.CONTRAST -> wallpaperContrast
            CyberAccents.AUTO -> wallpaperAuto
            else -> null
        }
    }
    val tabPalette = remember(
        tabBasePalette,
        cyberForShell.themeOn,
        cyberForShell.accent,
        cyberForShell.glassColor,
        autoAccent,
        wallpaperBrightness,
    ) {
        if (cyberForShell.themeOn) {
            cyberPalette(
                tabBasePalette,
                cyberForShell.accent,
                desktop = false,
                accentOverride = autoAccent,
                glassId = cyberForShell.glassColor,
                wallpaperBrightness = wallpaperBrightness,
            )
        } else {
            tabBasePalette
        }
    }
    // The theme also sets the design style. A page or tab with its own theme uses that style.
    val tabStyle = ThemeProfiles.styleFor(themeId ?: launcherState.design.preset, launcherState.customThemes)
    val hudLabel = remember(themeId, launcherState.design.preset, launcherState.customThemes) {
        ThemeProfiles.selectedLabel(themeId ?: launcherState.design.preset, launcherState.customThemes)
    }
    // Dex (desktop mode) can have its own theme, apart from the launcher tabs and HOME pages.
    val dexThemeId = remember(launcherState.desktop.theme, launcherState.customThemes) {
        DesktopTheme.clean(launcherState.desktop.theme, launcherState.customThemes)
    }
    val dexPalette = remember(palette, dexThemeId, launcherState.packPalette, launcherState.customThemes, systemDark) {
        if (dexThemeId == DesktopTheme.FOLLOW) {
            palette
        } else {
            ThemeProfiles.paletteFor(dexThemeId, launcherState.packPalette, launcherState.customThemes, systemDark)
        }
    }
    val dexStyle = if (dexThemeId == DesktopTheme.FOLLOW) {
        tabStyle
    } else {
        ThemeProfiles.styleFor(dexThemeId, launcherState.customThemes)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(promptTracker.modifier)
            .background(tabPalette.bg),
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
                    .background(tabPalette.bg),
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
            // Without the background card, a light scrim lets more wallpaper show through.
            val scrim = when {
                !launcherState.design.backgroundCard && launcherState.design.wallpaperStyle == WallpaperStyles.CUSTOM -> 0.12f
                !launcherState.design.backgroundCard -> 0.08f
                launcherState.design.wallpaperStyle == WallpaperStyles.CUSTOM -> 0.42f
                else -> 0.30f
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to tabPalette.bg.copy(alpha = scrim),
                            0.45f to tabPalette.bg.copy(alpha = scrim * 0.78f),
                            1f to tabPalette.bg.copy(alpha = (scrim + 0.12f).coerceAtMost(0.8f)),
                        ),
                    ),
            )
            // HUD poster backdrop for the HUD style palettes: oversized headline, brackets, lines, barcode.
            HudBackdrop(
                palette = tabPalette,
                label = hudLabel,
                style = tabStyle,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val useRail = isTablet && geometry.dockMode != LynGeometry.DOCK_BOTTOM_SPLIT
        // Dock buttons follow the user choices: order, hidden tabs and icon size.
        val dockPins = remember(launcherState.dockPins, launcherState.dockOrder, launcherState.dockHidden) {
            DockPin.arrange(launcherState.dockPins, launcherState.dockOrder, launcherState.dockHidden)
        }
        val dockIconDp = launcherState.dockIconDp.dp
        val windowShape = RoundedCornerShape(if (isTablet) 30.dp else 26.dp)

        // BACK goes one page back: topmost dialog or edit mode first, then the page history,
        // then HOME, then the previous HOME page. It never jumps straight to HOME.
        val backStep: () -> Boolean = back@{
            // Desktop Mode: panel dialogs first, then desktop overlays, folders and windows.
            // BACK never leaves desktop mode. Only the ON/OFF chips, the shortcut or the menu do.
            if (desktopOn) {
                if (bridge.handleBack()) return@back true
                if (bridge.handleDesktopBack()) return@back true
                return@back true
            }
            if (bridge.handleBack()) return@back true
            while (backStack.isNotEmpty()) {
                val step = backStack.removeAt(backStack.lastIndex)
                if (sameStep(step, currentStep())) continue
                restoreStep(step)
                return@back true
            }
            if (openFolderId != null) {
                openFolderId = null
                return@back true
            }
            if (activeTab != LynTab.HOME) {
                focusDockOnTab = true
                activeTabId = LynTab.HOME.id
                return@back true
            }
            if (launcherViewModel.pageIndexFor(bentoVariant) > 0) {
                launcherViewModel.shiftHomePage(bentoVariant, -1)
                return@back true
            }
            false
        }
        val goBackPage: () -> Boolean = {
            val moved = backStep()
            if (moved) feedback?.back()
            moved
        }
        BackHandler(enabled = true) { goBackPage() }

        LynPaletteScope(tabPalette, tabStyle) {
        CompositionLocalProvider(
            LocalLynHaze provides hazeState,
            LocalLynGlassBackdrop provides wallpaper.glassBitmap,
            LocalLynGlassTint provides wallpaperSwatches.firstOrNull(),
            LocalLynWallpaperColors provides wallpaperSwatches,
            LocalCyberAutoAccent provides autoAccent,
            LocalCyberWallpaperAccents provides wallpaperAccents,
            LocalControllerPrompts provides promptTracker.state,
            LocalKeyMappings provides keyMappings,
            LocalControllerBridge provides bridge,
            LocalPageScroll provides scrollMemory,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val native = event.nativeKeyEvent
                        val repeat = native.repeatCount
                        // Desktop Mode toggle: Ctrl+Alt+D while LYN has window focus.
                        if (native.keyCode == android.view.KeyEvent.KEYCODE_D &&
                            native.isCtrlPressed && native.isAltPressed
                        ) {
                            if (repeat == 0) {
                                feedback?.dockTap()
                                launcherViewModel.toggleDesktopMode()
                            }
                            return@onPreviewKeyEvent true
                        }
                        // Desktop center search: Ctrl+Space while LYN has focus. It opens, or closes when open.
                        if (desktopOn &&
                            native.keyCode == android.view.KeyEvent.KEYCODE_SPACE &&
                            native.isCtrlPressed && !native.isAltPressed
                        ) {
                            if (repeat == 0) {
                                if (bridge.desktopSearchKeys) {
                                    bridge.handleBack()
                                } else {
                                    feedback?.dockTap()
                                    desktopSearchTick += 1
                                }
                            }
                            return@onPreviewKeyEvent true
                        }
                        // App finder popup card: Ctrl + the chosen key (default Ctrl+F).
                        if (desktopOn && launcherState.desktop.finder &&
                            native.isCtrlPressed && !native.isAltPressed &&
                            native.keyCode == launcherState.desktop.finderKey
                        ) {
                            if (repeat == 0) {
                                feedback?.dockTap()
                                desktopFinderTick += 1
                            }
                            return@onPreviewKeyEvent true
                        }
                        val action = keyMappings.actionFor(native.keyCode)
                        // A remapped controller key toggles Desktop Mode on every screen, including GAME.
                        if (action == ControlActions.DESKTOP) {
                            if (repeat == 0) {
                                feedback?.dockTap()
                                launcherViewModel.toggleDesktopMode()
                            }
                            return@onPreviewKeyEvent true
                        }
                        // GAME mode handles movement, pages, search, context and back itself.
                        // SELECT still uses the shell path, so it clicks whatever item has focus.
                        // While the Cyber Glass radial menu is open it handles direction, confirm,
                        // page and context keys itself. BACK and RADIAL still pass through the shell.
                        if (desktopOn && bridge.desktopRadialOpen &&
                            action != ControlActions.RADIAL && action != ControlActions.BACK
                        ) {
                            return@onPreviewKeyEvent false
                        }
                        if (!desktopOn && activeTab == LynTab.GAME && action != ControlActions.CONFIRM) {
                            return@onPreviewKeyEvent false
                        }
                        // The desktop search overlay handles its own keys: typing, arrows and confirm.
                        // BACK, Ctrl+Space and the DESKTOP shortcut still use the shell paths above.
                        val desktopSearchActive = desktopOn && bridge.desktopSearchKeys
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
                                // One page back: dialog or edit mode first, then the page history.
                                // The controller BACK key never leaves the launcher.
                                goBackPage()
                                true
                            }
                            ControlActions.SEARCH -> {
                                if (repeat == 0) {
                                    if (desktopOn) {
                                        // In desktop mode SEARCH opens the center search, or closes it when open.
                                        if (bridge.desktopSearchKeys) {
                                            bridge.handleBack()
                                        } else {
                                            desktopSearchTick += 1
                                        }
                                    } else {
                                        openCommand()
                                    }
                                }
                                true
                            }
                            ControlActions.CONTEXT -> {
                                if (desktopSearchActive) return@onPreviewKeyEvent true
                                if (repeat == 0 && bridge.handleContext()) true else false
                            }
                            ControlActions.PREV_PAGE, ControlActions.NEXT_PAGE -> {
                                if (desktopSearchActive) return@onPreviewKeyEvent true
                                val step = if (action == ControlActions.PREV_PAGE) -1 else 1
                                if (activeTab == LynTab.HOME) {
                                    if (repeat == 0) {
                                        if (bridge.editing) {
                                            bridge.editResize?.invoke(step, 0)
                                        } else {
                                            launcherViewModel.shiftHomePage(bentoVariant, step)
                                        }
                                    }
                                    true
                                } else {
                                    // On other tabs the shoulder keys move between sections.
                                    if (repeat == 0) cycleTab(step)
                                    true
                                }
                            }
                            ControlActions.MOVE_UP, ControlActions.MOVE_DOWN,
                            ControlActions.MOVE_LEFT, ControlActions.MOVE_RIGHT -> {
                                if (desktopSearchActive) return@onPreviewKeyEvent false
                                if (!desktopOn && activeTab == LynTab.GAME) return@onPreviewKeyEvent false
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
                                val direction = when (action) {
                                    ControlActions.MOVE_UP -> FocusDirection.Up
                                    ControlActions.MOVE_DOWN -> FocusDirection.Down
                                    ControlActions.MOVE_LEFT -> FocusDirection.Left
                                    else -> FocusDirection.Right
                                }
                                val isRawDpad = when (action) {
                                    ControlActions.MOVE_UP -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP
                                    ControlActions.MOVE_DOWN -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN
                                    ControlActions.MOVE_LEFT -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT
                                    else -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT
                                }
                                if (desktopOn) {
                                    if (rootFocused) {
                                        // No focused desktop item yet: start on the launcher menu button.
                                        if (repeat == 0) runCatching { desktopFocus.requestFocus() }
                                        true
                                    } else if (isRawDpad) {
                                        // Let Compose move focus between desktop items.
                                        false
                                    } else {
                                        if (repeat == 0) focusManager.moveFocus(direction)
                                        true
                                    }
                                } else if (bridge.editing) {
                                    if (repeat > 0) {
                                        true
                                    } else if (bridge.editMove?.invoke(dx, dy) == true) {
                                        true
                                    } else if (isRawDpad) {
                                        // No card selected yet: let focus move to a card or the edit toolbar.
                                        false
                                    } else {
                                        navMove(direction)
                                        true
                                    }
                                } else if (isRawDpad) {
                                    // From the shell frame, start at the active dock button. Else let Compose move focus
                                    // so sliders, text fields and scrollable areas keep their native key behavior.
                                    if (rootFocused) {
                                        focusDock()
                                        true
                                    } else {
                                        false
                                    }
                                } else {
                                    if (repeat == 0) navMove(direction) else true
                                }
                            }
                            ControlActions.SETTINGS -> {
                                if (repeat == 0) {
                                    if (desktopOn) launcherViewModel.setDesktopEnabled(false)
                                    selectTab(LynTab.CONFIG)
                                }
                                true
                            }
                            ControlActions.RADIAL -> {
                                if (!desktopOn) return@onPreviewKeyEvent false
                                if (repeat == 0 && launcherState.cyberGlass.desktopOn) {
                                    feedback?.dockTap()
                                    desktopRadialTick += 1
                                }
                                true
                            }
                            ControlActions.CONFIRM -> {
                                // The desktop search overlay takes CONFIRM itself and opens the chosen result.
                                if (desktopSearchActive) return@onPreviewKeyEvent false
                                // Every screen uses the same path: click the focused item if it handled
                                // the click, otherwise let the mapped key fall through to the screen.
                                if (repeat > 0) return@onPreviewKeyEvent true
                                if (desktopOn && rootFocused) {
                                    // No focused desktop item yet: start on the launcher menu button.
                                    runCatching { desktopFocus.requestFocus() }
                                    return@onPreviewKeyEvent true
                                }
                                when (native.keyCode) {
                                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                    android.view.KeyEvent.KEYCODE_ENTER,
                                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> return@onPreviewKeyEvent false
                                    else -> {
                                        // No focused control yet: start on the active dock button.
                                        if (rootFocused) {
                                            focusDock()
                                            true
                                        } else {
                                            // True when the focused control handled the click. When false,
                                            // the mapped key continues so controls with their own SELECT
                                            // handler (cards, app tiles) still run once.
                                            dispatchCenterClick(rootView)
                                        }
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
                        if (!desktopOn && activeTab == LynTab.GAME) return@pointerInteropFilter false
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
                                    navMove(direction)
                                }
                            }
                        }
                        true
                    }
                    .focusRequester(rootFocus)
                    .onFocusChanged { rootFocused = it.isFocused }
                    .focusable()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = if (isTablet) 16.dp else 10.dp, vertical = 8.dp),
            ) {
                if (desktopOn) {
                    // Cyber Glass desktop add-on: one accent palette and the cyber frame in desktop mode.
                    val cyber = LocalCyberGlass.current
                    val dexShown = remember(
                        dexPalette,
                        cyber.desktopOn,
                        cyber.accent,
                        cyber.glassColor,
                        autoAccent,
                        wallpaperBrightness,
                    ) {
                        if (cyber.desktopOn) {
                            cyberPalette(
                                dexPalette,
                                cyber.accent,
                                desktop = true,
                                accentOverride = autoAccent,
                                glassId = cyber.glassColor,
                                wallpaperBrightness = wallpaperBrightness,
                            )
                        } else {
                            dexPalette
                        }
                    }
                    CompositionLocalProvider(
                        LocalCyberDesktopScope provides cyber.desktopOn,
                        LocalCyberAutoAccent provides autoAccent,
                    ) {
                    LynPaletteScope(dexShown, dexStyle) {
                    DesktopScreen(
                        state = launcherState,
                        apps = displayApps,
                        launcherViewModel = launcherViewModel,
                        onLaunchApp = launchApp,
                        onAppLongPress = { appMenuTarget = it },
                        onOpenTab = { tab ->
                            launcherViewModel.setDesktopEnabled(false)
                            if (tab != null) {
                                openFolderId = null
                                selectTab(tab)
                            }
                        },
                        onOpenConfigSection = openConfigSection,
                        musicState = musicState,
                        media = media,
                        onPrev = onPrev,
                        onTogglePlay = onTogglePlay,
                        onNext = onNext,
                        onSeek = onSeek,
                        searchTick = desktopSearchTick,
                        finderTick = desktopFinderTick,
                        appsTick = appsShortcutTick,
                        panelTick = panelShortcutTick,
                        radialTick = desktopRadialTick,
                        clearRecentsTick = clearRecentsShortcutTick,
                        clearOneRecentTick = clearOneRecentShortcutTick,
                        panelContent = { tab ->
                            TabBody(
                                tab = tab,
                                viewModel = viewModel,
                                apps = displayApps,
                                bentoVariant = bentoVariant,
                                launcherState = launcherState,
                                launcherViewModel = launcherViewModel,
                                musicState = musicState,
                                media = media,
                                searchFocusRequest = 0,
                                openNoteId = null,
                                openNoteTick = 0,
                                onNoteRequestDone = {},
                                webAppEditId = null,
                                webAppEditTick = 0,
                                onWebAppEditDone = {},
                                configSectionId = null,
                                configSectionTick = 0,
                                onConfigSectionDone = {},
                                onPrev = onPrev,
                                onTogglePlay = onTogglePlay,
                                onNext = onNext,
                                onSeek = onSeek,
                                onSelectSession = onSelectSession,
                                onSelectMusicApp = onSelectMusicApp,
                                onPickArt = onPickArt,
                                onPickWallpaper = onPickWallpaper,
                                onImportPack = onImportPack,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onPickIntroVideo = onPickIntroVideo,
                                onExportPack = onExportPack,
                                onLaunchApp = launchApp,
                                onAppLongPress = { appMenuTarget = it },
                                onSelectTab = { next ->
                                    // Dock tabs inside the shell keep working: close desktop mode first.
                                    launcherViewModel.setDesktopEnabled(false)
                                    selectTab(next)
                                },
                                onSearch = { desktopSearchTick += 1 },
                                onBack = { goBackPage() },
                                onOpenFolder = openFolderStep,
                                showWallpaperPrompt = wallpaper.customMissing,
                            )
                        },
                        firstFocusRequester = desktopFocus,
                        modifier = Modifier.fillMaxSize(),
                    )
                    }
                    }
                } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (useRail) {
                        CommandRailDock(
                            pins = dockPins,
                            activeTab = activeTab,
                            onSelectTab = selectTab,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            selectedFocusRequester = dockFocus,
                            iconSize = dockIconDp,
                        )
                        Spacer(Modifier.width(gap))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (launcherState.design.backgroundCard) {
                                    Modifier.glass(
                                        fill = tabPalette.surfaceContrast,
                                        shape = windowShape,
                                        elevation = 22.dp,
                                        opacityScale = geometry.mainCardOpacity,
                                        blurScale = geometry.mainCardBlur,
                                    )
                                } else {
                                    // No card: the screen content sits directly on the wallpaper.
                                    Modifier
                                },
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
                                openNoteId = noteRequest,
                                openNoteTick = noteRequestTick,
                                onNoteRequestDone = { noteRequest = null },
                                webAppEditId = webAppEditRequest,
                                webAppEditTick = webAppEditTick,
                                onWebAppEditDone = { webAppEditRequest = null },
                                configSectionId = configSectionRequest,
                                configSectionTick = configSectionTick,
                                onConfigSectionDone = { configSectionRequest = null },
                                onPrev = onPrev,
                                onTogglePlay = onTogglePlay,
                                onNext = onNext,
                                onSeek = onSeek,
                                onSelectSession = onSelectSession,
                                onSelectMusicApp = onSelectMusicApp,
                                onPickArt = onPickArt,
                                onPickWallpaper = onPickWallpaper,
                                onImportPack = onImportPack,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onPickIntroVideo = onPickIntroVideo,
                                onExportPack = onExportPack,
                                onLaunchApp = launchApp,
                                onAppLongPress = { appMenuTarget = it },
                                onSelectTab = selectTab,
                                onSearch = openCommand,
                                onBack = { goBackPage() },
                                onOpenFolder = openFolderStep,
                                showWallpaperPrompt = wallpaper.customMissing,
                            )
                        }
                    }
                }
                if (!useRail) {
                    Spacer(Modifier.height(8.dp))
                    SplitPillDock(
                        pins = dockPins,
                        activeTab = activeTab,
                        onSelectTab = selectTab,
                        modifier = Modifier.fillMaxWidth(),
                        selectedFocusRequester = dockFocus,
                        iconSize = dockIconDp,
                    )
                }
                }
            }
            openFolderSpec?.let { folder ->
                FolderAppsDialog(
                    folder = folder,
                    apps = displayApps,
                    onDismiss = { closeFolderStep() },
                    onLaunch = { app ->
                        closeFolderStep()
                        launchApp(app)
                    },
                    onLongPress = { app -> openAppMenuFromFolder(app) },
                    onSaveApps = { packages ->
                        launcherViewModel.saveFolders(
                            launcherState.folders.map { if (it.id == folder.id) it.copy(packages = packages) else it },
                        )
                    },
                )
            }
        }

        appMenuTarget?.let { target ->
            val shortcuts = remember(target.packageName, target.activityName) {
                AppShortcuts.list(context, target.packageName)
            }
            AppActionDialog(
                app = target,
                shortcuts = shortcuts,
                onShortcut = { shortcut ->
                    AppShortcuts.launch(context, shortcut)
                    appMenuTarget = null
                },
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
                onEditWebApp = if (target.isWebApp) {
                    {
                        val id = WebApps.idFromPackage(target.packageName)
                        appMenuTarget = null
                        if (id != null) {
                            openFolderId = null
                            selectTab(LynTab.CONFIG)
                            webAppEditRequest = id
                            webAppEditTick += 1
                        }
                    }
                } else {
                    null
                },
            )
        }
        }
    }
}

/** One panel body: HOME, APPS, MEDIA, SYS, GAME or CONFIG. Shared by the tab shell and desktop windows. */
@Composable
internal fun TabBody(
    tab: LynTab,
    viewModel: AppListViewModel,
    apps: List<AppEntry>,
    bentoVariant: String,
    launcherState: LauncherUiState,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    searchFocusRequest: Int,
    openNoteId: String?,
    openNoteTick: Int,
    onNoteRequestDone: () -> Unit,
    webAppEditId: String?,
    webAppEditTick: Int,
    onWebAppEditDone: () -> Unit,
    configSectionId: String?,
    configSectionTick: Int,
    onConfigSectionDone: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
    onSelectSession: (String) -> Unit,
    onSelectMusicApp: (String, String) -> Unit,
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: (BackupMediaOptions) -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    onExportPack: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSelectTab: (LynTab) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    showWallpaperPrompt: Boolean,
) {
    val design = launcherState.design
    Box(modifier = Modifier.fillMaxSize()) {
    when (tab) {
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
            onSeek = onSeek,
            onPickArt = onPickArt,
            onPickWallpaper = onPickWallpaper,
            showWallpaperPrompt = showWallpaperPrompt,
            onLaunchApp = onLaunchApp,
            onOpenFolder = onOpenFolder,
            onAppLongPress = onAppLongPress,
            openNoteId = openNoteId,
            openNoteTick = openNoteTick,
            onNoteRequestDone = onNoteRequestDone,
            decorLayouts = launcherState.decorLayouts,
            decorEditMode = launcherState.decorEditMode,
            decorSelectedId = launcherState.decorSelectedId,
        )
        LynTab.APPS -> AppListScreen(
            viewModel = viewModel,
            focusRequest = searchFocusRequest,
            onAppLongPress = onAppLongPress,
        )
        LynTab.MEDIA -> MediaTabScreen(
            state = media,
            apps = apps,
            launcherState = launcherState,
            launcherViewModel = launcherViewModel,
            onSelectMusicApp = onSelectMusicApp,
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
            deck = design.gameDeck,
            favoritesFirst = design.gameFavoritesFirst,
            showAddTile = design.gameShowAdd,
            onSearch = onSearch,
            onLaunchApp = onLaunchApp,
            onAppLongPress = onAppLongPress,
            onSetGame = { app, isGame ->
                launcherViewModel.setAppGame(app.packageName, app.activityName, isGame)
            },
            onSetFavorite = { app, favorite ->
                launcherViewModel.setAppFavorite(app.packageName, app.activityName, favorite)
            },
            onBack = onBack,
            onSelectTab = onSelectTab,
        )
        LynTab.CONFIG -> ConfigTabScreen(
            state = launcherState,
            apps = apps,
            viewModel = launcherViewModel,
            onPickArt = { onPickArt(null) },
            onPickWallpaper = onPickWallpaper,
            onImportPack = onImportPack,
            onExportPack = onExportPack,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onPickIntroVideo = onPickIntroVideo,
            webAppEditId = webAppEditId,
            webAppEditTick = webAppEditTick,
            onWebAppEditDone = onWebAppEditDone,
            sectionRequestId = configSectionId,
            sectionRequestTick = configSectionTick,
            onSectionRequestDone = onConfigSectionDone,
        )
    }
    }
}

/** Tab shell: shows one panel at a time with the saved page transition. */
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
    openNoteId: String?,
    openNoteTick: Int,
    onNoteRequestDone: () -> Unit,
    webAppEditId: String?,
    webAppEditTick: Int,
    onWebAppEditDone: () -> Unit,
    configSectionId: String?,
    configSectionTick: Int,
    onConfigSectionDone: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
    onSelectSession: (String) -> Unit,
    onSelectMusicApp: (String, String) -> Unit,
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: (BackupMediaOptions) -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    onExportPack: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSelectTab: (LynTab) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    showWallpaperPrompt: Boolean,
) {
    val effects = LocalLynEffects.current
    val design = launcherState.design
    val savedEffect = PageTransitions.cleanEffect(design.pageTransitionEffect)
    val transitionEffect = when {
        effects.superPerformance -> PageTransitions.NONE
        effects.reducedMotion -> PageTransitions.NONE
        savedEffect == PageTransitions.NONE -> PageTransitions.NONE
        effects.performance -> PageTransitions.FADE
        else -> savedEffect
    }
    val transitionQuality = if (effects.performance) {
        PageTransitions.QUALITY_LOW
    } else {
        PageTransitions.cleanQuality(design.pageTransitionQuality)
    }
    val transitionMs = if (effects.performance) {
        PageTransitions.cleanSpeed(design.pageTransitionSpeedMs).coerceAtMost(140f).roundToInt()
    } else {
        PageTransitions.cleanSpeed(design.pageTransitionSpeedMs).roundToInt()
    }
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
            if (transitionEffect == PageTransitions.NONE) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                pageTransition(
                    effect = transitionEffect,
                    quality = transitionQuality,
                    durationMs = transitionMs,
                    forward = targetState.ordinal >= initialState.ordinal,
                )
            }
        },
        label = "dockPageTransition",
        modifier = Modifier.fillMaxSize(),
    ) { tab ->
        TabBody(
            tab = tab,
            viewModel = viewModel,
            apps = apps,
            bentoVariant = bentoVariant,
            launcherState = launcherState,
            launcherViewModel = launcherViewModel,
            musicState = musicState,
            media = media,
            searchFocusRequest = searchFocusRequest,
            openNoteId = openNoteId,
            openNoteTick = openNoteTick,
            onNoteRequestDone = onNoteRequestDone,
            webAppEditId = webAppEditId,
            webAppEditTick = webAppEditTick,
            onWebAppEditDone = onWebAppEditDone,
            configSectionId = configSectionId,
            configSectionTick = configSectionTick,
            onConfigSectionDone = onConfigSectionDone,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onSeek = onSeek,
            onSelectSession = onSelectSession,
            onSelectMusicApp = onSelectMusicApp,
            onPickArt = onPickArt,
            onPickWallpaper = onPickWallpaper,
            onImportPack = onImportPack,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onPickIntroVideo = onPickIntroVideo,
            onExportPack = onExportPack,
            onLaunchApp = onLaunchApp,
            onAppLongPress = onAppLongPress,
            onSelectTab = onSelectTab,
            onSearch = onSearch,
            onBack = onBack,
            onOpenFolder = onOpenFolder,
            showWallpaperPrompt = showWallpaperPrompt,
        )
    }
}

/** Builds the enter and exit motion for a dock page change. */
private fun pageTransition(
    effect: String,
    quality: String,
    durationMs: Int,
    forward: Boolean,
): ContentTransform {
    val low = PageTransitions.cleanQuality(quality) == PageTransitions.QUALITY_LOW
    val easing = if (low) LinearEasing else FastOutSlowInEasing
    val fadeSpec = tween<Float>(durationMillis = durationMs, easing = easing)
    val offsetSpec = tween<IntOffset>(durationMillis = durationMs, easing = easing)
    val travel = PageTransitions.travel(quality)
    val dir = if (forward) 1 else -1
    return when (PageTransitions.cleanEffect(effect)) {
        PageTransitions.SLIDE -> (
            slideInHorizontally(animationSpec = offsetSpec) { full ->
                (dir * full * travel).roundToInt()
            } + fadeIn(animationSpec = fadeSpec)
            ) togetherWith (
            slideOutHorizontally(animationSpec = offsetSpec) { full ->
                (-dir * full * travel).roundToInt()
            } + fadeOut(animationSpec = fadeSpec)
            )
        PageTransitions.ZOOM -> {
            val start = PageTransitions.zoomScale(quality)
            val end = 1f + (1f - start) * 0.6f
            (
                scaleIn(animationSpec = fadeSpec, initialScale = start) +
                    fadeIn(animationSpec = fadeSpec)
                ) togetherWith (
                scaleOut(animationSpec = fadeSpec, targetScale = end) +
                    fadeOut(animationSpec = fadeSpec)
                )
        }
        PageTransitions.RISE -> (
            slideInVertically(animationSpec = offsetSpec) { full ->
                (full * 0.32f * travel).roundToInt()
            } + fadeIn(animationSpec = fadeSpec)
            ) togetherWith (
            slideOutVertically(animationSpec = offsetSpec) { full ->
                -(full * 0.12f * travel).roundToInt()
            } + fadeOut(animationSpec = fadeSpec)
            )
        PageTransitions.FADE -> fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
        else -> EnterTransition.None togetherWith ExitTransition.None
    }
}
