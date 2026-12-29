package com.example.lynlauncher.ui

import android.bluetooth.BluetoothAdapter
import android.Manifest
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.lynlauncher.cyberglass.CyberAlarmScheduler
import com.example.lynlauncher.cyberglass.CyberGlassSettings
import com.example.lynlauncher.cyberglass.CyberRadialItem
import com.example.lynlauncher.cyberglass.CyberRadialPage
import com.example.lynlauncher.cyberglass.CyberRadialMenu
import com.example.lynlauncher.cyberglass.CyberRadialSlots
import com.example.lynlauncher.cyberglass.CyberWidgetStyle
import com.example.lynlauncher.cyberglass.CyberWidgetStyleDialog
import com.example.lynlauncher.cyberglass.CyberWidgetVariantDialog
import com.example.lynlauncher.cyberglass.CyberWidgets
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.desktop.DesktopNavService
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.DesktopItem
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.DockFolder
import com.example.lynlauncher.plugin.DesktopPanels
import com.example.lynlauncher.plugin.DesktopSearch
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopWindow
import com.example.lynlauncher.plugin.DesktopWindows
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.RecentPileStyles
import com.example.lynlauncher.theme.LocalLynCardOverrides
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Desktop Mode: a second layout over the wallpaper.
 * A LYN button in the dock opens a panel above the dock with the launcher menu, quick controls,
 * status readouts, battery and clock. No top bar sits under the Android status bar. An icon
 * grid with drag, snap and folders, and a floating glass dock with magnification, pinned apps,
 * a divider and recent apps. A full-screen app grid with pages and search and a center search overlay
 * for apps and settings sit over the desktop. LYN's own panels (Settings, Media, Widgets, Games)
 * open as windows with title bars, drag, resize, edge snapping, focus order and a saved layout.
 * The wallpaper, palette, glass and effect level come from the normal launcher.
 * A normal app cannot move, close or resize other apps' windows. These windows hold only LYN's
 * own panels. Wi-Fi, Bluetooth and brightness items open the Android panels. Volume changes
 * directly. Recent apps are the apps that LYN launched. Optional Usage access recents, the
 * persistent dock over other apps and freeform launch bounds are opt-in extras in CONFIG.
 * An optional app finder popup card holds all apps and folders and opens with Ctrl and a key
 * chosen in CONFIG. Drag an app or folder from the card onto the desktop grid to place it.
 * Drop an app onto a pinned dock icon to make a dock folder; tap that icon to open its apps.
 * Right-click a dock app or the dock bar for dock edit options. BACK and HOME stay in desktop
 * mode; only the toggle, the shortcut or the menu leaves it.
 */
@Composable
internal fun DesktopScreen(
    state: LauncherUiState,
    apps: List<AppEntry>,
    launcherViewModel: LauncherViewModel,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onOpenTab: (LynTab?) -> Unit,
    onOpenConfigSection: (String) -> Unit,
    panelContent: @Composable (LynTab) -> Unit,
    musicState: NowPlayingState,
    media: MediaUiState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
    searchTick: Int = 0,
    finderTick: Int = 0,
    appsTick: Int = 0,
    panelTick: Int = 0,
    radialTick: Int = 0,
    clearRecentsTick: Int = 0,
    clearOneRecentTick: Int = 0,
    firstFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    val effects = LocalLynEffects.current
    val bridge = LocalControllerBridge.current
    val bridgeOwner = remember { Any() }
    val context = LocalContext.current
    // The system alarm needs the notification permission on Android 13+. Ask only when an alarm turns on.
    val alarmPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val askAlarmPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 && !CyberAlarmScheduler.canPostNotifications(context)) {
            runCatching { alarmPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
    val desktop = state.desktop
    val folders = state.folders
    val appByKey = remember(apps) { apps.associateBy { appKey(it) } }
    val folderById = remember(folders) { folders.associateBy { it.id } }

    var menuOpen by remember { mutableStateOf(false) }
    var quickOpen by remember { mutableStateOf(false) }
    var appGridOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var dockOption by remember { mutableStateOf<DockOption?>(null) }
    var itemOption by remember { mutableStateOf<DesktopItem?>(null) }
    var refocusTick by remember { mutableIntStateOf(0) }
    var finderOpen by remember { mutableStateOf(false) }
    var openDockFolder by remember { mutableStateOf<String?>(null) }
    var dockFolderOption by remember { mutableStateOf<String?>(null) }
    var dockDropTarget by remember { mutableStateOf<String?>(null) }
    var dockPicker by remember { mutableStateOf<DockPicker?>(null) }
    var pileOpen by remember { mutableStateOf(false) }
    var pileHoverPile by remember { mutableStateOf(false) }
    var pileHoverFan by remember { mutableStateOf(false) }
    var pileHoverArmed by remember { mutableStateOf(false) }
    var pileBounds by remember { mutableStateOf(Rect.Zero) }
    var windowOverviewOpen by remember { mutableStateOf(false) }
    var gridMenuOpen by remember { mutableStateOf(false) }
    var gridMenuNote by remember { mutableStateOf<String?>(null) }
    var folderAddAnchor by remember { mutableStateOf<String?>(null) }
    var widgetEdit by remember { mutableStateOf(false) }
    var widgetAddOpen by remember { mutableStateOf(false) }
    var radialOpen by remember { mutableStateOf(false) }
    var widgetOptions by remember { mutableStateOf<String?>(null) }
    var widgetLook by remember { mutableStateOf<String?>(null) }
    var widgetPick by remember { mutableStateOf<String?>(null) }
    var widgetStyle by remember { mutableStateOf<String?>(null) }
    var widgetCyberStyle by remember { mutableStateOf<String?>(null) }
    var widgetNote by remember { mutableStateOf<String?>(null) }
    var widgetControls by remember { mutableStateOf<String?>(null) }
    var navPrompt by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val dragState = remember { FinderDragState() }
    val dragSpace = remember { DesktopDragSpace() }
    var finderDropCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // ---- desktop windows: layout, drag, resize, snap, focus order and minimize ----
    var localWindows by remember { mutableStateOf(desktop.windows) }
    LaunchedEffect(desktop.windows) { localWindows = desktop.windows }
    val commitWindows: (List<DesktopWindow>) -> Unit = { next ->
        val clean = DesktopWindows.clean(next)
        localWindows = clean
        launcherViewModel.saveDesktopWindows(clean)
    }
    val openWindows = localWindows.filter { it.open && !it.minimized }
    val minimizedWindows = localWindows.filter { it.open && it.minimized }
    val focusedPanel = openWindows.maxByOrNull { it.z }?.panel
    val windowFocusRequesters = remember { DesktopPanels.ALL.associateWith { FocusRequester() } }
    var dragPanel by remember { mutableStateOf<String?>(null) }
    var snapHint by remember { mutableStateOf<SnapHint?>(null) }
    var windowFocusTick by remember { mutableIntStateOf(0) }
    var windowFocusPanel by remember { mutableStateOf<String?>(null) }
    val topZ: () -> Int = { localWindows.maxOfOrNull { it.z } ?: 0 }
    val raise: (String) -> List<DesktopWindow> = { panel ->
        val z = (topZ() + 1).coerceAtMost(DesktopWindows.MAX_Z)
        localWindows.map { w -> if (w.panel == panel) w.copy(z = z) else w }
    }
    val openPanel: (String) -> Unit = { panel ->
        if (DesktopPanels.clean(panel) != null) {
            commitWindows(
                localWindows.map { w ->
                    if (w.panel == panel) w.copy(open = true, minimized = false, z = (topZ() + 1).coerceAtMost(DesktopWindows.MAX_Z)) else w
                },
            )
            feedback?.folderOpen()
            windowFocusPanel = panel
            windowFocusTick += 1
        }
    }
    val closeWindow: (String) -> Unit = { panel ->
        commitWindows(
            localWindows.map { w ->
                if (w.panel == panel) w.copy(open = false, minimized = false) else w
            },
        )
    }
    val minimizeWindow: (String) -> Unit = { panel ->
        commitWindows(localWindows.map { w -> if (w.panel == panel) w.copy(minimized = true) else w })
    }
    val restoreWindow: (String) -> Unit = { panel ->
        val z = (topZ() + 1).coerceAtMost(DesktopWindows.MAX_Z)
        commitWindows(
            localWindows.map { w ->
                if (w.panel == panel) w.copy(minimized = false, open = true, z = z) else w
            },
        )
        if (DesktopPanels.clean(panel) != null) {
            windowFocusPanel = panel
            windowFocusTick += 1
        }
    }
    val focusWindow: (String) -> Unit = { panel ->
        val win = localWindows.firstOrNull { it.panel == panel }
        if (win != null && win.open && win.panel != focusedPanel) commitWindows(raise(panel))
    }
    val moveWindow: (String, Float, Float) -> Unit = { panel, dx, dy ->
        localWindows = localWindows.map { w ->
            if (w.panel != panel || w.maximized) {
                w
            } else {
                w.copy(
                    x = (w.x + dx).coerceIn(0f, 1f - w.w),
                    y = (w.y + dy).coerceIn(0f, 1f - w.h),
                )
            }
        }
        val moved = localWindows.firstOrNull { it.panel == panel }
        snapHint = if (moved == null || moved.maximized) {
            null
        } else {
            when {
                moved.x <= SNAP_EDGE -> SnapHint.LEFT
                moved.x + moved.w >= 1f - SNAP_EDGE -> SnapHint.RIGHT
                moved.y <= SNAP_EDGE -> SnapHint.TOP
                else -> null
            }
        }
    }
    val finishMove: (String) -> Unit = { panel ->
        val hint = snapHint
        snapHint = null
        dragPanel = null
        commitWindows(
            localWindows.map { w ->
                if (w.panel != panel) {
                    w
                } else {
                    when (hint) {
                        SnapHint.LEFT -> w.copy(x = 0f, y = 0f, w = 0.5f, h = 1f, maximized = false)
                        SnapHint.RIGHT -> w.copy(x = 0.5f, y = 0f, w = 0.5f, h = 1f, maximized = false)
                        SnapHint.TOP -> w.copy(maximized = true)
                        null -> w
                    }
                }
            },
        )
    }
    val resizeWindow: (String, Float, Float) -> Unit = { panel, dw, dh ->
        localWindows = localWindows.map { w ->
            if (w.panel != panel || w.maximized) {
                w
            } else {
                w.copy(
                    w = (w.w + dw).coerceIn(DesktopWindows.MIN_SIZE, 1f - w.x),
                    h = (w.h + dh).coerceIn(DesktopWindows.MIN_SIZE, 1f - w.y),
                )
            }
        }
    }
    val finishResize: () -> Unit = { commitWindows(localWindows) }
    val toggleMaximize: (String) -> Unit = { panel ->
        commitWindows(localWindows.map { w -> if (w.panel == panel) w.copy(maximized = !w.maximized) else w })
    }
    // Keyboard and controller focus lands on the opened or restored window title bar.
    LaunchedEffect(windowFocusTick) {
        if (windowFocusTick > 0) {
            val panel = windowFocusPanel ?: return@LaunchedEffect
            withFrameNanos { }
            withFrameNanos { }
            runCatching { windowFocusRequesters[panel]?.requestFocus() }
        }
    }

    // Optional usage recents refresh when the desktop opens or the option changes.
    LaunchedEffect(desktop.usageRecents) {
        if (desktop.usageRecents) launcherViewModel.refreshUsageRecents()
    }

    // Saved dock pins or defaults. Missing apps are left out.
    val pinnedKeys = remember(desktop.dockPins, appByKey) {
        (desktop.dockPins ?: defaultDockPins(apps)).filter { it in appByKey }
    }
    // Extra apps inside each pinned dock folder, keyed by the anchor icon. Missing apps are left out.
    val dockFolderApps = remember(desktop.dockFolders, appByKey) {
        desktop.dockFolders.mapNotNull { folder ->
            val apps = folder.apps.filter { it in appByKey }
            if (apps.isEmpty()) null else folder.anchor to apps
        }.toMap()
    }
    // Launcher launches first, then optional Usage access recents matched to installed apps.
    val launcherRecentKeys = remember(desktop.recents, appByKey) {
        desktop.recents.filter { it in appByKey }
    }
    val usageRecentKeys = remember(desktop.usageRecents, desktop.usageRecentPackages, apps) {
        if (!desktop.usageRecents) {
            emptyList()
        } else {
            desktop.usageRecentPackages.mapNotNull { pkg ->
                apps.firstOrNull { it.packageName == pkg }?.let { appKey(it) }
            }
        }
    }
    val recentKeys = remember(launcherRecentKeys, usageRecentKeys) {
        (launcherRecentKeys + usageRecentKeys).distinct().take(DesktopSettings.MAX_DOCK)
    }
    // The dock shows the chosen number of recents straight; older ones sit in the recent pile.
    val shownRecentKeys = remember(recentKeys, desktop.showRecents, desktop.recentCount) {
        if (desktop.showRecents) recentKeys.take(desktop.recentCount) else emptyList()
    }
    val pileRecentKeys = remember(recentKeys, desktop.showRecents, desktop.recentCount) {
        if (desktop.showRecents) recentKeys.drop(desktop.recentCount) else emptyList()
    }
    val pileApps = remember(pileRecentKeys, appByKey) { pileRecentKeys.mapNotNull { appByKey[it] } }
    val appsByPackage = remember(apps) { apps.groupBy { it.packageName } }
    val gridItems = remember(desktop.grid, apps, folders, desktop.finder) {
        when {
            desktop.grid != null -> desktop.grid
            // Finder card on: the desktop starts empty. Apps stay in the card until you drag them.
            desktop.finder -> emptyList()
            else -> defaultDesktopGrid(apps, folders)
        }
    }
    // Saved items whose app or folder is gone stay out of the grid. They are not saved away.
    val liveItems = remember(gridItems, appByKey, folderById) {
        gridItems.filter { item ->
            when (item.kind) {
                DesktopSettings.KIND_APP -> item.ref in appByKey
                DesktopSettings.KIND_FOLDER -> item.ref in folderById
                else -> false
            }
        }
    }
    val openFolder = openFolderId?.let { folderById[it] }
    LaunchedEffect(openFolderId, folders) {
        if (openFolderId != null && folders.none { it.id == openFolderId }) openFolderId = null
    }
    LaunchedEffect(desktop.widgets.isEmpty()) {
        if (desktop.widgets.isEmpty() && widgetEdit) widgetEdit = false
    }
    LaunchedEffect(openDockFolder, dockFolderApps, pinnedKeys) {
        val anchor = openDockFolder
        if (anchor != null && (anchor !in pinnedKeys || anchor !in dockFolderApps)) openDockFolder = null
    }

    val refocusDesktop: () -> Unit = { refocusTick += 1 }
    // Focus goes back to the launcher menu button after an overlay closes.
    LaunchedEffect(refocusTick) {
        if (refocusTick > 0) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { firstFocusRequester?.requestFocus() }
        }
    }
    // Ctrl+Space or the SEARCH key opens the center search over the desktop. Old ticks are ignored.
    var lastSearchTick by remember { mutableIntStateOf(searchTick) }
    LaunchedEffect(searchTick) {
        if (searchTick > lastSearchTick) {
            lastSearchTick = searchTick
            menuOpen = false
            quickOpen = false
            appGridOpen = false
            finderOpen = false
            settingsOpen = false
            openFolderId = null
            searchOpen = true
        }
    }
    // Ctrl + the chosen finder key opens or closes the app finder popup card. Old ticks are ignored.
    var lastFinderTick by remember { mutableIntStateOf(finderTick) }
    LaunchedEffect(finderTick) {
        if (finderTick > lastFinderTick) {
            lastFinderTick = finderTick
            if (desktop.finder) {
                if (finderOpen) {
                    finderOpen = false
                    refocusDesktop()
                } else {
                    menuOpen = false
                    quickOpen = false
                    appGridOpen = false
                    searchOpen = false
                    settingsOpen = false
                    openFolderId = null
                    finderOpen = true
                }
            }
        }
    }
    LaunchedEffect(desktop.finder) {
        if (!desktop.finder) finderOpen = false
    }
    // Closes the recent-app pile and resets its hover state.
    val closePile: () -> Unit = {
        pileOpen = false
        pileHoverArmed = false
        pileHoverFan = false
    }
    // Ctrl + the chosen APPS key opens or closes the full-screen app grid. Old ticks are ignored.
    var lastAppsTick by remember { mutableIntStateOf(appsTick) }
    LaunchedEffect(appsTick) {
        if (appsTick > lastAppsTick) {
            lastAppsTick = appsTick
            menuOpen = false
            quickOpen = false
            searchOpen = false
            finderOpen = false
            openFolderId = null
            openDockFolder = null
            windowOverviewOpen = false
            closePile()
            if (appGridOpen) {
                appGridOpen = false
                refocusDesktop()
            } else {
                settingsOpen = false
                appGridOpen = true
            }
        }
    }
    // Ctrl + the chosen panel key opens or closes the LYN dock panel. Old ticks are ignored.
    var lastPanelTick by remember { mutableIntStateOf(panelTick) }
    LaunchedEffect(panelTick) {
        if (panelTick > lastPanelTick) {
            lastPanelTick = panelTick
            feedback?.dockTap()
            openDockFolder = null
            finderOpen = false
            appGridOpen = false
            searchOpen = false
            windowOverviewOpen = false
            closePile()
            settingsOpen = false
            if (menuOpen || quickOpen) {
                menuOpen = false
                quickOpen = false
                refocusDesktop()
            } else {
                menuOpen = true
                refocusDesktop()
            }
        }
    }
    // Radial shortcut (Ctrl + the chosen radial key or the mapped key): toggles the overlay when the add-on is on.
    var lastRadialTick by remember { mutableIntStateOf(radialTick) }
    LaunchedEffect(radialTick) {
        if (radialTick > lastRadialTick) {
            lastRadialTick = radialTick
            if (state.cyberGlass.desktopOn) {
                if (radialOpen) {
                    radialOpen = false
                    refocusDesktop()
                } else {
                    menuOpen = false
                    quickOpen = false
                    appGridOpen = false
                    searchOpen = false
                    finderOpen = false
                    settingsOpen = false
                    widgetAddOpen = false
                    windowOverviewOpen = false
                    openFolderId = null
                    openDockFolder = null
                    closePile()
                    radialOpen = true
                }
            }
        }
    }
    // BACK closes the topmost desktop overlay, then the focused window. The shell then leaves
    // desktop mode. Panel handlers (CONFIG search, HOME edit mode) run before this handler.
    SideEffect {
        bridge.desktopSearchKeys = searchOpen
        bridge.desktopRadialOpen = radialOpen
        bridge.setDesktopBack(bridgeOwner) {
            when {
                radialOpen -> {
                    radialOpen = false
                    refocusDesktop()
                    true
                }
                widgetEdit -> {
                    widgetEdit = false
                    refocusDesktop()
                    true
                }
                pileOpen -> {
                    closePile()
                    refocusDesktop()
                    true
                }
                windowOverviewOpen -> {
                    windowOverviewOpen = false
                    refocusDesktop()
                    true
                }
                searchOpen -> {
                    searchOpen = false
                    refocusDesktop()
                    true
                }
                appGridOpen -> {
                    appGridOpen = false
                    refocusDesktop()
                    true
                }
                finderOpen -> {
                    finderOpen = false
                    refocusDesktop()
                    true
                }
                quickOpen -> {
                    quickOpen = false
                    refocusDesktop()
                    true
                }
                settingsOpen -> {
                    settingsOpen = false
                    refocusDesktop()
                    true
                }
                menuOpen -> {
                    menuOpen = false
                    refocusDesktop()
                    true
                }
                openFolderId != null -> {
                    openFolderId = null
                    true
                }
                openDockFolder != null -> {
                    openDockFolder = null
                    refocusDesktop()
                    true
                }
                else -> {
                    val top = openWindows.maxByOrNull { it.z }
                    if (top != null) {
                        closeWindow(top.panel)
                        true
                    } else {
                        false
                    }
                }
            }
        }
    }
    DisposableEffect(bridge, bridgeOwner) {
        onDispose {
            bridge.desktopSearchKeys = false
            bridge.setDesktopBack(bridgeOwner, null)
        }
    }

    val toggleDockApp: (AppEntry) -> Unit = { app ->
        val key = appKey(app)
        if (key in pinnedKeys) {
            // Removing a pin also removes its dock folder and any folder that holds this app.
            val nextFolders = desktop.dockFolders.filterNot { it.anchor == key || key in it.apps }
            launcherViewModel.saveDesktopDock(pinnedKeys.filterNot { it == key })
            if (nextFolders != desktop.dockFolders) launcherViewModel.saveDesktopDockFolders(nextFolders)
            feedback?.toggle()
        } else if (pinnedKeys.size < DesktopSettings.MAX_DOCK) {
            // A standalone pin leaves any dock folder that held it.
            val nextFolders = desktop.dockFolders.mapNotNull { folder ->
                if (key !in folder.apps) {
                    folder
                } else {
                    val rest = folder.apps.filterNot { it == key }
                    if (rest.isEmpty()) null else folder.copy(apps = rest)
                }
            }
            launcherViewModel.saveDesktopDock(pinnedKeys + key)
            if (nextFolders != desktop.dockFolders) launcherViewModel.saveDesktopDockFolders(nextFolders)
            feedback?.toggle()
        }
    }
    // Pinned dock slot under a root pointer point, or null when the point is elsewhere.
    val dockKeyAtPoint: (Offset) -> String? = { point ->
        dragSpace.dockKeyAt(point)?.takeIf { it in pinnedKeys }
    }
    // Open dock folder popup under a root pointer point, or null when the point is outside it.
    val dockFolderPopupAt: (Offset) -> String? = { point ->
        val anchor = openDockFolder
        val open = anchor != null && anchor in pinnedKeys && anchor in dockFolderApps
        if (open && dragSpace.dockFolderRect.contains(point)) anchor else null
    }
    // Drop target for an app drag: the open dock folder popup, else a pinned dock icon.
    val dockDropAnchorAt: (Offset) -> String? = { point ->
        dockFolderPopupAt(point) ?: dockKeyAtPoint(point)
    }
    // The popup card clears its measured bounds when it closes, so old bounds never catch a drop.
    // Closing the popup puts focus back on the LYN dock button, so the D-pad keeps working.
    var dockFolderWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(openDockFolder) {
        if (openDockFolder == null) {
            dragSpace.dockFolderRect = Rect.Zero
            if (dockFolderWasOpen) {
                dockFolderWasOpen = false
                refocusDesktop()
            }
        } else {
            dockFolderWasOpen = true
        }
    }
    // Recent pile: tap or mouse hover opens it. It closes when the pointer leaves both the
    // pile icon and the popped-out apps, or when another overlay opens.
    LaunchedEffect(pileHoverPile, pileHoverFan) {
        if (pileHoverPile || pileHoverFan) {
            if (pileHoverPile) pileHoverArmed = true
            if (pileRecentKeys.isNotEmpty()) pileOpen = true
        } else if (pileOpen && pileHoverArmed) {
            delay(260)
            if (!pileHoverPile && !pileHoverFan) {
                pileOpen = false
                pileHoverArmed = false
            }
        }
    }
    LaunchedEffect(menuOpen, quickOpen, appGridOpen, searchOpen, finderOpen, openDockFolder) {
        if (menuOpen || quickOpen || appGridOpen || searchOpen || finderOpen || openDockFolder != null) {
            closePile()
        }
    }
    LaunchedEffect(pileRecentKeys.isEmpty()) {
        if (pileRecentKeys.isEmpty()) {
            if (pileOpen) refocusDesktop()
            closePile()
        }
    }
    // Drops an app onto a pinned dock icon: the icon becomes a dock folder, or grows by one app.
    val addToDockFolder: (String, String) -> Boolean = { droppedKey, anchor ->
        val already = desktop.dockFolders.firstOrNull { it.anchor == anchor }?.apps.orEmpty()
        val allowed = droppedKey != anchor &&
            droppedKey !in already &&
            already.size < DesktopSettings.MAX_DOCK_FOLDER_APPS
        if (!allowed) {
            false
        } else {
            val nextFolders = desktop.dockFolders.mapNotNull { folder ->
                when {
                    folder.anchor == anchor -> folder.copy(apps = folder.apps + droppedKey)
                    folder.anchor == droppedKey -> null
                    droppedKey in folder.apps -> {
                        val rest = folder.apps.filterNot { it == droppedKey }
                        if (rest.isEmpty()) null else folder.copy(apps = rest)
                    }
                    else -> folder
                }
            }.let { list ->
                if (list.none { it.anchor == anchor }) list + DockFolder(anchor, listOf(droppedKey)) else list
            }
            launcherViewModel.saveDesktopDock(pinnedKeys.filterNot { it == droppedKey })
            launcherViewModel.saveDesktopDockFolders(nextFolders)
            feedback?.folderOpen()
            true
        }
    }
    val removeRecent: (String) -> Unit = { key ->
        launcherViewModel.removeDesktopRecent(key)
    }
    // Clears every recent app from the dock and the pile.
    val clearRecents: () -> Unit = {
        launcherViewModel.clearDesktopRecents()
        closePile()
        feedback?.toggle()
    }
    // Ctrl + the chosen clear key removes every recent app from the dock and pile.
    var lastClearRecentsTick by remember { mutableIntStateOf(clearRecentsTick) }
    LaunchedEffect(clearRecentsTick) {
        if (clearRecentsTick > lastClearRecentsTick) {
            lastClearRecentsTick = clearRecentsTick
            if (recentKeys.isNotEmpty()) clearRecents()
        }
    }
    // Ctrl + the chosen clear-one key removes the oldest recent app. Press again for one more.
    // The merged list covers both launcher recents and Usage access recents.
    var lastClearOneRecentTick by remember { mutableIntStateOf(clearOneRecentTick) }
    LaunchedEffect(clearOneRecentTick) {
        if (clearOneRecentTick > lastClearOneRecentTick) {
            lastClearOneRecentTick = clearOneRecentTick
            val oldest = recentKeys.lastOrNull()
            if (oldest != null && launcherViewModel.removeDesktopRecent(oldest)) feedback?.toggle()
        }
    }
    val launch: (AppEntry) -> Unit = { app ->
        feedback?.mediaButton()
        onLaunchApp(app)
    }
    val finderShortcut = remember(desktop.finderKey) { "CTRL+" + KeyNames.label(desktop.finderKey) }
    // Places a finder item on the desktop grid: moves it when already there, else adds at a free cell.
    val placeFinderItem: (FinderDragItem, Int, Int) -> Unit = { item, col, row ->
        val current = liveItems.toMutableList()
        val existingIndex = current.indexOfFirst { it.kind == item.kind && it.ref == item.ref }
        val landed: Boolean = if (existingIndex >= 0) {
            val from = current[existingIndex]
            val targetIndex = current.indexOfFirst {
                !(it.kind == from.kind && it.ref == from.ref) && it.col == col && it.row == row
            }
            if (targetIndex < 0) {
                current[existingIndex] = from.copy(col = col, row = row)
            } else {
                val target = current[targetIndex]
                current[existingIndex] = from.copy(col = target.col, row = target.row)
                current[targetIndex] = target.copy(col = from.col, row = from.row)
            }
            true
        } else if (current.size >= DesktopSettings.MAX_GRID_ITEMS) {
            false
        } else {
            val free = nearestFreeCell(current, col, row, dragSpace.cols, dragSpace.rows)
            if (free != null) {
                current.add(DesktopItem(item.kind, item.ref, free.first, free.second))
                true
            } else {
                false
            }
        }
        if (landed) {
            launcherViewModel.saveDesktopGrid(current)
            feedback?.dockTap()
        }
    }
    // Drops a grid item on a cell: joins a folder, swaps icons, or moves to a free cell.
    val moveGridItem: (DesktopItem, Int, Int) -> Unit = dropGrid@{ from, targetCol, targetRow ->
        val current = liveItems.toMutableList()
        val fromIndex = current.indexOfFirst { it.kind == from.kind && it.ref == from.ref }
        if (fromIndex < 0) return@dropGrid
        val targetIndex = current.indexOfFirst {
            it.col == targetCol && it.row == targetRow && !(it.kind == from.kind && it.ref == from.ref)
        }
        if (targetIndex < 0) {
            current[fromIndex] = from.copy(col = targetCol, row = targetRow)
            launcherViewModel.saveDesktopGrid(current)
            feedback?.dockTap()
        } else {
            val target = current[targetIndex]
            if (from.kind == DesktopSettings.KIND_APP && target.kind == DesktopSettings.KIND_FOLDER) {
                // Drop an app on a folder: it joins the folder and leaves the grid.
                val app = appByKey[from.ref]
                val folder = folderById[target.ref]
                if (app != null && folder != null) {
                    if (app.packageName !in folder.packages) {
                        launcherViewModel.saveFolders(
                            state.folders.map {
                                if (it.id == folder.id) {
                                    it.copy(packages = folder.packages + app.packageName)
                                } else {
                                    it
                                }
                            },
                        )
                    }
                    current.removeAt(fromIndex)
                    launcherViewModel.saveDesktopGrid(current)
                    feedback?.folderOpen()
                }
            } else {
                // Drop on another icon: swap the two cells.
                current[fromIndex] = from.copy(col = target.col, row = target.row)
                current[targetIndex] = target.copy(col = from.col, row = from.row)
                launcherViewModel.saveDesktopGrid(current)
                feedback?.dockTap()
            }
        }
    }
    // Grid drags that start on the dock folder popup backdrop reuse the finder drag ghost
    // and drop targets, so the open popup no longer blocks desktop grid drags.
    val gridDragStart: (Offset) -> Boolean = { rootPoint ->
        val cell = dragSpace.cellAt(rootPoint)
        val item = cell?.let { (col, row) ->
            liveItems.firstOrNull {
                it.kind == DesktopSettings.KIND_APP && it.col == col && it.row == row
            }
        }
        if (item != null) {
            dragState.item = FinderDragItem(DesktopSettings.KIND_APP, item.ref)
            dragState.pos = rootPoint
            finderDropCell = if (dockFolderPopupAt(rootPoint) != null) null else cell
            dockDropTarget = dockDropAnchorAt(rootPoint)
            true
        } else {
            false
        }
    }
    val gridDragMove: (Offset) -> Unit = { rootPoint ->
        dragState.pos = rootPoint
        // Over the open dock folder popup, no grid cell highlights.
        val cell = if (dockFolderPopupAt(rootPoint) != null) null else dragSpace.cellAt(rootPoint)
        if (cell != finderDropCell) finderDropCell = cell
        val dockKey = dockDropAnchorAt(rootPoint)
        if (dockKey != dockDropTarget) dockDropTarget = dockKey
    }
    val gridDragEnd: (Offset) -> Unit = { rootPoint ->
        val item = dragState.item
        dragState.item = null
        finderDropCell = null
        dockDropTarget = null
        if (item != null && item.kind == DesktopSettings.KIND_APP) {
            val dockKey = dockDropAnchorAt(rootPoint)
            if (dockKey != null) {
                if (addToDockFolder(item.ref, dockKey)) {
                    launcherViewModel.saveDesktopGrid(
                        liveItems.filterNot { it.kind == item.kind && it.ref == item.ref },
                    )
                }
            } else {
                val cell = dragSpace.cellAt(rootPoint)
                val from = liveItems.firstOrNull { it.kind == item.kind && it.ref == item.ref }
                if (cell != null && from != null) moveGridItem(from, cell.first, cell.second)
            }
        }
    }
    val gridDragCancel: () -> Unit = {
        dragState.item = null
        finderDropCell = null
        dockDropTarget = null
    }
    // Grid cleanup: sort folders then apps, or close gaps and keep the current order.
    val arrangeGrid: (Boolean) -> Unit = arrange@{ sort ->
        val cols = dragSpace.cols
        val capacity = cols * dragSpace.rows
        if (dragSpace.gridRect.width <= 0f || cols <= 0 || capacity <= 0 || liveItems.size > capacity) {
            gridMenuNote = "DESKTOP GRID IS FULL OR NOT READY. NO ITEMS MOVED."
            return@arrange
        }
        val ordered = if (sort) {
            liveItems.sortedWith(
                compareBy<DesktopItem> { if (it.kind == DesktopSettings.KIND_FOLDER) 0 else 1 }
                    .thenBy { item ->
                        if (item.kind == DesktopSettings.KIND_FOLDER) {
                            folderById[item.ref]?.title.orEmpty().lowercase()
                        } else {
                            appByKey[item.ref]?.label.orEmpty().lowercase()
                        }
                    },
            )
        } else {
            liveItems.sortedWith(compareBy<DesktopItem> { it.row }.thenBy { it.col })
        }
        val next = ordered.mapIndexed { index, item -> item.copy(col = index % cols, row = index / cols) }
        launcherViewModel.saveDesktopGrid(next)
        feedback?.dockTap()
        gridMenuNote = null
        gridMenuOpen = false
    }
    // Desktop widgets: add at a free spot, then move, resize, restyle or remove each one.
    val addWidget: (String) -> Boolean = addW@{ type ->
        val next = DesktopWidgets.added(desktop.widgets, type) ?: return@addW false
        launcherViewModel.saveDesktopWidgets(next)
        if (DesktopWidgets.cleanType(type) == CyberWidgets.CG_ALARM) askAlarmPermission()
        feedback?.dockTap()
        true
    }
    val addAppWidget: (AppEntry) -> Boolean = { app ->
        val next = DesktopWidgets.added(
            desktop.widgets,
            BentoCardTypes.APP,
            packageName = app.packageName,
            activityName = app.activityName,
        )
        if (next == null) {
            false
        } else {
            launcherViewModel.saveDesktopWidgets(next)
            feedback?.dockTap()
            true
        }
    }
    val addFolderWidget: (FolderSpec) -> Boolean = { folder ->
        val next = DesktopWidgets.added(desktop.widgets, BentoCardTypes.FOLDER, folderId = folder.id)
        if (next == null) {
            false
        } else {
            launcherViewModel.saveDesktopWidgets(next)
            feedback?.dockTap()
            true
        }
    }
    // Desktop add-on: moving and resizing snaps to a small grid and to the left, right, top and bottom edges.
    val snapDesk = state.cyberGlass.desktopOn
    val moveWidget: (DesktopWidget, Float, Float) -> Unit = { widget, nx, ny ->
        val x = if (snapDesk) snapCyberAxis(nx, widget.w) else nx
        val y = if (snapDesk) snapCyberAxis(ny, widget.h) else ny
        launcherViewModel.saveDesktopWidgets(
            desktop.widgets.map { if (it.id == widget.id) it.copy(x = x, y = y) else it },
        )
        feedback?.dockTap()
    }
    val resizeWidget: (DesktopWidget, Float, Float) -> Unit = { widget, nw, nh ->
        val w = if (snapDesk) snapCyberSize(nw, DesktopWidgets.MIN_W, 1f - widget.x) else nw
        val h = if (snapDesk) snapCyberSize(nh, DesktopWidgets.MIN_H, 1f - widget.y) else nh
        launcherViewModel.saveDesktopWidgets(
            desktop.widgets.map { if (it.id == widget.id) it.copy(w = w, h = h) else it },
        )
        feedback?.dockTap()
    }
    val changeWidget: (String, (DesktopWidget) -> DesktopWidget) -> Unit = { id, change ->
        launcherViewModel.saveDesktopWidgets(
            desktop.widgets.map { if (it.id == id) change(it) else it },
        )
        feedback?.dockTap()
    }
    // Dex home: the desktop home surface that stays in desktop mode. It closes every overlay,
    // leaves widget edit mode and minimizes open LYN panel windows to the tray, like Home on DeX.
    val dexHome: () -> Unit = {
        feedback?.dockTap()
        menuOpen = false
        settingsOpen = false
        quickOpen = false
        appGridOpen = false
        searchOpen = false
        finderOpen = false
        widgetAddOpen = false
        windowOverviewOpen = false
        radialOpen = false
        gridMenuOpen = false
        openFolderId = null
        openDockFolder = null
        dockOption = null
        itemOption = null
        dockFolderOption = null
        dockPicker = null
        widgetOptions = null
        widgetLook = null
        widgetPick = null
        widgetStyle = null
        widgetCyberStyle = null
        widgetNote = null
        widgetControls = null
        widgetEdit = false
        navPrompt = false
        closePile()
        if (localWindows.any { it.open && !it.minimized }) {
            commitWindows(localWindows.map { w -> if (w.open && !w.minimized) w.copy(minimized = true) else w })
        }
        refocusDesktop()
    }
    // Native navigation: TABLET HOME opens the tablet home screen (or the LYN HOME tab when LYN is
    // the default home). RECENTS uses the optional LYN desktop navigation accessibility service.
    val nativeHome: () -> Unit = {
        feedback?.dockTap()
        if (DesktopExtras.homeIsSelf(context)) {
            onOpenTab(LynTab.HOME)
        } else {
            DesktopExtras.openHome(context)
        }
    }
    val nativeRecents: () -> Unit = {
        feedback?.dockTap()
        if (!DesktopNavService.recents()) navPrompt = true
    }
    val appsShortcut = remember(desktop.appsKey) { "CTRL+" + KeyNames.label(desktop.appsKey) }
    val clearRecentsShortcut = remember(desktop.clearRecentsKey) {
        "CTRL+" + KeyNames.label(desktop.clearRecentsKey)
    }
    val keyMappingsNow = LocalKeyMappings.current
    val radialShortcut = remember(keyMappingsNow, desktop.radialKey) {
        "CTRL+" + KeyNames.label(desktop.radialKey) + " · " + KeyNames.label(keyMappingsNow.keyFor(ControlActions.RADIAL))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { dragSpace.rootOrigin = it.positionInRoot() },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // No top bar: the LYN button in the dock opens the panel instead.
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
            // Desktop widgets sit on the desktop surface. In normal mode the icon grid draws
            // above them, so a widget never hides an icon or blocks its tap, drag or long press.
            // In widget edit mode the widget layer rises above the grid so drags, the corner
            // grip and the OPTIONS chip work anywhere. Windows, dock and overlays stay on top.
            if (desktop.widgets.isNotEmpty()) {
                DesktopWidgetLayer(
                    widgets = desktop.widgets,
                    editMode = widgetEdit,
                    apps = apps,
                    folders = folders,
                    musicState = musicState,
                    onMove = moveWidget,
                    onResize = resizeWidget,
                    onUpdate = { updated ->
                        if (updated.type == CyberWidgets.CG_ALARM && updated.alarmOn) askAlarmPermission()
                        launcherViewModel.saveDesktopWidgets(
                            desktop.widgets.map { if (it.id == updated.id) updated else it },
                        )
                    },
                    onOptions = { widget ->
                        feedback?.dockTap()
                        widgetOptions = widget.id
                    },
                    onNote = { widget ->
                        feedback?.dockTap()
                        widgetNote = widget.id
                    },
                    onLaunch = launch,
                    onOpenFolder = { folder ->
                        feedback?.folderOpen()
                        openFolderId = folder.id
                    },
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onSeek = onSeek,
                    modifier = Modifier
                        .matchParentSize()
                        // The grid layer has a full-size right-click handler, so it takes touch
                        // events over the widgets. On the Cyber desktop the widget layer sits
                        // above the grid: long press, options and edit drags then work on touch.
                        .zIndex(if (widgetEdit) 2f else if (state.cyberGlass.desktopOn) 1.5f else 0f),
                )
            }
            DesktopGrid(
                items = liveItems,
                appByKey = appByKey,
                folderById = folderById,
                appsByPackage = appsByPackage,
                onOpenApp = launch,
                onOpenFolder = { folder ->
                    feedback?.folderOpen()
                    openFolderId = folder.id
                },
                onLongPress = { item ->
                    feedback?.dockTap()
                    itemOption = item
                },
                onGridBounds = { rect, wPx, hPx, cols, rows ->
                    dragSpace.gridRect = rect
                    dragSpace.cellW = wPx
                    dragSpace.cellH = hPx
                    dragSpace.cols = cols
                    dragSpace.rows = rows
                },
                dropTarget = finderDropCell,
                dockKeyAt = dockDropAnchorAt,
                dockTarget = dockDropTarget,
                onDockTarget = { key -> dockDropTarget = key },
                onDockDrop = { from, anchor ->
                    if (from.kind == DesktopSettings.KIND_APP && addToDockFolder(from.ref, anchor)) {
                        launcherViewModel.saveDesktopGrid(
                            liveItems.filterNot { it.kind == from.kind && it.ref == from.ref },
                        )
                    }
                },
                onGridMenu = { point ->
                    // A right-click over a widget that sits below the grid opens that widget.
                    val rect = dragSpace.gridRect
                    val widget = if (rect.width > 0f && rect.height > 0f) {
                        val fx = point.x / rect.width
                        val fy = point.y / rect.height
                        desktop.widgets.lastOrNull { w ->
                            fx >= w.x && fx <= w.x + w.w && fy >= w.y && fy <= w.y + w.h
                        }
                    } else {
                        null
                    }
                    if (widget != null) {
                        feedback?.dockTap()
                        widgetOptions = widget.id
                    } else {
                        gridMenuNote = null
                        gridMenuOpen = true
                    }
                },
                emptyHint = if (desktop.finder && liveItems.isEmpty()) {
                    "DESKTOP IS EMPTY. OPEN THE APP FINDER WITH $finderShortcut AND DRAG APPS OR FOLDERS HERE."
                } else {
                    null
                },
                onDrop = { from, targetCol, targetRow -> moveGridItem(from, targetCol, targetRow) },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f),
            )
            if (widgetEdit) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .zIndex(3f)
                        .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false)
                        .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "WIDGETS: DRAG TO MOVE · CORNER TO RESIZE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                    )
                    DesktopTextChip(
                        label = "DONE",
                        enabled = true,
                        onClick = {
                            widgetEdit = false
                            refocusDesktop()
                        },
                    )
                }
            }
            }
            Spacer(Modifier.height(8.dp))
            if (minimizedWindows.isNotEmpty()) {
                DesktopMinimizedTray(
                    windows = minimizedWindows,
                    onRestore = { panel ->
                        feedback?.dockTap()
                        restoreWindow(panel)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(6.dp))
            }
            DesktopDock(
                pinnedKeys = pinnedKeys,
                recentKeys = shownRecentKeys,
                pileKeys = pileRecentKeys,
                pileOpen = pileOpen,
                appByKey = appByKey,
                onLaunch = launch,
                onLongPress = { key, recent ->
                    feedback?.dockTap()
                    dockOption = DockOption(key, recent)
                },
                onReorderPinned = { next ->
                    launcherViewModel.saveDesktopDock(next)
                    feedback?.dockTap()
                },
                onReorderRecent = { next ->
                    launcherViewModel.saveDesktopRecents(next + recentKeys.filterNot { it in next })
                    feedback?.dockTap()
                },
                onEditDock = {
                    feedback?.dockTap()
                    dockPicker = DockPicker(null)
                },
                folders = dockFolderApps,
                dropTarget = dockDropTarget,
                onOpenFolder = { anchor ->
                    feedback?.folderOpen()
                    openDockFolder = anchor
                },
                onSlotBounds = { key, rect -> dragSpace.dockSlots[key] = rect },
                onSlotRemoved = { key -> dragSpace.dockSlots.remove(key) },
                onPileBounds = { rect -> pileBounds = rect },
                onPileClick = {
                    feedback?.dockTap()
                    if (pileOpen) {
                        closePile()
                    } else {
                        pileHoverArmed = false
                        pileOpen = true
                    }
                },
                onPileHover = { hovering -> pileHoverPile = hovering },
                panelOpen = menuOpen || quickOpen,
                onTogglePanel = {
                    feedback?.dockTap()
                    openDockFolder = null
                    finderOpen = false
                    windowOverviewOpen = false
                    if (menuOpen || quickOpen) {
                        menuOpen = false
                        quickOpen = false
                        refocusDesktop()
                    } else {
                        menuOpen = true
                        refocusDesktop()
                    }
                },
                panelFocus = firstFocusRequester,
                showNavButtons = desktop.navButtons,
                onHome = dexHome,
                onRecents = nativeRecents,
                dockBorderEnabled = desktop.dockBorderEnabled,
                dockBorderOpacity = desktop.dockBorderOpacity,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        // LYN's own panels float over the desktop grid and above the dock.
        DesktopWindowLayer(
            windows = openWindows,
            panelContent = panelContent,
            focusedPanel = focusedPanel,
            snapHint = snapHint,
            dragging = dragPanel != null,
            focusRequesters = windowFocusRequesters,
            onFocusWindow = { panel -> focusWindow(panel) },
            onWindowDragStart = { panel -> dragPanel = panel },
            onWindowDrag = { panel, dx, dy -> moveWindow(panel, dx, dy) },
            onWindowDragEnd = { panel -> finishMove(panel) },
            onWindowResize = { panel, dw, dh -> resizeWindow(panel, dw, dh) },
            onWindowResizeEnd = { finishResize() },
            onWindowMinimize = { panel -> minimizeWindow(panel) },
            onWindowMaximize = { panel -> toggleMaximize(panel) },
            onWindowClose = { panel -> closeWindow(panel) },
            modifier = Modifier
                .matchParentSize()
                .padding(top = 12.dp, bottom = 80.dp)
                .zIndex(1f),
        )

        if (menuOpen) {
            // Scrim: a tap anywhere outside the menu closes it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            menuOpen = false
                            refocusDesktop()
                        }
                    },
            )
            DesktopDockPanel(
                finder = desktop.finder,
                finderShortcut = finderShortcut,
                appsShortcut = appsShortcut,
                clearRecentsShortcut = clearRecentsShortcut,
                onOpenTab = onOpenTab,
                onOpenApps = {
                    menuOpen = false
                    finderOpen = false
                    windowOverviewOpen = false
                    appGridOpen = true
                },
                onOpenFinder = {
                    menuOpen = false
                    finderOpen = true
                },
                onOpenSearch = {
                    menuOpen = false
                    searchOpen = true
                },
                onOpenControls = {
                    menuOpen = false
                    quickOpen = true
                    refocusDesktop()
                },
                onOpenWindows = {
                    menuOpen = false
                    finderOpen = false
                    appGridOpen = false
                    searchOpen = false
                    openFolderId = null
                    openDockFolder = null
                    closePile()
                    windowOverviewOpen = true
                },
                onOpenAddWidget = {
                    menuOpen = false
                    widgetAddOpen = true
                },
                onOpenRadial = {
                    menuOpen = false
                    radialOpen = true
                },
                cyberDesktopOn = state.cyberGlass.desktopOn,
                radialShortcut = radialShortcut,
                onToggleWidgetEdit = {
                    menuOpen = false
                    widgetEdit = !widgetEdit
                    if (!widgetEdit) refocusDesktop()
                },
                widgetEdit = widgetEdit,
                hasWidgets = desktop.widgets.isNotEmpty(),
                hasRecents = recentKeys.isNotEmpty(),
                onClearRecents = {
                    clearRecents()
                    refocusDesktop()
                },
                onNativeHome = nativeHome,
                onOpenSettings = {
                    menuOpen = false
                    settingsOpen = true
                },
                onOpenPanel = { panel ->
                    menuOpen = false
                    openPanel(panel)
                },
                onDismiss = {
                    menuOpen = false
                    refocusDesktop()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 96.dp)
                    .zIndex(3f),
            )
        }

        if (quickOpen) {
            // Scrim: a tap anywhere outside the panel closes it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            quickOpen = false
                            refocusDesktop()
                        }
                    },
            )
            DesktopQuickControls(
                musicState = musicState,
                media = media,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onDismiss = {
                    quickOpen = false
                    refocusDesktop()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 96.dp)
                    .zIndex(3f),
            )
        }

        if (settingsOpen) {
            DesktopSettingsDialog(
                desktop = desktop,
                widgets = desktop.widgets,
                cyberDesktopOn = state.cyberGlass.desktopOn,
                cyberAddonOn = state.cyberGlass.desktopOn || state.cyberGlass.themeOn,
                radialControllerLabel = KeyNames.label(keyMappingsNow.keyFor(ControlActions.RADIAL)),
                viewModel = launcherViewModel,
                onOpenAllSettings = {
                    settingsOpen = false
                    openPanel(DesktopPanels.SETTINGS)
                },
                onAddWidget = {
                    settingsOpen = false
                    widgetAddOpen = true
                },
                onWidgetEdit = {
                    settingsOpen = false
                    widgetEdit = true
                    refocusDesktop()
                },
                onWidgetLook = { id ->
                    settingsOpen = false
                    widgetLook = id
                },
                onWidgetStyle = { id ->
                    settingsOpen = false
                    widgetStyle = id
                },
                onWidgetCyberStyle = { id ->
                    settingsOpen = false
                    widgetCyberStyle = id
                },
                onDismiss = {
                    settingsOpen = false
                    refocusDesktop()
                },
            )
        }

        if (appGridOpen) {
            DesktopAppGrid(
                apps = apps,
                onLaunch = { app ->
                    appGridOpen = false
                    launch(app)
                },
                onDismiss = {
                    appGridOpen = false
                    refocusDesktop()
                },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(6f),
            )
        }

        if (finderOpen && desktop.finder) {
            DesktopFinderCard(
                apps = apps,
                folders = folders,
                recentApps = remember(recentKeys, appByKey) {
                    recentKeys.mapNotNull { appByKey[it] }
                },
                shortcutLabel = finderShortcut,
                onLaunch = { app ->
                    finderOpen = false
                    launch(app)
                },
                onOpenFolder = { folder ->
                    finderOpen = false
                    openFolderId = folder.id
                },
                onDismiss = {
                    finderOpen = false
                    refocusDesktop()
                },
                onDragStart = { item, rootPoint ->
                    dragState.item = item
                    dragState.pos = rootPoint
                    val appDrag = item.kind == DesktopSettings.KIND_APP
                    finderDropCell = if (appDrag && dockFolderPopupAt(rootPoint) != null) null else dragSpace.cellAt(rootPoint)
                    dockDropTarget = if (appDrag) dockDropAnchorAt(rootPoint) else null
                },
                onDragMove = { rootPoint ->
                    dragState.pos = rootPoint
                    val appDrag = dragState.item?.kind == DesktopSettings.KIND_APP
                    // Over the open dock folder popup, no grid cell highlights.
                    val cell = if (appDrag && dockFolderPopupAt(rootPoint) != null) null else dragSpace.cellAt(rootPoint)
                    if (cell != finderDropCell) finderDropCell = cell
                    val dockKey = if (appDrag) dockDropAnchorAt(rootPoint) else null
                    if (dockKey != dockDropTarget) dockDropTarget = dockKey
                },
                onDragEnd = { rootPoint ->
                    val item = dragState.item
                    dragState.item = null
                    finderDropCell = null
                    dockDropTarget = null
                    val dockKey = if (item?.kind == DesktopSettings.KIND_APP) dockDropAnchorAt(rootPoint) else null
                    if (item != null && dockKey != null) {
                        addToDockFolder(item.ref, dockKey)
                    } else {
                        val cell = dragSpace.cellAt(rootPoint)
                        if (item != null && cell != null) placeFinderItem(item, cell.first, cell.second)
                    }
                },
                onDragCancel = {
                    dragState.item = null
                    finderDropCell = null
                    dockDropTarget = null
                },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(8f),
            )
        }

        // Dock folder popup: tap the anchor icon on the dock to see its apps and open one.
        // Right-click an app for OPEN or REMOVE FROM FOLDER.
        val folderAnchor = openDockFolder
        val folderExtraKeys = folderAnchor?.let { dockFolderApps[it] }
        if (folderAnchor != null && folderExtraKeys != null) {
            val anchorApp = appByKey[folderAnchor]
            if (anchorApp != null) {
                DesktopDockFolderCard(
                    title = anchorApp.label + " FOLDER",
                    apps = (listOf(folderAnchor) + folderExtraKeys).distinct().mapNotNull { appByKey[it] },
                    onLaunch = { app ->
                        openDockFolder = null
                        launch(app)
                    },
                    onLongPress = { app ->
                        feedback?.dockTap()
                        dockFolderOption = appKey(app)
                    },
                    onAdd = {
                        feedback?.dockTap()
                        folderAddAnchor = folderAnchor
                    },
                    onDismiss = {
                        openDockFolder = null
                        refocusDesktop()
                    },
                    dropHover = dragState.item?.kind == DesktopSettings.KIND_APP &&
                        dockFolderPopupAt(dragState.pos) != null,
                    onBounds = { rect -> dragSpace.dockFolderRect = rect },
                    onGridDragStart = gridDragStart,
                    onGridDragMove = gridDragMove,
                    onGridDragEnd = gridDragEnd,
                    onGridDragCancel = gridDragCancel,
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(7f),
                )
            }
        }

        // Recent-app pile: pops out above the dock when tapped or hovered.
        if (pileBounds.width > 0f && pileApps.isNotEmpty()) {
            DesktopRecentPileOverlay(
                open = pileOpen,
                apps = pileApps,
                anchor = Offset(
                    pileBounds.center.x - dragSpace.rootOrigin.x,
                    pileBounds.center.y - dragSpace.rootOrigin.y,
                ),
                style = RecentPileStyles.clean(desktop.pileStyle),
                animate = desktop.pileAnimation &&
                    !effects.reducedMotion &&
                    !effects.performance,
                onHover = { hovering -> pileHoverFan = hovering },
                onLaunch = { app ->
                    closePile()
                    launch(app)
                },
                onLongPress = { app ->
                    feedback?.dockTap()
                    dockOption = DockOption(appKey(app), true)
                },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(5f),
            )
        }

        // Drag ghost follows the pointer while an app or folder is dragged from the finder card.
        if (dragState.item != null) {
            DesktopFinderGhost(
                dragState = dragState,
                dragSpace = dragSpace,
                appByKey = appByKey,
                folderById = folderById,
                modifier = Modifier.zIndex(12f),
            )
        }

        // Window overview: all open and minimized desktop windows as cards.
        if (windowOverviewOpen) {
            DesktopWindowOverview(
                windows = localWindows.filter { it.open || it.minimized }.sortedByDescending { it.z },
                focusedPanel = focusedPanel,
                onOpen = { panel ->
                    windowOverviewOpen = false
                    feedback?.dockTap()
                    restoreWindow(panel)
                },
                onClose = { panel ->
                    feedback?.toggle()
                    closeWindow(panel)
                },
                onDismiss = {
                    windowOverviewOpen = false
                    refocusDesktop()
                },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(9f),
            )
        }

        if (searchOpen) {
            DesktopSearchOverlay(
                apps = apps,
                recentKeys = recentKeys,
                onLaunch = { app ->
                    searchOpen = false
                    launch(app)
                },
                onOpenSection = { id ->
                    searchOpen = false
                    onOpenConfigSection(id)
                },
                onDismiss = {
                    searchOpen = false
                    refocusDesktop()
                },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(10f),
            )
        }

        // Cyber Glass radial shortcut menu: pinned dock apps, recents and desktop actions.
        // Open it with Ctrl + the chosen radial key (default R), the mapped RADIAL key (default R3) or the dock panel row.
        // It closes at once if the desktop add-on is turned off.
        if (!state.cyberGlass.desktopOn) {
            LaunchedEffect(Unit) { radialOpen = false }
        }
        if (radialOpen && state.cyberGlass.desktopOn) {
            DesktopRadialOverlay(
                cyber = state.cyberGlass,
                pinnedKeys = pinnedKeys,
                recentKeys = shownRecentKeys,
                appByKey = appByKey,
                onLaunch = launch,
                onOpenApps = {
                    radialOpen = false
                    menuOpen = false
                    quickOpen = false
                    finderOpen = false
                    widgetAddOpen = false
                    windowOverviewOpen = false
                    openFolderId = null
                    openDockFolder = null
                    closePile()
                    appGridOpen = true
                },
                onOpenSearch = {
                    radialOpen = false
                    menuOpen = false
                    finderOpen = false
                    appGridOpen = false
                    windowOverviewOpen = false
                    widgetAddOpen = false
                    searchOpen = true
                },
                onOpenWindows = {
                    radialOpen = false
                    menuOpen = false
                    finderOpen = false
                    appGridOpen = false
                    searchOpen = false
                    openFolderId = null
                    openDockFolder = null
                    closePile()
                    windowOverviewOpen = true
                },
                onAddWidget = {
                    radialOpen = false
                    menuOpen = false
                    finderOpen = false
                    searchOpen = false
                    appGridOpen = false
                    windowOverviewOpen = false
                    widgetAddOpen = true
                },
                onOpenControls = {
                    radialOpen = false
                    menuOpen = false
                    quickOpen = true
                    refocusDesktop()
                },
                onClose = { radialOpen = false },
                onDismiss = {
                    radialOpen = false
                    refocusDesktop()
                },
            )
        }
    }

    openFolder?.let { folder ->
        FolderAppsDialog(
            folder = folder,
            apps = apps,
            onDismiss = { openFolderId = null },
            onLaunch = { app ->
                openFolderId = null
                launch(app)
            },
            onLongPress = { app ->
                openFolderId = null
                onAppLongPress(app)
            },
            onSaveApps = { packages ->
                launcherViewModel.saveFolders(
                    state.folders.map { if (it.id == folder.id) it.copy(packages = packages) else it },
                )
            },
        )
    }

    DesktopDockDialogs(
        launcherViewModel = launcherViewModel,
        apps = apps,
        appByKey = appByKey,
        pinnedKeys = pinnedKeys,
        desktop = desktop,
        launch = launch,
        toggleDockApp = toggleDockApp,
        removeRecent = removeRecent,
        addToDockFolder = addToDockFolder,
        openDockFolder = openDockFolder,
        onOpenDockFolder = { openDockFolder = it },
        dockOption = dockOption,
        onDockOption = { dockOption = it },
        dockFolderOption = dockFolderOption,
        onDockFolderOption = { dockFolderOption = it },
        folderAddAnchor = folderAddAnchor,
        onFolderAddAnchor = { folderAddAnchor = it },
        onDockPicker = { dockPicker = it },
    )

    // Right-click menu on the empty desktop grid: arrange icons or close gaps.
    if (gridMenuOpen) {
        DesktopActionDialog(
            title = "DESKTOP GRID",
            subtitle = gridMenuNote
                ?: "AUTO ARRANGE SORTS FOLDERS THEN APPS. CLEAR EMPTY CELLS KEEPS THE ORDER.",
            actions = buildList {
                add("AUTO ARRANGE" to { arrangeGrid(true) })
                add("CLEAR EMPTY CELLS" to { arrangeGrid(false) })
                add(
                    "ADD WIDGET" to {
                        gridMenuOpen = false
                        gridMenuNote = null
                        widgetAddOpen = true
                    },
                )
                if (desktop.widgets.isNotEmpty()) {
                    add(
                        (if (widgetEdit) "DONE WIDGET EDIT" else "MOVE & RESIZE WIDGETS") to {
                            gridMenuOpen = false
                            gridMenuNote = null
                            widgetEdit = !widgetEdit
                        },
                    )
                }
            },
            onDismiss = {
                gridMenuOpen = false
                gridMenuNote = null
            },
        )
    }

    if (navPrompt) {
        DesktopActionDialog(
            title = "NATIVE RECENT APPS",
            subtitle = "NATIVE RECENTS NEEDS THE LYN DESKTOP NAVIGATION ACCESSIBILITY SERVICE. TURN IT ON IN ANDROID ACCESSIBILITY SETTINGS. LYN DOES NOT READ SCREEN CONTENT. THE HOME BUTTON WORKS WITHOUT IT.",
            actions = listOf(
                "OPEN ACCESSIBILITY SETTINGS" to {
                    navPrompt = false
                    DesktopExtras.openNavSettings(context)
                },
                "CANCEL" to { navPrompt = false },
            ),
            onDismiss = { navPrompt = false },
        )
    }

    DesktopWidgetDialogs(
        launcherViewModel = launcherViewModel,
        apps = apps,
        folders = folders,
        desktop = desktop,
        cyberGlass = state.cyberGlass,
        addWidget = addWidget,
        addAppWidget = addAppWidget,
        addFolderWidget = addFolderWidget,
        changeWidget = changeWidget,
        refocusDesktop = refocusDesktop,
        widgetAddOpen = widgetAddOpen,
        onWidgetAddOpen = { widgetAddOpen = it },
        widgetEdit = widgetEdit,
        onWidgetEdit = { widgetEdit = it },
        widgetOptions = widgetOptions,
        onWidgetOptions = { widgetOptions = it },
        widgetPick = widgetPick,
        onWidgetPick = { widgetPick = it },
        widgetLook = widgetLook,
        onWidgetLook = { widgetLook = it },
        widgetStyle = widgetStyle,
        onWidgetStyle = { widgetStyle = it },
        widgetCyberStyle = widgetCyberStyle,
        onWidgetCyberStyle = { widgetCyberStyle = it },
        widgetNote = widgetNote,
        onWidgetNote = { widgetNote = it },
        widgetControls = widgetControls,
        onWidgetControls = { widgetControls = it },
    )

    dockPicker?.let { picker ->
        val replaceKey = picker.replaceKey
        val replacing = replaceKey?.let { appByKey[it] }
        if (replaceKey != null && replacing == null) {
            LaunchedEffect(replaceKey) { dockPicker = null }
        } else {
            DesktopDockPickerDialog(
                title = if (replacing != null) "REPLACE ${replacing.label}" else "EDIT DOCK",
                subtitle = if (replacing != null) {
                    "PICK AN APP FOR THIS DOCK SLOT"
                } else {
                    "TAP AN APP TO ADD OR REMOVE IT. ${pinnedKeys.size} OF ${DesktopSettings.MAX_DOCK} PINNED."
                },
                apps = apps,
                pinnedKeys = pinnedKeys,
                replaceKey = replaceKey,
                onPick = { app ->
                    val key = appKey(app)
                    if (replaceKey == null) {
                        val next = when {
                            key in pinnedKeys -> pinnedKeys.filterNot { it == key }
                            pinnedKeys.size < DesktopSettings.MAX_DOCK -> pinnedKeys + key
                            else -> pinnedKeys
                        }
                        if (next != pinnedKeys) {
                            launcherViewModel.saveDesktopDock(next)
                            feedback?.toggle()
                        }
                    } else {
                        val next = if (key in pinnedKeys && key != replaceKey) {
                            pinnedKeys.filterNot { it == replaceKey }
                        } else {
                            pinnedKeys.map { if (it == replaceKey) key else it }
                        }
                        launcherViewModel.saveDesktopDock(next)
                        // A folder on the replaced slot moves to the new anchor app.
                        if (desktop.dockFolders.any { it.anchor == replaceKey || key in it.apps }) {
                            val nextFolders = desktop.dockFolders.mapNotNull { folder ->
                                when {
                                    folder.anchor == replaceKey -> {
                                        val rest = folder.apps.filterNot { it == key }
                                        if (rest.isEmpty()) null else folder.copy(anchor = key, apps = rest)
                                    }
                                    key in folder.apps -> {
                                        val rest = folder.apps.filterNot { it == key }
                                        if (rest.isEmpty()) null else folder.copy(apps = rest)
                                    }
                                    else -> folder
                                }
                            }
                            launcherViewModel.saveDesktopDockFolders(nextFolders)
                        }
                        feedback?.dockTap()
                        dockPicker = null
                    }
                },
                onDismiss = { dockPicker = null },
            )
        }
    }

    itemOption?.let { item ->
        val app = if (item.kind == DesktopSettings.KIND_APP) appByKey[item.ref] else null
        val folder = if (item.kind == DesktopSettings.KIND_FOLDER) folderById[item.ref] else null
        if (app == null && folder == null) {
            LaunchedEffect(item) { itemOption = null }
        } else {
            val title = app?.label ?: folder?.title ?: ""
            val actions = ArrayList<Pair<String, () -> Unit>>()
            actions.add("OPEN" to {
                itemOption = null
                if (app != null) launch(app) else if (folder != null) openFolderId = folder.id
            })
            if (app != null) {
                val key = appKey(app)
                val pinned = key in pinnedKeys
                actions.add((if (pinned) "REMOVE FROM DOCK" else "ADD TO DOCK") to {
                    itemOption = null
                    toggleDockApp(app)
                })
            }
            actions.add("REMOVE FROM DESKTOP" to {
                itemOption = null
                launcherViewModel.saveDesktopGrid(
                    liveItems.filterNot { it.kind == item.kind && it.ref == item.ref },
                )
            })
            actions.add("AUTO ARRANGE DESKTOP" to {
                itemOption = null
                arrangeGrid(true)
            })
            actions.add("CLEAR EMPTY CELLS" to {
                itemOption = null
                arrangeGrid(false)
            })
            DesktopActionDialog(
                title = title,
                subtitle = if (app != null) "DESKTOP APP" else "DESKTOP FOLDER",
                actions = actions,
                onDismiss = { itemOption = null },
            )
        }
    }
}

/**
 * Cyber Glass radial shortcut ring. Reads the live quick-control state while it is open and
 * closes itself through the callbacks before it opens another desktop overlay.
 */
@Composable
private fun BoxScope.DesktopRadialOverlay(
    cyber: CyberGlassSettings,
    pinnedKeys: List<String>,
    recentKeys: List<String>,
    appByKey: Map<String, AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onOpenApps: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWindows: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenControls: () -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val radialItem: (String, String, () -> Unit) -> CyberRadialItem = { code, label, select ->
        CyberRadialItem(code = code, label = label, onSelect = select)
    }
    // Live state and direct actions for the quick-control slots while the ring is open.
    var radialPanel by remember { mutableStateOf(readPanelState(context)) }
    var radialBluetooth by remember { mutableStateOf(readBluetoothEnabled()) }
    var radialTorchOn by remember { mutableStateOf(false) }
    var radialTorchId by remember { mutableStateOf<String?>(null) }
    val radialAudio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val radialCamera = remember(context) { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    LaunchedEffect(Unit) {
        while (isActive) {
            radialPanel = readPanelState(context)
            radialBluetooth = readBluetoothEnabled()
            delay(1_500L)
        }
    }
    DisposableEffect(Unit) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == radialTorchId) radialTorchOn = enabled
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == radialTorchId) radialTorchOn = false
            }
        }
        var registered = false
        if (radialCamera != null) {
            runCatching {
                var found: String? = null
                radialCamera.cameraIdList.forEach { id ->
                    val chars = runCatching { radialCamera.getCameraCharacteristics(id) }.getOrNull()
                    if (chars != null && chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true && found == null) {
                        found = id
                    }
                }
                radialTorchId = found
                radialCamera.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
                registered = true
            }
        }
        onDispose {
            if (registered && radialCamera != null) runCatching { radialCamera.unregisterTorchCallback(callback) }
        }
    }
    val openWifi: () -> Unit = {
        onClose()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSystemScreen(context, Settings.Panel.ACTION_WIFI)
        } else {
            openSystemScreen(context, Settings.ACTION_WIFI_SETTINGS)
        }
    }
    val openBluetooth: () -> Unit = {
        onClose()
        openSystemScreen(context, Settings.ACTION_BLUETOOTH_SETTINGS)
    }
    val toggleTorch: () -> Unit = {
        val manager = radialCamera
        val cameraId = radialTorchId
        if (manager != null && cameraId != null) {
            val next = !radialTorchOn
            runCatching { manager.setTorchMode(cameraId, next) }
                .onSuccess { radialTorchOn = next }
        }
    }
    val stepVolume: () -> Unit = {
        val manager = radialAudio
        if (manager != null) {
            val max = runCatching { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            if (max > 0) {
                val now = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
                val next = if (now >= max) 0 else now + 1
                runCatching { manager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                radialPanel = readPanelState(context)
            }
        }
    }
    val stepBrightness: () -> Unit = {
        if (runCatching { Settings.System.canWrite(context) }.getOrDefault(false)) {
            val now = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            }.getOrDefault(128)
            val next = if (now + RADIAL_BRIGHTNESS_STEP > 255) {
                RADIAL_BRIGHTNESS_LOW
            } else {
                now + RADIAL_BRIGHTNESS_STEP
            }
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    next.coerceIn(0, 255),
                )
            }
            radialPanel = readPanelState(context)
        } else {
            onClose()
            openSystemScreen(context, Settings.ACTION_DISPLAY_SETTINGS)
        }
    }
    val wifiLabel = when (radialPanel.wifi) {
        true -> "WI-FI · ON"
        false -> "WI-FI · OFF"
        else -> "WI-FI"
    }
    val bluetoothLabel = when (radialBluetooth) {
        true -> "BLUETOOTH · ON"
        false -> "BLUETOOTH · OFF"
        else -> "BLUETOOTH"
    }
    val torchLabel = when {
        radialTorchId == null -> "TORCH · N/A"
        radialTorchOn -> "TORCH · ON"
        else -> "TORCH · OFF"
    }
    val volumeLabel = radialPanel.volumePercent?.let { "VOLUME · $it%" } ?: "VOLUME"
    val brightnessLabel = radialPanel.brightnessPercent?.let { "BRIGHTNESS · $it%" } ?: "BRIGHTNESS"
    val shortcutItems = ArrayList<CyberRadialItem>()
    pinnedKeys.take(DesktopSettings.MAX_DOCK).forEach { key ->
        val app = appByKey[key] ?: return@forEach
        shortcutItems.add(
            radialItem(app.label.take(2).uppercase(), app.label.uppercase()) {
                onClose()
                onLaunch(app)
            },
        )
    }
    val configuredSlots = cyber.radialSlots
    val slots = if (configuredSlots.isEmpty() && pinnedKeys.isEmpty()) {
        CyberRadialSlots.DEFAULT
    } else {
        configuredSlots
    }
    slots.forEach { slot ->
        when (slot) {
            CyberRadialSlots.APPS -> shortcutItems.add(radialItem("AP", "APPS", onOpenApps))
            CyberRadialSlots.SEARCH -> shortcutItems.add(radialItem("SE", "SEARCH", onOpenSearch))
            CyberRadialSlots.WINDOWS -> shortcutItems.add(radialItem("WN", "WINDOWS", onOpenWindows))
            CyberRadialSlots.ADD_WIDGET -> shortcutItems.add(radialItem("WG", "ADD WIDGET", onAddWidget))
            CyberRadialSlots.CONTROLS -> shortcutItems.add(radialItem("CT", "CONTROLS", onOpenControls))
            CyberRadialSlots.WIFI -> shortcutItems.add(
                CyberRadialItem("WF", wifiLabel, openWifi, active = radialPanel.wifi == true),
            )
            CyberRadialSlots.BLUETOOTH -> shortcutItems.add(
                CyberRadialItem("BT", bluetoothLabel, openBluetooth, active = radialBluetooth == true),
            )
            CyberRadialSlots.TORCH -> shortcutItems.add(
                CyberRadialItem("TL", torchLabel, { toggleTorch() }, active = radialTorchOn),
            )
            CyberRadialSlots.VOLUME -> shortcutItems.add(radialItem("VL", volumeLabel, stepVolume))
            CyberRadialSlots.BRIGHTNESS -> shortcutItems.add(radialItem("BR", brightnessLabel, stepBrightness))
        }
    }
    val recentItems = ArrayList<CyberRadialItem>()
    recentKeys.take(DesktopSettings.MAX_DOCK).forEach { key ->
        val app = appByKey[key] ?: return@forEach
        recentItems.add(
            radialItem(app.label.take(2).uppercase(), app.label.uppercase()) {
                onClose()
                onLaunch(app)
            },
        )
    }
    recentItems.add(radialItem("AP", "APPS", onOpenApps))
    recentItems.add(radialItem("CT", "CONTROLS", onOpenControls))
    recentItems.add(radialItem("WN", "WINDOWS", onOpenWindows))
    recentItems.add(radialItem("WG", "ADD WIDGET", onAddWidget))
    CyberRadialMenu(
        pages = listOf(
            CyberRadialPage(name = "SHORTCUTS", items = shortcutItems),
            CyberRadialPage(name = "RECENTS", items = recentItems),
        ),
        onDismiss = onDismiss,
        shape = cyber.radialShape,
        opacity = cyber.radialOpacity,
        menuSize = cyber.radialSize,
        modifier = Modifier
            .matchParentSize()
            .zIndex(12f),
    )
}

/**
 * Dock popups: one dock app actions, one app inside an open dock folder, and the picker that
 * adds an app to that folder without dragging. The picker and the popups share the desktop
 * dock folders and open state, so they live together outside the main desktop composable.
 */
@Composable
private fun DesktopDockDialogs(
    launcherViewModel: LauncherViewModel,
    apps: List<AppEntry>,
    appByKey: Map<String, AppEntry>,
    pinnedKeys: List<String>,
    desktop: DesktopUiState,
    launch: (AppEntry) -> Unit,
    toggleDockApp: (AppEntry) -> Unit,
    removeRecent: (String) -> Unit,
    addToDockFolder: (String, String) -> Boolean,
    openDockFolder: String?,
    onOpenDockFolder: (String?) -> Unit,
    dockOption: DockOption?,
    onDockOption: (DockOption?) -> Unit,
    dockFolderOption: String?,
    onDockFolderOption: (String?) -> Unit,
    folderAddAnchor: String?,
    onFolderAddAnchor: (String?) -> Unit,
    onDockPicker: (DockPicker?) -> Unit,
) {
    val feedback = LocalLynFeedback.current
    dockOption?.let { option ->
        val app = appByKey[option.key]
        if (app == null) {
            LaunchedEffect(option) { onDockOption(null) }
        } else {
            val folder = if (option.recent) {
                null
            } else {
                desktop.dockFolders.firstOrNull { it.anchor == option.key && it.apps.isNotEmpty() }
            }
            val actions = ArrayList<Pair<String, () -> Unit>>()
            if (folder != null) {
                actions.add("OPEN FOLDER" to {
                    onDockOption(null)
                    onOpenDockFolder(option.key)
                })
            } else {
                actions.add("OPEN" to {
                    onDockOption(null)
                    launch(app)
                })
            }
            if (option.recent) {
                if (option.key !in pinnedKeys) {
                    actions.add("PIN TO DOCK" to {
                        onDockOption(null)
                        toggleDockApp(app)
                    })
                }
                actions.add("REMOVE FROM RECENTS" to {
                    onDockOption(null)
                    removeRecent(option.key)
                })
            } else {
                val pinIndex = pinnedKeys.indexOf(option.key)
                val movePin: (Int) -> Unit = { step ->
                    val idx = pinnedKeys.indexOf(option.key)
                    val target = idx + step
                    if (idx >= 0 && target in pinnedKeys.indices) {
                        val next = pinnedKeys.toMutableList()
                        val moved = next.removeAt(idx)
                        next.add(target, moved)
                        launcherViewModel.saveDesktopDock(next)
                        feedback?.dockTap()
                    }
                    onDockOption(null)
                }
                if (pinIndex > 0) actions.add("MOVE LEFT" to { movePin(-1) })
                if (pinIndex >= 0 && pinIndex < pinnedKeys.lastIndex) {
                    actions.add("MOVE RIGHT" to { movePin(1) })
                }
                if (folder != null) {
                    actions.add("REMOVE FOLDER" to {
                        onDockOption(null)
                        launcherViewModel.saveDesktopDockFolders(
                            desktop.dockFolders.filterNot { it.anchor == option.key },
                        )
                        feedback?.toggle()
                    })
                } else {
                    actions.add("REPLACE APP" to {
                        onDockOption(null)
                        onDockPicker(DockPicker(option.key))
                    })
                }
                actions.add("REMOVE FROM DOCK" to {
                    onDockOption(null)
                    toggleDockApp(app)
                })
            }
            DesktopActionDialog(
                title = app.label,
                subtitle = when {
                    option.recent -> "RECENT APP"
                    folder != null -> "DOCK FOLDER (${folder.apps.size + 1} APPS)"
                    else -> "PINNED APP"
                },
                actions = actions,
                onDismiss = { onDockOption(null) },
            )
        }
    }

    // Right-click menu for one app inside an open dock folder popup.
    dockFolderOption?.let { key ->
        val app = appByKey[key]
        val folder = openDockFolder?.let { anchor ->
            desktop.dockFolders.firstOrNull { it.anchor == anchor }
        }
        val inFolder = folder != null && (key == folder.anchor || key in folder.apps)
        if (app == null || folder == null || !inFolder) {
            LaunchedEffect(key, folder) { onDockFolderOption(null) }
        } else {
            val actions = ArrayList<Pair<String, () -> Unit>>()
            actions.add("OPEN" to {
                onDockFolderOption(null)
                onOpenDockFolder(null)
                launch(app)
            })
            if (key != folder.anchor) {
                val index = folder.apps.indexOf(key)
                val moveInFolder: (Int) -> Unit = { step ->
                    val idx = folder.apps.indexOf(key)
                    val target = idx + step
                    if (idx >= 0 && target in folder.apps.indices) {
                        val next = folder.apps.toMutableList()
                        val moved = next.removeAt(idx)
                        next.add(target, moved)
                        launcherViewModel.saveDesktopDockFolders(
                            desktop.dockFolders.map { item ->
                                if (item.anchor == folder.anchor) item.copy(apps = next) else item
                            },
                        )
                        feedback?.dockTap()
                    }
                    onDockFolderOption(null)
                }
                if (index > 0) actions.add("MOVE LEFT" to { moveInFolder(-1) })
                if (index >= 0 && index < folder.apps.lastIndex) actions.add("MOVE RIGHT" to { moveInFolder(1) })
                actions.add("REMOVE FROM FOLDER" to {
                    onDockFolderOption(null)
                    val rest = folder.apps.filterNot { it == key }
                    val nextFolders = desktop.dockFolders.mapNotNull { item ->
                        if (item.anchor != folder.anchor) {
                            item
                        } else if (rest.isEmpty()) {
                            null
                        } else {
                            item.copy(apps = rest)
                        }
                    }
                    launcherViewModel.saveDesktopDockFolders(nextFolders)
                    feedback?.toggle()
                })
            }
            DesktopActionDialog(
                title = app.label,
                subtitle = if (key == folder.anchor) "DOCK FOLDER" else "IN DOCK FOLDER",
                actions = actions,
                onDismiss = { onDockFolderOption(null) },
            )
        }
    }

    // Picker for adding an app to the open dock folder without dragging.
    folderAddAnchor?.let { anchor ->
        val folder = desktop.dockFolders.firstOrNull { it.anchor == anchor }
        if (folder == null) {
            LaunchedEffect(anchor) { onFolderAddAnchor(null) }
        } else {
            val taken = (listOf(anchor) + folder.apps).toSet()
            val otherAnchors = desktop.dockFolders.filter { it.anchor != anchor }.map { it.anchor }.toSet()
            val candidates = apps.filter { app ->
                val key = appKey(app)
                key !in taken && key !in otherAnchors
            }
            DesktopFolderAddDialog(
                title = (appByKey[anchor]?.label ?: "FOLDER") + " FOLDER",
                subtitle = "PICK AN APP TO ADD. ${folder.apps.size} OF ${DesktopSettings.MAX_DOCK_FOLDER_APPS} EXTRA APPS.",
                apps = candidates,
                onPick = { app ->
                    val key = appKey(app)
                    if (addToDockFolder(key, anchor)) {
                        feedback?.dockTap()
                        onFolderAddAnchor(null)
                    }
                },
                onDismiss = { onFolderAddAnchor(null) },
            )
        }
    }
}

/**
 * Desktop widget dialogs: add, options, change app/folder, look, style, Cyber style, note and
 * control tiles. Each opens from the desktop widget layer or the DOCK & WIDGETS settings page.
 */
@Composable
private fun DesktopWidgetDialogs(
    launcherViewModel: LauncherViewModel,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    desktop: DesktopUiState,
    cyberGlass: CyberGlassSettings,
    addWidget: (String) -> Boolean,
    addAppWidget: (AppEntry) -> Boolean,
    addFolderWidget: (FolderSpec) -> Boolean,
    changeWidget: (String, (DesktopWidget) -> DesktopWidget) -> Unit,
    refocusDesktop: () -> Unit,
    widgetAddOpen: Boolean,
    onWidgetAddOpen: (Boolean) -> Unit,
    widgetEdit: Boolean,
    onWidgetEdit: (Boolean) -> Unit,
    widgetOptions: String?,
    onWidgetOptions: (String?) -> Unit,
    widgetPick: String?,
    onWidgetPick: (String?) -> Unit,
    widgetLook: String?,
    onWidgetLook: (String?) -> Unit,
    widgetStyle: String?,
    onWidgetStyle: (String?) -> Unit,
    widgetCyberStyle: String?,
    onWidgetCyberStyle: (String?) -> Unit,
    widgetNote: String?,
    onWidgetNote: (String?) -> Unit,
    widgetControls: String?,
    onWidgetControls: (String?) -> Unit,
) {
    val feedback = LocalLynFeedback.current
    if (widgetAddOpen) {
        DesktopWidgetAddDialog(
            apps = apps,
            folders = folders,
            onAdd = addWidget,
            onAddApp = addAppWidget,
            onAddFolder = addFolderWidget,
            onDismiss = { onWidgetAddOpen(false) },
        )
    }

    widgetOptions?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget == null) {
            LaunchedEffect(id) { onWidgetOptions(null) }
        } else {
            DesktopWidgetOptionsDialog(
                widget = widget,
                onDismiss = { onWidgetOptions(null) },
                onLook = { onWidgetLook(id) },
                onStyle = if (BentoCardTypes.hasVariants(widget.type) || CyberWidgets.isType(widget.type)) {
                    { onWidgetStyle(id) }
                } else {
                    null
                },
                onNote = if (widget.type == BentoCardTypes.NOTES || widget.type == CyberWidgets.CG_NOTES) {
                    { onWidgetNote(id) }
                } else {
                    null
                },
                onControls = if (widget.type == BentoCardTypes.CONTROL_PANEL) {
                    { onWidgetControls(id) }
                } else {
                    null
                },
                onPick = if (widget.type == BentoCardTypes.APP || widget.type == BentoCardTypes.FOLDER) {
                    { onWidgetPick(id) }
                } else {
                    null
                },
                onCyberStyle = if (cyberGlass.desktopOn || cyberGlass.themeOn) {
                    { onWidgetCyberStyle(id) }
                } else {
                    null
                },
                locked = widget.locked,
                onLock = {
                    changeWidget(id) { it.copy(locked = !it.locked) }
                },
                onDuplicate = {
                    val next = DesktopWidgets.duplicate(desktop.widgets, id)
                    if (next != null) {
                        launcherViewModel.saveDesktopWidgets(next)
                        feedback?.dockTap()
                    }
                },
                onMoveResize = {
                    onWidgetEdit(true)
                    refocusDesktop()
                },
                onRemove = {
                    launcherViewModel.saveDesktopWidgets(desktop.widgets.filterNot { it.id == id })
                    feedback?.toggle()
                },
            )
        }
    }

    // CHANGE APP or CHANGE FOLDER: point an existing APP SHORTCUT or FOLDER widget at a new
    // app or HOME folder. Place, size, look and id stay the same.
    widgetPick?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget == null) {
            LaunchedEffect(id) { onWidgetPick(null) }
        } else {
            DesktopWidgetPickDialog(
                widget = widget,
                apps = apps,
                folders = folders,
                onPickApp = { app ->
                    changeWidget(id) {
                        it.copy(packageName = app.packageName, activityName = app.activityName)
                    }
                    onWidgetPick(null)
                },
                onPickFolder = { folder ->
                    changeWidget(id) { it.copy(folderId = folder.id) }
                    onWidgetPick(null)
                },
                onDismiss = { onWidgetPick(null) },
            )
        }
    }

    widgetLook?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget != null) {
            WidgetLookDialog(
                card = DesktopWidgets.toCard(widget),
                onDismiss = { onWidgetLook(null) },
                onSave = { borderOn, opacity, radius ->
                    changeWidget(id) {
                        it.copy(borderEnabled = borderOn, borderOpacity = opacity, cornerRadiusDp = radius)
                    }
                    onWidgetLook(null)
                },
            )
        }
    }

    widgetStyle?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget != null) {
            if (CyberWidgets.isType(widget.type)) {
                CyberWidgetVariantDialog(
                    widgetType = widget.type,
                    variant = widget.variant,
                    onDismiss = { onWidgetStyle(null) },
                    onPick = { chosen ->
                        changeWidget(id) { it.copy(variant = chosen) }
                        onWidgetStyle(null)
                    },
                )
            } else {
                StyleDialog(
                    card = DesktopWidgets.toCard(widget),
                    onDismiss = { onWidgetStyle(null) },
                    onPick = { chosen ->
                        changeWidget(id) { it.copy(variant = chosen) }
                        onWidgetStyle(null)
                    },
                )
            }
        }
    }

    // Per-widget Cyber Glass style: accent, corner, border, blur and opacity for one widget.
    widgetCyberStyle?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget == null) {
            LaunchedEffect(id) { onWidgetCyberStyle(null) }
        } else {
            val cyber = cyberGlass
            CyberWidgetStyleDialog(
                widgetType = widget.type,
                style = cyber.widgetStyles[id] ?: CyberWidgetStyle.NONE,
                global = cyber,
                onSave = { style ->
                    val next = cyber.widgetStyles.toMutableMap()
                    if (style.isEmpty) next.remove(id) else next[id] = style
                    launcherViewModel.setCyberGlass(cyber.copy(widgetStyles = next))
                    onWidgetCyberStyle(null)
                },
                onDismiss = { onWidgetCyberStyle(null) },
            )
        }
    }

    widgetNote?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget != null) {
            NoteEditorDialog(
                card = DesktopWidgets.toCard(widget),
                onDismiss = { onWidgetNote(null) },
                onSave = { doc ->
                    changeWidget(id) { widgetWithNote(it, doc) }
                    onWidgetNote(null)
                },
            )
        }
    }

    widgetControls?.let { id ->
        val widget = desktop.widgets.firstOrNull { it.id == id }
        if (widget != null) {
            ControlTilesDialog(
                card = DesktopWidgets.toCard(widget),
                onDismiss = { onWidgetControls(null) },
                onSave = { tiles ->
                    changeWidget(id) { widgetWithControls(it, tiles) }
                    onWidgetControls(null)
                },
            )
        }
    }
}

private data class DockOption(val key: String, val recent: Boolean)

private data class DockPicker(val replaceKey: String?)

private data class FinderDragItem(val kind: String, val ref: String)

/** Position and item of an app or folder dragged out of the finder card. */
private class FinderDragState {
    var item by mutableStateOf<FinderDragItem?>(null)
    var pos by mutableStateOf(Offset.Zero)
}

/** Measured desktop root, grid and dock slots, so a drag can find its target cell or dock icon. */
private class DesktopDragSpace {
    var rootOrigin: Offset = Offset.Zero
    var gridRect: Rect = Rect.Zero
    var cellW: Float = 1f
    var cellH: Float = 1f
    var cols: Int = 4
    var rows: Int = 1
    /** Pinned dock slots in root coordinates, keyed by app key. */
    val dockSlots: LinkedHashMap<String, Rect> = LinkedHashMap()
    /** Glass card of the open dock folder popup in root coordinates, or Rect.Zero when closed. */
    var dockFolderRect: Rect = Rect.Zero

    fun dockKeyAt(rootPoint: Offset): String? =
        dockSlots.entries.firstOrNull { it.value.contains(rootPoint) }?.key

    fun cellAt(rootPoint: Offset): Pair<Int, Int>? {
        if (gridRect.width <= 0f || gridRect.height <= 0f) return null
        if (rootPoint.x < gridRect.left || rootPoint.x >= gridRect.right) return null
        if (rootPoint.y < gridRect.top || rootPoint.y >= gridRect.bottom) return null
        val col = ((rootPoint.x - gridRect.left) / cellW).toInt().coerceIn(0, cols - 1)
        val row = ((rootPoint.y - gridRect.top) / cellH).toInt().coerceIn(0, rows - 1)
        return col to row
    }
}

/** Nearest free cell to (col, row), or null when the grid is full. */
private fun nearestFreeCell(
    items: List<DesktopItem>,
    col: Int,
    row: Int,
    cols: Int,
    rows: Int,
): Pair<Int, Int>? {
    val used = items.map { it.row * DesktopSettings.MAX_COLS + it.col }.toHashSet()
    var best: Pair<Int, Int>? = null
    var bestDist = Int.MAX_VALUE
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (r * DesktopSettings.MAX_COLS + c in used) continue
            val dist = (c - col) * (c - col) + (r - row) * (r - row)
            if (dist < bestDist) {
                bestDist = dist
                best = c to r
            }
        }
    }
    return best
}

/** Default dock: favorite apps first, then the first apps. */
private fun defaultDockPins(apps: List<AppEntry>): List<String> {
    val out = ArrayList<String>()
    apps.filter { it.favorite }.forEach { app ->
        if (out.size < DesktopSettings.MAX_DOCK) out.add(appKey(app))
    }
    if (out.size < 5) {
        apps.forEach { app ->
            val key = appKey(app)
            if (out.size < 5 && key !in out) out.add(key)
        }
    }
    return out
}

/** Default grid: folders first, then apps, in order over the widest grid. */
private fun defaultDesktopGrid(apps: List<AppEntry>, folders: List<FolderSpec>): List<DesktopItem> {
    val out = ArrayList<DesktopItem>()
    val cols = DesktopSettings.MAX_COLS
    var index = 0
    fun add(kind: String, ref: String) {
        if (out.size >= DesktopSettings.MAX_GRID_ITEMS) return
        out.add(DesktopItem(kind, ref, index % cols, index / cols))
        index++
    }
    folders.forEach { folder -> add(DesktopSettings.KIND_FOLDER, folder.id) }
    apps.forEach { app -> add(DesktopSettings.KIND_APP, appKey(app)) }
    return out
}

private fun readWifiEnabled(context: Context): Boolean? = runCatching {
    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    wifi?.isWifiEnabled
}.getOrNull()

private fun readBluetoothEnabled(): Boolean? = runCatching {
    @Suppress("DEPRECATION")
    BluetoothAdapter.getDefaultAdapter()?.isEnabled
}.getOrNull()

// ---- dock panel: launcher menu, quick controls, status readouts and clock ----

/**
 * Panel that pops out above the dock from the LYN dock button. It holds the launcher menu,
 * the quick-controls entry and the real Wi-Fi, Bluetooth, battery and clock readouts.
 * Wi-Fi and Bluetooth items open the Android panels, because a normal app cannot toggle them.
 */
@Composable
private fun DesktopDockPanel(
    finder: Boolean,
    finderShortcut: String,
    appsShortcut: String,
    clearRecentsShortcut: String,
    widgetEdit: Boolean,
    hasWidgets: Boolean,
    hasRecents: Boolean,
    onOpenTab: (LynTab?) -> Unit,
    onOpenApps: () -> Unit,
    onOpenFinder: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenWindows: () -> Unit,
    onOpenAddWidget: () -> Unit,
    onOpenRadial: () -> Unit,
    cyberDesktopOn: Boolean,
    radialShortcut: String,
    onToggleWidgetEdit: () -> Unit,
    onClearRecents: () -> Unit,
    onNativeHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPanel: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
        }
    }
    var wifi by remember { mutableStateOf<Boolean?>(null) }
    var bluetooth by remember { mutableStateOf<Boolean?>(null) }
    var battery by remember { mutableStateOf(BatteryReading()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            battery = readBatteryReading(context)
            wifi = readWifiEnabled(context)
            bluetooth = readBluetoothEnabled()
            delay(5_000L)
        }
    }
    val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))

    Column(
        modifier = modifier
            .width(300.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 20.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Header: LYN, DESKTOP, clock and battery.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "LYN",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
            )
            if (!clean.hideTitles) {
                Text(
                    text = "DESKTOP",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            if (!clean.hideStatusLabels) {
                BatteryGlyph(
                    percent = battery.percent,
                    tint = palette.textOnDark,
                    levelColor = if (battery.charging) palette.accentAmber else palette.accentCoral,
                    width = 20.dp,
                    height = 11.dp,
                )
                Text(
                    text = battery.percent?.let { "$it%" } ?: "--",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
            Text(
                text = timeText,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
            )
        }
        // Chips: quick controls, then Wi-Fi and Bluetooth with their read state.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DockPanelChip(
                label = "CONTROLS",
                tint = palette.accentAmber,
                onClickLabel = "Quick controls",
                onClick = onOpenControls,
                icon = { tint -> ControlsGlyph(tint = tint, iconSize = 13.dp) },
            )
            DockPanelChip(
                label = "WI-FI ${dockStatusLabel(wifi)}",
                tint = if (wifi == true) palette.accentAmber else palette.mutedText,
                onClickLabel = "WI-FI",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        openSystemScreen(context, Settings.Panel.ACTION_WIFI)
                    } else {
                        openSystemScreen(context, Settings.ACTION_WIFI_SETTINGS)
                    }
                },
                icon = { tint -> WifiGlyph(tint, iconSize = 13.dp) },
            )
            DockPanelChip(
                label = "BT ${dockStatusLabel(bluetooth)}",
                tint = if (bluetooth == true) palette.accentAmber else palette.mutedText,
                onClickLabel = "Bluetooth",
                onClick = { openSystemScreen(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
                icon = { tint -> BluetoothGlyph(tint, iconSize = 12.dp) },
            )
        }
        DesktopMenuDivider()
        // Quick desktop settings popup: dock, recents, finder card and Ctrl shortcut keys.
        DesktopMenuRow(label = "DESKTOP SETTINGS", accent = palette.accentAmber) {
            onDismiss()
            onOpenSettings()
        }
        // Mobile LYN HOME tab. It leaves desktop mode for the normal launcher.
        DesktopMenuRow(label = "MOBILE LYN HOME") {
            onDismiss()
            onOpenTab(LynTab.HOME)
        }
        // APPS opens the full-screen desktop app grid instead of leaving desktop mode.
        DesktopMenuRow(label = "APPS  $appsShortcut", accent = palette.accentAmber) {
            onDismiss()
            onOpenApps()
        }
        // FINDER opens the popup card with all apps and folders. Shown only when the option is on.
        if (finder) {
            DesktopMenuRow(label = "FINDER  $finderShortcut", accent = palette.accentAmber) {
                onDismiss()
                onOpenFinder()
            }
        }
        DesktopMenuRow(label = "SEARCH  CTRL+SPACE", accent = palette.accentAmber) {
            onDismiss()
            onOpenSearch()
        }
        DesktopMenuRow(label = "WINDOWS") {
            onDismiss()
            onOpenWindows()
        }
        DesktopMenuRow(label = "TABLET HOME (NATIVE)") {
            onDismiss()
            onNativeHome()
        }
        DesktopMenuRow(label = "ADD WIDGET", accent = palette.accentAmber) {
            onDismiss()
            onOpenAddWidget()
        }
        if (cyberDesktopOn) {
            DesktopMenuRow(label = "RADIAL MENU  $radialShortcut", accent = palette.accentAmber) {
                onDismiss()
                onOpenRadial()
            }
        }
        if (hasWidgets) {
            DesktopMenuRow(label = if (widgetEdit) "DONE WIDGET EDIT" else "EDIT WIDGETS") {
                onDismiss()
                onToggleWidgetEdit()
            }
        }
        if (hasRecents) {
            DesktopMenuRow(label = "CLEAR RECENTS  $clearRecentsShortcut", accent = palette.accentAmber) {
                onDismiss()
                onClearRecents()
            }
        }
        DesktopMenuDivider()
        // LYN panels open as desktop windows.
        DesktopPanels.ALL.forEach { panel ->
            DesktopMenuRow(label = DesktopPanels.label(panel)) {
                onDismiss()
                onOpenPanel(panel)
            }
        }
        DesktopMenuDivider()
        DesktopMenuRow(label = "SYS") {
            onDismiss()
            onOpenTab(LynTab.SYS)
        }
        DesktopMenuRow(label = "TURN OFF DESKTOP MODE", accent = palette.accentAmber) {
            onDismiss()
            onOpenTab(null)
        }
    }
}

private fun dockStatusLabel(on: Boolean?): String = when (on) {
    true -> "ON"
    false -> "OFF"
    else -> "--"
}

@Composable
private fun DockPanelChip(
    label: String,
    tint: Color,
    onClickLabel: String,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.14f))
            .navClickable(onClickLabel = onClickLabel) { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon(tint)
        Text(
            text = label,
            color = tint,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun DesktopMenuDivider() {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(1.dp)
            .background(palette.surfaceSecondary.copy(alpha = 0.3f)),
    )
}

@Composable
private fun DesktopMenuRow(
    label: String,
    accent: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(shape)
            .clip(shape)
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Text(
            text = label,
            color = accent ?: palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.9.sp,
        )
    }
}

/**
 * Runs [onClick] with the press position on a mouse secondary (right) button press.
 * Consumed presses are skipped.
 */
@Composable
internal fun Modifier.onSecondaryClick(enabled: Boolean = true, onClick: (Offset) -> Unit): Modifier {
    val current by rememberUpdatedState(onClick)
    return this.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                    if (event.changes.any { it.isConsumed }) continue
                    val position = event.changes.lastOrNull()?.position ?: Offset.Zero
                    event.changes.forEach { it.consume() }
                    current(position)
                }
            }
        }
    }
}

// ---- desktop grid ----

@Composable
private fun DesktopGrid(
    items: List<DesktopItem>,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    appsByPackage: Map<String, List<AppEntry>> = emptyMap(),
    onOpenApp: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onLongPress: (DesktopItem) -> Unit,
    onGridBounds: (Rect, Float, Float, Int, Int) -> Unit,
    dropTarget: Pair<Int, Int>?,
    dockKeyAt: (Offset) -> String?,
    dockTarget: String?,
    onDockTarget: (String?) -> Unit,
    onDockDrop: (DesktopItem, String) -> Unit,
    emptyHint: String?,
    onDrop: (DesktopItem, Int, Int) -> Unit,
    onGridMenu: (Offset) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf<DesktopItem?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val gridOrigin = remember { mutableStateOf(Offset.Zero) }
    val currentDockKeyAt by rememberUpdatedState(dockKeyAt)

    BoxWithConstraints(modifier = modifier) {
        val columns = (maxWidth / 104.dp).toInt().coerceIn(4, DesktopSettings.MAX_COLS)
        val cellW = maxWidth / columns
        val cellH = 104.dp
        val rows = (maxHeight / cellH).toInt().coerceIn(1, DesktopSettings.MAX_ROWS)
        val cellWpx = with(density) { cellW.toPx() }
        val cellHpx = with(density) { cellH.toPx() }
        val visible = items.filter { it.col < columns && it.row < rows }
        val springSpec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSecondaryClick { point -> onGridMenu(point) }
                .onGloballyPositioned { coords ->
                    gridOrigin.value = coords.positionInRoot()
                    onGridBounds(coords.boundsInRoot(), cellWpx, cellHpx, columns, rows)
                },
        ) {
            // Cell that a dragged finder item will land in.
            dropTarget?.let { (col, row) ->
                if (col in 0 until columns && row in 0 until rows) {
                    val cellShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .size(cellW, cellH)
                            .graphicsLayer {
                                translationX = col * cellWpx
                                translationY = row * cellHpx
                            }
                            .padding(6.dp)
                            .clip(cellShape)
                            .background(palette.accentAmber.copy(alpha = 0.16f))
                            .border(1.2.dp, palette.accentAmber.copy(alpha = 0.6f), cellShape),
                    )
                }
            }
            if (visible.isEmpty() && emptyHint != null) {
                Text(
                    text = emptyHint,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                )
            }
            visible.forEach { item ->
                key(item.kind, item.ref) {
                    val baseX by animateFloatAsState(
                        targetValue = item.col * cellWpx,
                        animationSpec = if (effects.reducedMotion) snap() else springSpec,
                        label = "desktopCellX",
                    )
                    val baseY by animateFloatAsState(
                        targetValue = item.row * cellHpx,
                        animationSpec = if (effects.reducedMotion) snap() else springSpec,
                        label = "desktopCellY",
                    )
                    val isDragging = dragging?.let { it.kind == item.kind && it.ref == item.ref } == true
                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.08f else 1f,
                        animationSpec = if (effects.reducedMotion) snap() else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "desktopDragScale",
                    )
                    val app = if (item.kind == DesktopSettings.KIND_APP) appByKey[item.ref] else null
                    val folder = if (item.kind == DesktopSettings.KIND_FOLDER) folderById[item.ref] else null
                    Box(
                        modifier = Modifier
                            .size(cellW, cellH)
                            .zIndex(if (isDragging) 5f else 0f)
                            .graphicsLayer {
                                translationX = baseX + if (isDragging) dragOffset.x else 0f
                                translationY = baseY + if (isDragging) dragOffset.y else 0f
                                scaleX = dragScale
                                scaleY = dragScale
                                alpha = if (isDragging) 0.92f else 1f
                            }
                            .pointerInput(item.kind, item.ref, cellWpx, cellHpx, columns, rows) {
                                var startLocal = Offset.Zero
                                fun pointerRoot(from: DesktopItem): Offset = Offset(
                                    gridOrigin.value.x + from.col * cellWpx + dragOffset.x + startLocal.x,
                                    gridOrigin.value.y + from.row * cellHpx + dragOffset.y + startLocal.y,
                                )
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        dragging = item
                                        dragOffset = Offset.Zero
                                        startLocal = offset
                                    },
                                    onDrag = { change, delta ->
                                        change.consume()
                                        dragOffset += delta
                                        if (item.kind == DesktopSettings.KIND_APP) {
                                            onDockTarget(currentDockKeyAt(pointerRoot(item)))
                                        }
                                    },
                                    onDragEnd = {
                                        val from = dragging ?: return@detectDragGestures
                                        val dockKey = if (from.kind == DesktopSettings.KIND_APP) {
                                            currentDockKeyAt(pointerRoot(from))
                                        } else {
                                            null
                                        }
                                        val targetCol = (from.col + (dragOffset.x / cellWpx).roundToInt())
                                            .coerceIn(0, columns - 1)
                                        val targetRow = (from.row + (dragOffset.y / cellHpx).roundToInt())
                                            .coerceIn(0, rows - 1)
                                        dragging = null
                                        dragOffset = Offset.Zero
                                        onDockTarget(null)
                                        if (dockKey != null) {
                                            onDockDrop(from, dockKey)
                                        } else if (targetCol != from.col || targetRow != from.row) {
                                            onDrop(from, targetCol, targetRow)
                                        }
                                    },
                                    onDragCancel = {
                                        dragging = null
                                        dragOffset = Offset.Zero
                                        onDockTarget(null)
                                    },
                                )
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DesktopTile(
                            app = app,
                            folder = folder,
                            folderApps = folder?.let { f ->
                                f.packages.take(4).mapNotNull { appsByPackage[it]?.firstOrNull() }
                            }.orEmpty(),
                            onClick = {
                                if (app != null) onOpenApp(app) else if (folder != null) onOpenFolder(folder)
                            },
                            onLongClick = { onLongPress(item) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopTile(
    app: AppEntry?,
    folder: FolderSpec?,
    folderApps: List<AppEntry> = emptyList(),
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val iconShape = rememberIconShape()
    val icon = if (app != null) rememberAppIcon(app) else null
    val accent = if (folder != null) {
        (LocalLynCardOverrides.current[folder.id]?.accent ?: palette.accentFor(folder.accentKey))
    } else {
        palette.textOnDark
    }
    val label = app?.label ?: folder?.title ?: ""
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
            .navFocus(shape)
            .clip(shape)
            .navCombinedClickable(
                onClickLabel = "Open $label",
                onLongClickLabel = "Desktop options",
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .onSecondaryClick { onLongClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(if (folder != null) RoundedCornerShape(12.dp) else iconShape)
                    .background(
                        if (folder != null) accent.copy(alpha = 0.18f) else palette.surfaceSecondary.copy(alpha = 0.16f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    app != null && icon != null -> Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(iconShape),
                    )
                    app != null -> Text(
                        text = app.label.take(1).uppercase(),
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    folder != null && folderApps.isNotEmpty() -> FolderPreview(apps = folderApps, accent = accent)
                    folder != null -> FolderGlyph(tint = accent, iconSize = 24.dp)
                }
            }
            if (app != null) {
                AppNotificationDot(
                    packageName = app.packageName,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        if (!clean.hideAppNames) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                color = palette.textOnDark,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Up to four small app icons in a 2x2 grid for a desktop folder tile. */
@Composable
private fun FolderPreview(apps: List<AppEntry>, accent: Color) {
    val iconShape = rememberIconShape()
    Column(
        modifier = Modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        apps.chunked(2).forEach { rowApps ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            ) {
                rowApps.forEach { app ->
                    key(appKey(app)) {
                        val icon = rememberAppIcon(app)
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(iconShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(iconShape),
                                )
                            } else {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    color = accent,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---- floating dock ----

/** Dock button that opens the LYN panel above the dock. */
@Composable
private fun DockPanelButton(
    iconSize: Dp,
    slotWidth: Dp,
    open: Boolean,
    scale: Float,
    onToggle: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val scaleAnim by animateFloatAsState(
        targetValue = scale,
        animationSpec = if (effects.reducedMotion || effects.performance) {
            snap()
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "dockPanelScale",
    )
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .width(slotWidth)
            .zIndex(if (scaleAnim > 1.02f) 1f else 0f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .navFocus(shape)
            .clip(shape)
            .semantics { contentDescription = "LYN panel" }
            .navClickable(onClickLabel = if (open) "Close LYN panel" else "Open LYN panel") { onToggle() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(iconSize + 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (open) {
                            palette.accentCoral.copy(alpha = 0.24f)
                        } else {
                            palette.surfaceSecondary.copy(alpha = 0.14f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "LYN",
                    color = if (open) palette.accentAmber else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (iconSize < 34.dp) 8.sp else 9.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (open) palette.accentAmber else Color.Transparent),
            )
        }
    }
}

/** Dock shortcut that runs a native Android action: Home or Recent apps. */
@Composable
private fun DockNavButton(
    description: String,
    onClickLabel: String,
    iconSize: Dp,
    slotWidth: Dp,
    scale: Float,
    onClick: () -> Unit,
    glyph: @Composable (Color) -> Unit,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val scaleAnim by animateFloatAsState(
        targetValue = scale,
        animationSpec = if (effects.reducedMotion || effects.performance) {
            snap()
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "dockNavScale",
    )
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .width(slotWidth)
            .zIndex(if (scaleAnim > 1.02f) 1f else 0f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .navFocus(shape)
            .clip(shape)
            .semantics { contentDescription = description }
            .navClickable(onClickLabel = onClickLabel) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = 4.dp)
                .size(iconSize + 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            glyph(palette.textOnDark)
        }
    }
}

@Composable
private fun DesktopDock(
    pinnedKeys: List<String>,
    recentKeys: List<String>,
    appByKey: Map<String, AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (key: String, recent: Boolean) -> Unit,
    onReorderPinned: (List<String>) -> Unit,
    onReorderRecent: (List<String>) -> Unit,
    onEditDock: () -> Unit,
    pileKeys: List<String> = emptyList(),
    pileOpen: Boolean = false,
    onPileBounds: (Rect) -> Unit = {},
    onPileClick: () -> Unit = {},
    onPileHover: (Boolean) -> Unit = {},
    panelOpen: Boolean = false,
    onTogglePanel: () -> Unit = {},
    panelFocus: FocusRequester? = null,
    showNavButtons: Boolean = true,
    onHome: () -> Unit = {},
    onRecents: () -> Unit = {},
    dockBorderEnabled: Boolean = true,
    dockBorderOpacity: Float = 1f,
    folders: Map<String, List<String>> = emptyMap(),
    dropTarget: String? = null,
    onOpenFolder: (String) -> Unit = {},
    onSlotBounds: (String, Rect) -> Unit = { _, _ -> },
    onSlotRemoved: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val density = LocalDensity.current
    // Solid and super performance skip magnification. Reduced motion keeps it but snaps, no spring.
    val magnify = !effects.performance
    BoxWithConstraints(modifier = modifier) {
        val directRecents = recentKeys.take(DesktopSettings.MAX_DOCK_RECENT_ICONS)
        val showPile = pileKeys.isNotEmpty()
        val navCount = if (showNavButtons) 2 else 0
        val total = pinnedKeys.size + directRecents.size + if (showPile) 1 else 0 + navCount
        val iconSize: Dp = if (total > 8) 30.dp else 38.dp
        val slotStep = iconSize + 14.dp
        // Slots are kept for the LYN panel button and the native HOME and RECENTS buttons.
        val maxItems = (((maxWidth - 28.dp) / slotStep).toInt() - 1 - navCount).coerceAtLeast(1)
        // The pile keeps one slot. Narrow screens keep the pinned apps and shorten the recent side.
        val appSlots = (maxItems - if (showPile) 1 else 0).coerceAtLeast(1)
        val shownPins = if (pinnedKeys.size + directRecents.size > appSlots) {
            pinnedKeys.take((appSlots - minOf(directRecents.size, 1)).coerceAtLeast(1))
        } else {
            pinnedKeys
        }
        val shownRecents = directRecents.take((appSlots - shownPins.size).coerceAtLeast(0))
        val slotWidth = slotStep - 4.dp
        val slotStepPx = with(density) { slotStep.toPx() }
        // Slot centers in dock coordinates, used for the hover magnification falloff.
        val slotPx = with(density) { slotWidth.toPx() }
        val gapPx = with(density) { 4.dp.toPx() }
        val padPx = with(density) { 8.dp.toPx() }
        val divPx = with(density) { 1.dp.toPx() }
        // Slot 0 is the LYN panel button, then a divider, pinned apps, a divider, the last few
        // recents and the recent pile.
        val hasApps = shownPins.isNotEmpty() || shownRecents.isNotEmpty() || showPile
        val centers = ArrayList<Float>(shownPins.size + shownRecents.size + 2)
        var cursor = padPx
        centers.add(cursor + slotPx / 2f)
        cursor += slotPx + gapPx
        if (hasApps) {
            cursor += divPx + gapPx
            shownPins.forEach { _ ->
                centers.add(cursor + slotPx / 2f)
                cursor += slotPx + gapPx
            }
            if (shownRecents.isNotEmpty()) {
                if (shownPins.isNotEmpty()) cursor += divPx + gapPx
                shownRecents.forEach { _ ->
                    centers.add(cursor + slotPx / 2f)
                    cursor += slotPx + gapPx
                }
            }
            if (showPile) {
                centers.add(cursor + slotPx / 2f)
                cursor += slotPx + gapPx
            }
        }
        var navStart = -1
        if (showNavButtons) {
            cursor += divPx + gapPx
            navStart = centers.size
            repeat(2) {
                centers.add(cursor + slotPx / 2f)
                cursor += slotPx + gapPx
            }
        }
        // Pointer x in dock coordinates. Mouse hover and a finger slide both move it.
        var hoverX by remember { mutableStateOf<Float?>(null) }
        val scaleAt: (Int) -> Float = { index ->
            val x = hoverX
            val center = centers.getOrNull(index)
            if (!magnify || x == null || center == null) {
                1f
            } else {
                val reach = slotPx * 2.1f
                val dist = abs(x - center)
                if (dist >= reach) {
                    1f
                } else {
                    val t = 1f - dist / reach
                    val smooth = t * t * (3f - 2f * t)
                    1f + 0.42f * smooth
                }
            }
        }
        Box {
            // The glass sits on its own layer behind the icons, so the clip and border stay on
            // the dock bar. A magnified icon draws over the border instead of being cut by it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .glass(
                        palette.surfaceContrast,
                        RoundedCornerShape(26.dp),
                        elevation = 20.dp,
                        showBorder = dockBorderEnabled,
                        borderOpacity = dockBorderOpacity,
                    ),
            )
            Row(
                modifier = Modifier
                    .pointerInput(magnify) {
                        if (!magnify) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                when (event.type) {
                                    PointerEventType.Enter, PointerEventType.Move, PointerEventType.Press -> {
                                        hoverX = event.changes.lastOrNull()?.position?.x
                                    }
                                    PointerEventType.Release, PointerEventType.Exit -> hoverX = null
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .onSecondaryClick { onEditDock() }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DockPanelButton(
                    iconSize = iconSize,
                    slotWidth = slotWidth,
                    open = panelOpen,
                    scale = scaleAt(0),
                    onToggle = onTogglePanel,
                    focusRequester = panelFocus,
                )
                if (shownPins.isNotEmpty() || shownRecents.isNotEmpty() || showPile) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(palette.surfaceSecondary.copy(alpha = 0.38f)),
                    )
                }
                if (shownPins.isNotEmpty()) {
                    DockGroup(
                        keys = shownPins,
                        recent = false,
                        appByKey = appByKey,
                        iconSize = iconSize,
                        slotWidth = slotWidth,
                        slotStepPx = slotStepPx,
                        startIndex = 1,
                        scaleAt = scaleAt,
                        onLaunch = onLaunch,
                        onLongPress = { key -> onLongPress(key, false) },
                        onReorder = onReorderPinned,
                        folders = folders,
                        dropTarget = dropTarget,
                        onOpenFolder = onOpenFolder,
                        onSlotBounds = onSlotBounds,
                        onSlotRemoved = onSlotRemoved,
                    )
                }
                if (shownPins.isNotEmpty() && shownRecents.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(palette.surfaceSecondary.copy(alpha = 0.38f)),
                    )
                }
                if (shownRecents.isNotEmpty()) {
                    DockGroup(
                        keys = shownRecents,
                        recent = true,
                        appByKey = appByKey,
                        iconSize = iconSize,
                        slotWidth = slotWidth,
                        slotStepPx = slotStepPx,
                        startIndex = shownPins.size + 1,
                        scaleAt = scaleAt,
                        onLaunch = onLaunch,
                        onLongPress = { key -> onLongPress(key, true) },
                        onReorder = onReorderRecent,
                        folders = emptyMap(),
                        dropTarget = null,
                        onOpenFolder = {},
                        onSlotBounds = { _, _ -> },
                        onSlotRemoved = {},
                    )
                }
                if (showPile) {
                    RecentPileIcon(
                        apps = pileKeys.mapNotNull { appByKey[it] },
                        iconSize = iconSize,
                        slotWidth = slotWidth,
                        open = pileOpen,
                        scale = scaleAt(shownPins.size + shownRecents.size + 1),
                        onClick = onPileClick,
                        onHover = onPileHover,
                        onBounds = onPileBounds,
                    )
                }
                if (showNavButtons) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(palette.surfaceSecondary.copy(alpha = 0.38f)),
                    )
                    DockNavButton(
                        description = "Dex home",
                        onClickLabel = "Go to desktop home",
                        iconSize = iconSize,
                        slotWidth = slotWidth,
                        scale = if (navStart >= 0) scaleAt(navStart) else 1f,
                        onClick = onHome,
                    ) { tint -> HomeGlyph(tint = tint, iconSize = 17.dp) }
                    DockNavButton(
                        description = "Recent apps",
                        onClickLabel = "Open recent apps",
                        iconSize = iconSize,
                        slotWidth = slotWidth,
                        scale = if (navStart >= 0) scaleAt(navStart + 1) else 1f,
                        onClick = onRecents,
                    ) { tint -> RecentsGlyph(tint = tint, iconSize = 17.dp) }
                }
            }
        }
    }
}

/**
 * One dock group: pinned apps or recent apps. Drag to reorder. The dragged icon follows the
 * pointer with graphicsLayer and the list reorders once per slot change, so no relayout runs
 * every frame. Long press opens the options dialog.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockGroup(
    keys: List<String>,
    recent: Boolean,
    appByKey: Map<String, AppEntry>,
    iconSize: Dp,
    slotWidth: Dp,
    slotStepPx: Float,
    startIndex: Int,
    scaleAt: (Int) -> Float,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    folders: Map<String, List<String>>,
    dropTarget: String?,
    onOpenFolder: (String) -> Unit,
    onSlotBounds: (String, Rect) -> Unit,
    onSlotRemoved: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    var order by remember { mutableStateOf(keys) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    LaunchedEffect(keys) {
        if (dragKey == null && order != keys) order = keys
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        order.forEachIndexed { index, key ->
            val app = appByKey[key] ?: return@forEachIndexed
            val folder = if (recent) null else folders[key]
            val isDragging = dragKey == key
            val isDropTarget = !recent && dropTarget == key
            if (!recent) {
                DisposableEffect(key) {
                    onDispose { onSlotRemoved(key) }
                }
            }
            val targetScale = if (isDragging) 1.12f else scaleAt(startIndex + index)
            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = if (effects.reducedMotion || effects.performance) {
                    snap()
                } else {
                    // Light, interruptible spring, so the grow follows a moving pointer.
                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                },
                label = "dockDragScale",
            )
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .zIndex(if (isDragging) 2f else if (targetScale > 1.02f) 1f else 0f)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        translationX = if (isDragging) dragOffset else 0f
                        scaleX = scale
                        scaleY = scale
                        alpha = if (isDragging) 0.94f else 1f
                    }
                    .onGloballyPositioned { coords ->
                        if (!recent) onSlotBounds(key, coords.boundsInRoot())
                    }
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (isDropTarget) palette.accentAmber.copy(alpha = 0.24f) else Color.Transparent)
                    .semantics {
                        contentDescription = if (folder != null) {
                            "Open ${app.label} folder, ${folder.size + 1} apps"
                        } else {
                            app.label
                        }
                    }
                    .navCombinedClickable(
                        onClickLabel = if (folder != null) "Open ${app.label} folder" else "Open ${app.label}",
                        onLongClickLabel = "Dock options",
                        onLongClick = { onLongPress(key) },
                        onClick = { if (folder != null) onOpenFolder(key) else onLaunch(app) },
                    )
                    .onSecondaryClick { onLongPress(key) }
                    .pointerInput(key, slotStepPx) {
                        detectDragGestures(
                            onDragStart = {
                                dragKey = key
                                dragOffset = 0f
                            },
                            onDrag = { change, delta ->
                                change.consume()
                                val active = dragKey ?: return@detectDragGestures
                                dragOffset += delta.x
                                val currentIndex = order.indexOf(active)
                                if (currentIndex < 0) return@detectDragGestures
                                val slots = (dragOffset / slotStepPx).roundToInt()
                                if (slots != 0) {
                                    val targetIndex = (currentIndex + slots).coerceIn(0, order.lastIndex)
                                    val moved = targetIndex - currentIndex
                                    if (moved != 0) {
                                        val next = order.toMutableList()
                                        next.removeAt(currentIndex)
                                        next.add(targetIndex, active)
                                        order = next
                                        dragOffset -= moved * slotStepPx
                                    }
                                }
                            },
                            onDragEnd = {
                                val finished = order
                                val moved = dragKey != null && finished != keys
                                dragKey = null
                                dragOffset = 0f
                                if (moved) onReorder(finished)
                            },
                            onDragCancel = {
                                dragKey = null
                                dragOffset = 0f
                                if (order != keys) order = keys
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DockIcon(
                        app = app,
                        iconSize = iconSize,
                        recent = recent,
                        folderCount = folder?.let { it.size + 1 } ?: 0,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockIcon(
    app: AppEntry,
    iconSize: Dp,
    recent: Boolean,
    folderCount: Int = 0,
) {
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    val icon = rememberAppIcon(app)
    Column(
        modifier = Modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.14f)),
        ) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(iconShape),
                    )
                } else {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
            // Small count badge marks a dock folder that holds more than one app.
            if (folderCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(1.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accentAmber)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = folderCount.coerceAtMost(9).toString(),
                        color = palette.textOnLight,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        // Dot under each recent app.
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (recent) palette.accentAmber else Color.Transparent),
        )
    }
}

/** Stack of older dock recents. Tap or hover to pop them out above the dock. */
@Composable
private fun RecentPileIcon(
    apps: List<AppEntry>,
    iconSize: Dp,
    slotWidth: Dp,
    open: Boolean,
    scale: Float,
    onClick: () -> Unit,
    onHover: (Boolean) -> Unit,
    onBounds: (Rect) -> Unit,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val iconShape = rememberIconShape()
    val front = apps.firstOrNull()
    val icon = if (front != null) rememberAppIcon(front) else null
    val currentHover by rememberUpdatedState(onHover)
    val scaleAnim by animateFloatAsState(
        targetValue = scale,
        animationSpec = if (effects.reducedMotion || effects.performance) {
            snap()
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "pileScale",
    )
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .width(slotWidth)
            .zIndex(if (open || scaleAnim > 1.02f) 1f else 0f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .onGloballyPositioned { coords -> onBounds(coords.boundsInRoot()) }
            .navFocus(shape)
            .clip(shape)
            .background(if (open) palette.accentAmber.copy(alpha = 0.22f) else Color.Transparent)
            .semantics { contentDescription = "Recent apps pile, ${apps.size} apps" }
            .navClickable(onClickLabel = "Open recent apps pile") { onClick() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        when (event.type) {
                            PointerEventType.Enter -> currentHover(true)
                            PointerEventType.Move -> if (event.changes.none { it.pressed }) currentHover(true)
                            PointerEventType.Exit -> currentHover(false)
                            else -> Unit
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(iconSize + 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Two tilted cards behind the front icon make the pile look like a stack.
                val backShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .size(iconSize - 2.dp)
                        .graphicsLayer {
                            translationX = -4.dp.toPx()
                            translationY = -3.dp.toPx()
                            rotationZ = -9f
                        }
                        .clip(backShape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.5f))
                        .border(1.dp, palette.accentAmber.copy(alpha = 0.4f), backShape),
                )
                Box(
                    modifier = Modifier
                        .size(iconSize - 2.dp)
                        .graphicsLayer {
                            translationX = 4.dp.toPx()
                            translationY = -2.dp.toPx()
                            rotationZ = 8f
                        }
                        .clip(backShape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.5f))
                        .border(1.dp, palette.accentAmber.copy(alpha = 0.4f), backShape),
                )
                // Front tile: first app in the pile.
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconShape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (icon != null && front != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = front.label,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(iconShape),
                        )
                    } else {
                        Text(
                            text = (front?.label?.take(1) ?: "R").uppercase(),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
                // Small count badge shows how many apps sit in the pile.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accentAmber)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = apps.size.coerceAtMost(9).toString(),
                        color = palette.textOnLight,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (open) palette.accentAmber else Color.Transparent),
            )
        }
    }
}

/**
 * Popped-out dock recent pile. The apps fly out from the pile icon in [style]:
 * FAN spreads in an arc, COLUMN rises straight up and ROW slides out in a row.
 * A tap opens an app; right-click runs [onLongPress]. Hover enters and exits are reported
 * through [onHover], so a mouse can move from the pile icon into the popped-out apps.
 */
@Composable
private fun DesktopRecentPileOverlay(
    open: Boolean,
    apps: List<AppEntry>,
    anchor: Offset,
    style: String,
    animate: Boolean,
    onHover: (Boolean) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val density = LocalDensity.current
    val iconShape = rememberIconShape()
    val cleanStyle = RecentPileStyles.clean(style)
    val currentHover by rememberUpdatedState(onHover)
    val iconPx = with(density) { 52.dp.toPx() }
    val half = iconPx / 2f
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val count = apps.size
        val fanRadius = with(density) { 82.dp.toPx() }
        val rowStep = with(density) { 58.dp.toPx() }
        val columnStep = with(density) { 58.dp.toPx() }
        val rowLift = with(density) { 76.dp.toPx() }
        apps.forEachIndexed { index, app ->
            key(appKey(app)) {
                val t = if (count <= 1) 0.5f else index.toFloat() / (count - 1).toFloat()
                val radians = ((-62f + 124f * t) * kotlin.math.PI / 180.0).toFloat()
                val targetX = when (cleanStyle) {
                    RecentPileStyles.ROW -> anchor.x + (index - (count - 1) / 2f) * rowStep
                    else -> anchor.x + fanRadius * sin(radians)
                }
                val targetY = when (cleanStyle) {
                    RecentPileStyles.COLUMN -> anchor.y - columnStep * (index + 1)
                    RecentPileStyles.ROW -> anchor.y - rowLift
                    else -> anchor.y - fanRadius * cos(radians)
                }
                val maxX = (widthPx - half).coerceAtLeast(half)
                val maxY = (heightPx - half).coerceAtLeast(half)
                val x = targetX.coerceIn(half, maxX)
                val y = targetY.coerceIn(half, maxY)
                val progress by animateFloatAsState(
                    targetValue = if (open) 1f else 0f,
                    animationSpec = if (animate) {
                        tween(
                            durationMillis = 260,
                            delayMillis = if (open) index * 26 else 0,
                            easing = FastOutSlowInEasing,
                        )
                    } else {
                        snap()
                    },
                    label = "pilePop",
                )
                if (progress > 0.01f) {
                    val px = anchor.x + (x - anchor.x) * progress
                    val py = anchor.y + (y - anchor.y) * progress
                    val appShape = RoundedCornerShape(16.dp)
                    val icon = rememberAppIcon(app)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((px - half).roundToInt(), (py - half).roundToInt()) }
                            .size(52.dp)
                            .graphicsLayer {
                                alpha = progress.coerceIn(0f, 1f)
                                val s = 0.55f + 0.45f * progress
                                scaleX = s
                                scaleY = s
                            }
                            .then(
                                if (open) {
                                    Modifier
                                        .navFocus(appShape)
                                        .clip(appShape)
                                        .background(palette.surfaceContrast.copy(alpha = 0.9f))
                                        .border(1.dp, palette.accentAmber.copy(alpha = 0.55f), appShape)
                                        .navClickable(onClickLabel = "Open ${app.label}") { onLaunch(app) }
                                        .onSecondaryClick { onLongPress(app) }
                                } else {
                                    Modifier
                                        .clip(appShape)
                                        .background(palette.surfaceContrast.copy(alpha = 0.9f))
                                },
                            )
                            .pointerInput(open) {
                                if (!open) return@pointerInput
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        when (event.type) {
                                            PointerEventType.Enter -> currentHover(true)
                                            PointerEventType.Move -> if (event.changes.none { it.pressed }) currentHover(true)
                                            PointerEventType.Exit -> currentHover(false)
                                            else -> Unit
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (icon != null) {
                            Image(
                                bitmap = icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(iconShape),
                            )
                        } else {
                            Text(
                                text = app.label.take(1).uppercase(),
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Popup above the dock with the apps inside one dock folder. Tap an app to open it.
 * Drag an app onto the open popup to add it to the folder: [dropHover] shows the drop highlight.
 */
@Composable
private fun DesktopDockFolderCard(
    title: String,
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onAdd: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    dropHover: Boolean = false,
    onBounds: (Rect) -> Unit = {},
    onGridDragStart: (Offset) -> Boolean = { false },
    onGridDragMove: (Offset) -> Unit = {},
    onGridDragEnd: (Offset) -> Unit = {},
    onGridDragCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val cols = 4
    var backdropCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentGridDragStart by rememberUpdatedState(onGridDragStart)
    val currentGridDragMove by rememberUpdatedState(onGridDragMove)
    val currentGridDragEnd by rememberUpdatedState(onGridDragEnd)
    val currentGridDragCancel by rememberUpdatedState(onGridDragCancel)
    Box(modifier = modifier.fillMaxSize()) {
        // The backdrop closes the popup on a tap. It also starts a drag of the desktop grid app
        // under the pointer, so apps can still be dragged onto the popup while it covers the grid.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .onGloballyPositioned { backdropCoords = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastRoot = backdropCoords?.localToRoot(down.position) ?: Offset.Zero
                        var reached = false
                        var draggingGrid = false
                        val start = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                            reached = true
                            lastRoot = backdropCoords?.localToRoot(change.position) ?: lastRoot
                            if (currentGridDragStart(lastRoot)) {
                                draggingGrid = true
                                change.consume()
                            }
                        }
                        if (start != null && draggingGrid) {
                            val finished = drag(start.id) { change ->
                                change.consume()
                                lastRoot = backdropCoords?.localToRoot(change.position) ?: lastRoot
                                currentGridDragMove(lastRoot)
                            }
                            if (finished) currentGridDragEnd(lastRoot) else currentGridDragCancel()
                        } else if (!reached) {
                            currentDismiss()
                        }
                    }
                },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = 96.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 24.dp)
                .then(
                    if (dropHover) {
                        Modifier.border(1.5.dp, palette.accentAmber.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    },
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = title,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onAdd != null) {
                    DesktopTextChip(
                        label = "ADD APP",
                        enabled = apps.size - 1 < DesktopSettings.MAX_DOCK_FOLDER_APPS,
                        onClick = onAdd,
                    )
                }
                Text(
                    text = if (dropHover) "DROP TO ADD" else "${apps.size} APPS",
                    color = if (dropHover) palette.accentAmber else palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                DesktopCloseChip(onClick = onDismiss)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                apps.chunked(cols).forEach { rowApps ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowApps.forEach { app ->
                            key(appKey(app)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    DesktopFinderRecentApp(
                                        app = app,
                                        onOpen = { onLaunch(app) },
                                        onLongPress = { onLongPress(app) },
                                    )
                                }
                            }
                        }
                        repeat(cols - rowApps.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

// ---- app finder popup card ----

private data class FinderEntry(
    val kind: String,
    val ref: String,
    val label: String,
    val app: AppEntry?,
    val folder: FolderSpec?,
)

/**
 * Popup card with all apps and HOME folders. Tap to open. Drag an app or folder onto the
 * desktop grid to place it there. Apps stay hidden in this card, so the desktop stays clean.
 */
@Composable
private fun DesktopFinderCard(
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    recentApps: List<AppEntry>,
    shortcutLabel: String,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onDismiss: () -> Unit,
    onDragStart: (FinderDragItem, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    val searchFocus = remember { FocusRequester() }
    val pillFocus = remember { FocusRequester() }
    val tokens = remember(query) { DesktopSearch.tokens(query) }
    val allEntries = remember(apps, folders) {
        folders.map { FinderEntry(DesktopSettings.KIND_FOLDER, it.id, it.title, null, it) } +
            apps.map { FinderEntry(DesktopSettings.KIND_APP, appKey(it), it.label, it, null) }
    }
    val entries = remember(allEntries, tokens) {
        if (tokens.isEmpty()) allEntries
        else allEntries.filter { DesktopSearch.matches(it.label, tokens) }
    }
    val closeSearch: () -> Unit = {
        if (searchActive) {
            searchActive = false
            keyboard?.hide()
        }
    }
    LaunchedEffect(query) { page = 0 }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { pillFocus.requestFocus() }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                ) {
                    closeSearch()
                    onDismiss()
                    true
                } else {
                    false
                }
            },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .pointerInput(Unit) { detectTapGestures { closeSearch(); onDismiss() } },
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .fillMaxWidth(0.82f)
                .widthIn(max = 640.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 24.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "APP FINDER",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = shortcutLabel,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${entries.size} ITEMS",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                DesktopCloseChip(onClick = {
                    closeSearch()
                    onDismiss()
                })
            }
            Text(
                text = "SEARCH, OR DRAG AN APP ONTO THE DESKTOP GRID OR A DOCK ICON TO ADD IT. TAP TO OPEN. BACK OR ESC CLOSES.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
                lineHeight = 12.sp,
            )
            DesktopSearchField(
                value = query,
                onValueChange = { query = searchInput(it) },
                active = searchActive,
                onActivate = { searchActive = true },
                focusRequester = if (searchActive) searchFocus else pillFocus,
                placeholder = "SEARCH APPS AND FOLDERS",
                modifier = Modifier.fillMaxWidth(),
            )
            if (tokens.isEmpty() && recentApps.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "RECENT",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 1.sp,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        recentApps.forEach { app ->
                            key(appKey(app)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    DesktopFinderRecentApp(
                                        app = app,
                                        onOpen = {
                                            closeSearch()
                                            onLaunch(app)
                                        },
                                    )
                                }
                            }
                        }
                        // Keep the row to six slots so one recent app does not stretch.
                        repeat((6 - recentApps.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(286.dp),
            ) {
                val cols = (maxWidth / 78.dp).toInt().coerceIn(3, 7)
                val rows = (maxHeight / 86.dp).toInt().coerceAtLeast(1)
                val pageSize = (cols * rows).coerceAtLeast(1)
                val pageCount = ((entries.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                val current = page.coerceIn(0, pageCount - 1)
                val pageEntries = entries.drop(current * pageSize).take(pageSize)
                if (entries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (tokens.isEmpty()) {
                                "NO APPS OR FOLDERS"
                            } else {
                                "NO MATCH FOR \"${query.trim().uppercase()}\""
                            },
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        pageEntries.chunked(cols).forEach { rowEntries ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                rowEntries.forEach { entry ->
                                    key(entry.kind, entry.ref) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        ) {
                                            DesktopFinderTile(
                                                entry = entry,
                                                onOpen = {
                                                    closeSearch()
                                                    if (entry.app != null) {
                                                        onLaunch(entry.app)
                                                    } else if (entry.folder != null) {
                                                        onOpenFolder(entry.folder)
                                                    }
                                                },
                                                onDragStart = { point ->
                                                    onDragStart(
                                                        FinderDragItem(entry.kind, entry.ref),
                                                        point,
                                                    )
                                                },
                                                onDragMove = onDragMove,
                                                onDragEnd = onDragEnd,
                                                onDragCancel = onDragCancel,
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowEntries.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                // Page chips sit in the bottom row, so the grid height stays stable.
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    DesktopTextChip(
                        label = "PREV",
                        enabled = current > 0,
                        onClick = { page = (current - 1).coerceAtLeast(0) },
                    )
                    Text(
                        text = "PAGE ${current + 1} / $pageCount",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    DesktopTextChip(
                        label = "NEXT",
                        enabled = current < pageCount - 1,
                        onClick = { page = (current + 1).coerceAtMost(pageCount - 1) },
                    )
                }
            }
        }
    }
}

/** One recent app in the finder card. Tap opens it. Right-click runs [onLongPress] when set. */
@Composable
private fun DesktopFinderRecentApp(
    app: AppEntry,
    onOpen: () -> Unit,
    onLongPress: (() -> Unit)? = null,
) {
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    val icon = rememberAppIcon(app)
    val shape = RoundedCornerShape(12.dp)
    val tapModifier = if (onLongPress != null) {
        Modifier.navCombinedClickable(
            onClickLabel = "Open ${app.label}",
            onLongClickLabel = "App options",
            onLongClick = onLongPress,
            onClick = onOpen,
        )
    } else {
        Modifier.navClickable(onClickLabel = "Open ${app.label}") { onOpen() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(shape)
            .clip(shape)
            .then(tapModifier)
            .onSecondaryClick(enabled = onLongPress != null) { onLongPress?.invoke() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(iconShape)
                .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(iconShape),
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = app.label,
            color = palette.textOnDark,
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** One app or folder in the finder card. Tap opens it. Drag lifts it onto the desktop grid. */
@Composable
private fun DesktopFinderTile(
    entry: FinderEntry,
    onOpen: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
    onDragCancel: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    val app = entry.app
    val folder = entry.folder
    val icon = if (app != null) rememberAppIcon(app) else null
    val accent = if (folder != null) palette.accentFor(folder.accentKey) else palette.textOnDark
    val shape = RoundedCornerShape(14.dp)
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .onGloballyPositioned { tileCoords = it }
            .navFocus(shape)
            .clip(shape)
            .navClickable(onClickLabel = "Open ${entry.label}") { onOpen() }
            .pointerInput(entry.kind, entry.ref) {
                var lastRoot = Offset.Zero
                detectDragGestures(
                    onDragStart = { offset ->
                        val point = tileCoords?.localToRoot(offset) ?: Offset.Zero
                        lastRoot = point
                        onDragStart(point)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val point = tileCoords?.localToRoot(change.position) ?: lastRoot
                        lastRoot = point
                        onDragMove(point)
                    },
                    onDragEnd = { onDragEnd(lastRoot) },
                    onDragCancel = { onDragCancel() },
                )
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(if (folder != null) RoundedCornerShape(10.dp) else iconShape)
                .background(
                    if (folder != null) {
                        accent.copy(alpha = 0.18f)
                    } else {
                        palette.surfaceSecondary.copy(alpha = 0.16f)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                app != null && icon != null -> Image(
                    bitmap = icon,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(iconShape),
                )
                app != null -> Text(
                    text = app.label.take(1).uppercase(),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                folder != null -> FolderGlyph(tint = accent, iconSize = 21.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = entry.label,
            color = palette.textOnDark,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Floating tile that follows the pointer while an app or folder is dragged from the finder. */
@Composable
private fun DesktopFinderGhost(
    dragState: FinderDragState,
    dragSpace: DesktopDragSpace,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    modifier: Modifier = Modifier,
) {
    val item = dragState.item ?: return
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    val app = if (item.kind == DesktopSettings.KIND_APP) appByKey[item.ref] else null
    val folder = if (item.kind == DesktopSettings.KIND_FOLDER) folderById[item.ref] else null
    val icon = if (app != null) rememberAppIcon(app) else null
    val accent = if (folder != null) palette.accentFor(folder.accentKey) else palette.textOnDark
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(64.dp)
            .graphicsLayer {
                translationX = dragState.pos.x - dragSpace.rootOrigin.x - 32.dp.toPx()
                translationY = dragState.pos.y - dragSpace.rootOrigin.y - 32.dp.toPx()
                scaleX = 1.05f
                scaleY = 1.05f
                alpha = 0.92f
            }
            .clip(shape)
            .background(palette.surfaceContrast.copy(alpha = 0.85f))
            .border(1.dp, palette.accentAmber.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            app != null && icon != null -> Image(
                bitmap = icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(42.dp)
                    .clip(iconShape),
            )
            app != null -> Text(
                text = app.label.take(1).uppercase(),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            folder != null -> FolderGlyph(tint = accent, iconSize = 28.dp)
        }
    }
}

// ---- dock picker ----

/** App list to replace one pinned dock app, or to add and remove pins from the whole dock. */
@Composable
private fun DesktopDockPickerDialog(
    title: String,
    subtitle: String,
    apps: List<AppEntry>,
    pinnedKeys: List<String>,
    replaceKey: String?,
    onPick: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(apps, key = { _, app -> "dockpick:" + appKey(app) }) { _, app ->
                    val key = appKey(app)
                    val pinned = key in pinnedKeys
                    val isSlot = key == replaceKey
                    val canPick = replaceKey != null || pinned || pinnedKeys.size < DesktopSettings.MAX_DOCK
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(shape)
                            .clip(shape)
                            .background(
                                if (isSlot) palette.accentCoral.copy(alpha = 0.22f) else Color.Transparent,
                            )
                            .navClickable(
                                enabled = canPick,
                                onClickLabel = if (pinned && replaceKey == null) "Remove ${app.label}" else "Add ${app.label}",
                            ) { onPick(app) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        val icon = rememberAppIcon(app)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(iconShape)
                                .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(iconShape),
                                )
                            } else {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Text(
                            text = app.label,
                            color = if (canPick) palette.textOnDark else palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (pinned) {
                            Text(
                                text = if (isSlot) "THIS SLOT" else "PINNED",
                                color = palette.accentAmber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                letterSpacing = 0.7.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val shape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .navFocus(shape)
                        .clip(shape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.25f))
                        .navClickable(onClickLabel = "Close") { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = "CLOSE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

// ---- options dialog ----

@Composable
private fun DesktopActionDialog(
    title: String,
    subtitle: String?,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            actions.forEach { (label, onClick) ->
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .navFocus(shape)
                        .clip(shape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.14f))
                        .navClickable(onClickLabel = label) { onClick() }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = label,
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val shape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .navFocus(shape)
                        .clip(shape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.25f))
                        .navClickable(onClickLabel = "Close") { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = "CLOSE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

/** Dialog that picks an app to add to the open dock folder. */
@Composable
private fun DesktopFolderAddDialog(
    title: String,
    subtitle: String,
    apps: List<AppEntry>,
    onPick: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
            )
            Spacer(Modifier.height(10.dp))
            if (apps.isEmpty()) {
                Text(
                    text = "NO MORE APPS TO ADD",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(apps, key = { _, app -> "folderadd:" + appKey(app) }) { _, app ->
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navFocus(shape)
                                .clip(shape)
                                .navClickable(onClickLabel = "Add ${app.label}") { onPick(app) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            val icon = rememberAppIcon(app)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(iconShape)
                                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(iconShape),
                                    )
                                } else {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = palette.textOnDark,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val shape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .navFocus(shape)
                        .clip(shape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.25f))
                        .navClickable(onClickLabel = "Close") { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = "CLOSE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

/**
 * Window overview over the desktop: every open and minimized LYN window as a card.
 * Tap a card to focus or restore it. Tap the X to close it. BACK closes the overview.
 */
@Composable
private fun DesktopWindowOverview(
    windows: List<DesktopWindow>,
    focusedPanel: String?,
    onOpen: (String) -> Unit,
    onClose: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { firstFocus.requestFocus() }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f)
                .widthIn(max = 760.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(24.dp), elevation = 24.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "WINDOWS",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = "${windows.size} OPEN",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.weight(1f),
                )
                DesktopCloseChip(
                    onClick = onDismiss,
                    modifier = if (windows.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier,
                )
            }
            if (windows.isEmpty()) {
                Text(
                    text = "NO OPEN WINDOWS. OPEN A PANEL FROM THE LYN PANEL TO SEE IT HERE.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    windows.chunked(2).forEach { rowWins ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowWins.forEach { win ->
                                val panel = DesktopPanels.clean(win.panel) ?: return@forEach
                                val shape = RoundedCornerShape(16.dp)
                                val isFirst = windows.firstOrNull()?.panel == panel
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (isFirst) Modifier.focusRequester(firstFocus) else Modifier)
                                        .navFocus(shape)
                                        .clip(shape)
                                        .background(
                                            if (panel == focusedPanel) {
                                                palette.accentCoral.copy(alpha = 0.18f)
                                            } else {
                                                palette.surfaceSecondary.copy(alpha = 0.16f)
                                            },
                                        )
                                        .navClickable(onClickLabel = "Open ${DesktopPanels.label(panel)}") { onOpen(panel) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.accentCoral.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = DesktopPanels.label(panel).take(1),
                                            color = palette.accentAmber,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DesktopPanels.label(panel),
                                            color = palette.textOnDark,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.8.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = when {
                                                win.minimized -> "MINIMIZED"
                                                win.maximized -> "MAXIMIZED"
                                                panel == focusedPanel -> "FOCUSED"
                                                else -> "OPEN"
                                            },
                                            color = palette.mutedText,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp,
                                            letterSpacing = 0.7.sp,
                                        )
                                    }
                                    val closeShape = RoundedCornerShape(999.dp)
                                    Box(
                                        modifier = Modifier
                                            .navFocus(closeShape)
                                            .clip(closeShape)
                                            .background(palette.surfaceSecondary.copy(alpha = 0.24f))
                                            .navClickable(onClickLabel = "Close ${DesktopPanels.label(panel)}") { onClose(panel) }
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                    ) {
                                        CloseGlyph(tint = palette.textOnDark, iconSize = 9.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = "TAP A CARD TO FOCUS OR RESTORE IT. TAP THE X TO CLOSE IT. BACK CLOSES THIS VIEW.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
                lineHeight = 12.sp,
            )
        }
    }
}

// ---- shared small parts ----

private const val APP_GRID_CELL_WIDTH_DP = 108f
private const val APP_GRID_CELL_HEIGHT_DP = 108f
private const val APP_GRID_MAX_COLS = 8
private const val SEARCH_MAX_APPS = 24
private const val SEARCH_MAX_SECTIONS = 8

/** Text field value: no control characters, length limited. Spaces stay, so two words can be typed. */
private fun searchInput(raw: String): String =
    raw.filterNot { it.isISOControl() }.take(DesktopSearch.MAX_QUERY)

@Composable
private fun DesktopCloseChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .navClickable(onClickLabel = "Close") { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CloseGlyph(tint = palette.textOnDark, iconSize = 10.dp)
        Text(
            text = "CLOSE",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
    }
}

/** Search pill. Inactive it is one button. Active it holds the text field. */
@Composable
private fun DesktopSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    active: Boolean,
    onActivate: () -> Unit,
    focusRequester: FocusRequester,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .then(
                if (active) {
                    Modifier
                } else {
                    Modifier
                        .focusRequester(focusRequester)
                        .navFocus(shape)
                        .navClickable(
                            onClickLabel = placeholder.lowercase().replaceFirstChar { it.uppercase() },
                        ) { onActivate() }
                },
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchGlyph(tint = palette.accentAmber, iconSize = 13.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (active) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            } else {
                Text(
                    text = value.ifEmpty { placeholder },
                    color = if (value.isEmpty()) palette.mutedText else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active && value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .navClickable(onClickLabel = "Clear search") { onValueChange("") }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "CLEAR",
                    color = palette.accentCoral,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                )
            }
        }
    }
}

// ---- full-screen app grid ----

/** Full-screen app grid over the desktop: pages, a search field and a page count. */
@Composable
private fun DesktopAppGrid(
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    val searchFocus = remember { FocusRequester() }
    val pillFocus = remember { FocusRequester() }
    val tokens = remember(query) { DesktopSearch.tokens(query) }
    val filtered = remember(apps, tokens) {
        if (tokens.isEmpty()) apps else apps.filter { DesktopSearch.matches(it.label, tokens) }
    }
    val closeSearch: () -> Unit = {
        if (searchActive) {
            searchActive = false
            keyboard?.hide()
        }
    }
    LaunchedEffect(query) { page = 0 }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { pillFocus.requestFocus() }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                ) {
                    closeSearch()
                    onDismiss()
                    true
                } else {
                    false
                }
            }
            .glass(palette.surfaceContrast, RoundedCornerShape(24.dp), elevation = 20.dp)
            .padding(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "APPS",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.4.sp,
                )
                Box(modifier = Modifier.weight(1f)) {
                    DesktopSearchField(
                        value = query,
                        onValueChange = { query = searchInput(it) },
                        active = searchActive,
                        onActivate = { searchActive = true },
                        focusRequester = if (searchActive) searchFocus else pillFocus,
                        placeholder = "SEARCH APPS",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    text = "${filtered.size} APPS",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                DesktopCloseChip(onClick = {
                    closeSearch()
                    onDismiss()
                })
            }
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val cols = (maxWidth / APP_GRID_CELL_WIDTH_DP.dp).toInt().coerceIn(3, APP_GRID_MAX_COLS)
                val rows = (maxHeight / APP_GRID_CELL_HEIGHT_DP.dp).toInt().coerceAtLeast(1)
                val pageSize = (cols * rows).coerceAtLeast(1)
                val pageCount = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                val current = page.coerceIn(0, pageCount - 1)
                val pageApps = filtered.drop(current * pageSize).take(pageSize)
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "NO APPS MATCH \"${query.trim().uppercase()}\"",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        pageApps.chunked(cols).forEach { rowApps ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                rowApps.forEach { app ->
                                    key(appKey(app)) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        ) {
                                            DesktopTile(
                                                app = app,
                                                folder = null,
                                                onClick = {
                                                    closeSearch()
                                                    onLaunch(app)
                                                },
                                                onLongClick = {},
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                // Page chips sit in the bottom row, so the grid height stays stable.
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    DesktopTextChip(
                        label = "PREV",
                        enabled = current > 0,
                        onClick = { page = (current - 1).coerceAtLeast(0) },
                    )
                    Text(
                        text = "PAGE ${current + 1} / $pageCount",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    DesktopTextChip(
                        label = "NEXT",
                        enabled = current < pageCount - 1,
                        onClick = { page = (current + 1).coerceAtMost(pageCount - 1) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "TAP SEARCH TO TYPE. USE PREV AND NEXT FOR MORE PAGES. ESC OR BACK CLOSES.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
internal fun DesktopTextChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = if (enabled) 0.24f else 0.10f))
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (enabled) palette.textOnDark else palette.mutedText.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.7.sp,
        )
    }
}

// ---- center search overlay ----

private sealed interface SearchHit {
    data class AppHit(val app: AppEntry) : SearchHit
    data class SectionHit(val id: String, val label: String) : SearchHit
}

/**
 * Center search for apps and CONFIG settings, opened by Ctrl+Space or the SEARCH key.
 * Keys: type to filter, Up and Down choose, Enter, Confirm or D-pad center opens, Esc or Back closes.
 * The overlay sets [ControllerBridge.desktopSearchKeys], so the shell lets it take the keys.
 */
@Composable
private fun DesktopSearchOverlay(
    apps: List<AppEntry>,
    recentKeys: List<String> = emptyList(),
    onLaunch: (AppEntry) -> Unit,
    onOpenSection: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val feedback = LocalLynFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val mappings = LocalKeyMappings.current
    val iconShape = rememberIconShape()
    val fieldFocus = remember { FocusRequester() }
    val rootFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableIntStateOf(0) }
    val tokens = remember(query) { DesktopSearch.tokens(query) }
    val recentKeySet = remember(recentKeys) { recentKeys.toHashSet() }
    val hits = remember(apps, tokens) {
        if (tokens.isEmpty()) {
            emptyList()
        } else {
            val appHits = apps
                .filter { DesktopSearch.matches(it.label, tokens) }
                .take(SEARCH_MAX_APPS)
                .map { SearchHit.AppHit(it) }
            val sectionHits = configSearchSections(query)
                .take(SEARCH_MAX_SECTIONS)
                .map { (id, label) -> SearchHit.SectionHit(id, label) }
            appHits + sectionHits
        }
    }
    val current = selected.coerceIn(0, (hits.lastIndex).coerceAtLeast(0))
    LaunchedEffect(hits.size) { selected = 0 }
    LaunchedEffect(current, hits.size) {
        if (hits.isNotEmpty()) {
            runCatching {
                if (effects.reducedMotion || effects.performance) {
                    listState.scrollToItem(current)
                } else {
                    listState.animateScrollToItem(current)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        runCatching { rootFocus.requestFocus() }
        withFrameNanos { }
        runCatching { fieldFocus.requestFocus() }
        keyboard?.show()
    }
    val activate: (SearchHit) -> Unit = { hit ->
        feedback?.mediaButton()
        keyboard?.hide()
        when (hit) {
            is SearchHit.AppHit -> onLaunch(hit.app)
            is SearchHit.SectionHit -> onOpenSection(hit.id)
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
                .fillMaxWidth(0.68f)
                .widthIn(max = 620.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 24.dp)
                .padding(14.dp)
                .focusRequester(rootFocus)
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    val code = native.keyCode
                    val action = mappings.actionFor(code)
                    val down = event.type == KeyEventType.KeyDown
                    val repeat = native.repeatCount
                    when {
                        code == android.view.KeyEvent.KEYCODE_ESCAPE ||
                            action == ControlActions.BACK -> {
                            if (down && repeat == 0) onDismiss()
                            true
                        }
                        action == ControlActions.CONFIRM ||
                            code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                            code == android.view.KeyEvent.KEYCODE_ENTER ||
                            code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (down && repeat == 0) {
                                hits.getOrNull(current)?.let { activate(it) }
                            }
                            true
                        }
                        action == ControlActions.MOVE_UP ||
                            code == android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            if (down && hits.isNotEmpty()) {
                                selected = (current - 1 + hits.size) % hits.size
                            }
                            true
                        }
                        action == ControlActions.MOVE_DOWN ||
                            code == android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (down && hits.isNotEmpty()) {
                                selected = (current + 1) % hits.size
                            }
                            true
                        }
                        else -> false
                    }
                }
                .focusable()
                .pointerInput(Unit) {
                    // Keeps taps on the panel away from the scrim behind it.
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent()
                    }
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SearchGlyph(tint = palette.accentAmber, iconSize = 16.dp)
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "SEARCH APPS AND SETTINGS",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = {
                            query = searchInput(it)
                            selected = 0
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        ),
                        cursorBrush = SolidColor(palette.accentAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fieldFocus),
                    )
                }
                Text(
                    text = "${hits.size.toString().padStart(2, '0')} HITS",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.3f)),
            )
            when {
                tokens.isEmpty() -> Text(
                    text = "TYPE TO FIND APPS AND SETTINGS. UP AND DOWN CHOOSE. ENTER OR CONFIRM OPENS. ESC OR BACK CLOSES.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
                hits.isEmpty() -> Text(
                    text = "NO MATCH FOR \"${query.trim().uppercase()}\"",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 330.dp),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(hits) { index, hit ->
                        val isSelected = index == current
                        val title = when (hit) {
                            is SearchHit.AppHit -> hit.app.label
                            is SearchHit.SectionHit -> hit.label
                        }
                        val subtitle = when (hit) {
                            is SearchHit.AppHit -> if (appKey(hit.app) in recentKeySet) "RECENT APP" else "APP"
                            is SearchHit.SectionHit -> "SETTING"
                        }
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navFocus(shape)
                                .clip(shape)
                                .background(
                                    if (isSelected) palette.accentCoral.copy(alpha = 0.22f) else Color.Transparent,
                                )
                                .navClickable(onClickLabel = "Open $title") { activate(hit) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            val icon = if (hit is SearchHit.AppHit) rememberAppIcon(hit.app) else null
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(if (icon != null) iconShape else RoundedCornerShape(8.dp))
                                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(iconShape),
                                    )
                                } else {
                                    ControlsGlyph(
                                        tint = if (isSelected) palette.accentAmber else palette.textOnDark,
                                        iconSize = 13.dp,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subtitle,
                                    color = palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.7.sp,
                                )
                            }
                            if (isSelected) {
                                Text(
                                    text = "ENTER",
                                    color = palette.accentAmber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.7.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---- desktop settings popup ----

/**
 * Quick desktop settings popup from the LYN dock button. Page 1 holds dock behavior, recents,
 * finder card and Ctrl shortcut keys. Page 2 holds dock look (border and opacity) and desktop
 * widget customization. ALL SETTINGS opens the full window.
 */
@Composable
private fun DesktopSettingsDialog(
    desktop: DesktopUiState,
    widgets: List<DesktopWidget>,
    cyberDesktopOn: Boolean,
    cyberAddonOn: Boolean,
    radialControllerLabel: String,
    viewModel: LauncherViewModel,
    onOpenAllSettings: () -> Unit,
    onAddWidget: () -> Unit,
    onWidgetEdit: () -> Unit,
    onWidgetLook: (String) -> Unit,
    onWidgetStyle: (String) -> Unit,
    onWidgetCyberStyle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    var keyCapture by remember { mutableStateOf<String?>(null) }
    var keyNote by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf(0) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 24.dp, blur = false)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DESKTOP SETTINGS",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "QUICK SETTINGS FROM THE LYN BUTTON",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp,
                    )
                }
                DesktopCloseChip(onClick = onDismiss)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DesktopSettingsChoiceChip(label = "GENERAL", selected = page == 0) { page = 0 }
                DesktopSettingsChoiceChip(label = "DOCK & WIDGETS", selected = page == 1) { page = 1 }
            }
            DesktopMenuDivider()
            key(page) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (page == 0) {
                DesktopSettingsSection("DOCK")
                DesktopSettingsToggle(
                    label = "HOME & RECENTS BUTTONS",
                    on = desktop.navButtons,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopNavButtons(on)
                }
                DesktopSettingsToggle(
                    label = "SHOW RECENTS IN DOCK",
                    on = desktop.showRecents,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopShowRecents(on)
                }
                DesktopSettingsChipLine(label = "RECENT DOCK ICONS") {
                    for (count in DesktopSettings.MIN_DOCK_RECENT_ICONS..DesktopSettings.MAX_DOCK_RECENT_ICONS) {
                        DesktopSettingsChoiceChip(
                            label = count.toString(),
                            selected = desktop.recentCount == count,
                        ) {
                            feedback?.toggle()
                            viewModel.setDesktopRecentCount(count)
                        }
                    }
                }
                val pileStyle = RecentPileStyles.clean(desktop.pileStyle)
                DesktopSettingsChipLine(label = "PILE STYLE") {
                    RecentPileStyles.ALL.forEach { id ->
                        DesktopSettingsChoiceChip(
                            label = RecentPileStyles.label(id),
                            selected = pileStyle == id,
                        ) {
                            feedback?.toggle()
                            viewModel.setDesktopPileStyle(id)
                        }
                    }
                }
                DesktopSettingsToggle(
                    label = "PILE ANIMATION",
                    on = desktop.pileAnimation,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopPileAnimation(on)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "CLEAR RECENTS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.7.sp,
                    )
                    DesktopSettingsChoiceChip(
                        label = "CLEAR RECENT APPS",
                        selected = false,
                        onClick = { viewModel.clearDesktopRecents() },
                    )
                }
                DesktopSettingsSection("APP FINDER CARD")
                DesktopSettingsToggle(
                    label = "APP FINDER CARD",
                    on = desktop.finder,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopFinder(on)
                }
                DesktopSettingsSection("SHORTCUTS  CTRL + KEY")
                DesktopSettingsKeyRow(
                    label = "RADIAL MENU",
                    keyCode = desktop.radialKey,
                    hint = if (cyberDesktopOn) {
                        "CONTROLLER: $radialControllerLabel"
                    } else {
                        "NEEDS CYBER GLASS ADD-ON"
                    },
                ) { keyCapture = "radial" }
                DesktopSettingsKeyRow(
                    label = "APP FINDER",
                    keyCode = desktop.finderKey,
                ) { keyCapture = "finder" }
                DesktopSettingsKeyRow(
                    label = "APPS GRID",
                    keyCode = desktop.appsKey,
                ) { keyCapture = "apps" }
                DesktopSettingsKeyRow(
                    label = "LYN PANEL",
                    keyCode = desktop.panelKey,
                ) { keyCapture = "panel" }
                DesktopSettingsKeyRow(
                    label = "CLEAR RECENTS",
                    keyCode = desktop.clearRecentsKey,
                ) { keyCapture = "clear_recents" }
                DesktopSettingsKeyRow(
                    label = "CLEAR ONE RECENT",
                    keyCode = desktop.clearOneRecentKey,
                ) { keyCapture = "clear_one_recent" }
                keyNote?.let { note ->
                    Text(
                        text = note,
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                    )
                }
                    } else {
                        DesktopSettingsSection("DOCK LOOK")
                        DesktopSettingsToggle(
                            label = "DOCK BORDER",
                            on = desktop.dockBorderEnabled,
                        ) { on ->
                            feedback?.toggle()
                            viewModel.setDesktopDockBorder(on)
                        }
                        if (desktop.dockBorderEnabled) {
                            DesktopSettingsSlider(
                                label = "BORDER OPACITY",
                                value = desktop.dockBorderOpacity,
                                range = 0.05f..1f,
                                format = { "${(it * 100).toInt()}%" },
                            ) { value -> viewModel.setDesktopDockBorderOpacity(value) }
                        }
                        Text(
                            text = "THE DOCK BAR BORDER WORKS LIKE THE WIDGET LOOK BORDER AND OPACITY.",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            lineHeight = 12.sp,
                        )
                        DesktopSettingsSection("DESKTOP WIDGETS")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DesktopSettingsChoiceChip(label = "ADD WIDGET", selected = false) { onAddWidget() }
                            if (widgets.isNotEmpty()) {
                                DesktopSettingsChoiceChip(label = "MOVE & RESIZE", selected = false) { onWidgetEdit() }
                            }
                        }
                        if (widgets.isEmpty()) {
                            Text(
                                text = "NO DESKTOP WIDGETS YET. TAP ADD WIDGET TO PLACE ONE, THEN CHANGE ITS LOOK HERE.",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                lineHeight = 12.sp,
                            )
                        } else {
                            widgets.forEach { widget ->
                                val cardShape = RoundedCornerShape(12.dp)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(cardShape)
                                        .background(palette.surfaceSecondary.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = BentoCardTypes.label(widget.type),
                                            color = palette.textOnDark,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.7.sp,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = if (widget.borderEnabled) {
                                                "BORDER ${(widget.borderOpacity.coerceIn(0f, 1f) * 100).toInt()}%"
                                            } else {
                                                "BORDER OFF"
                                            },
                                            color = palette.mutedText,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 7.sp,
                                            letterSpacing = 0.5.sp,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        DesktopSettingsChoiceChip(label = "LOOK", selected = false) {
                                            onWidgetLook(widget.id)
                                        }
                                        if (BentoCardTypes.hasVariants(widget.type) || CyberWidgets.isType(widget.type)) {
                                            DesktopSettingsChoiceChip(label = "STYLE", selected = false) {
                                                onWidgetStyle(widget.id)
                                            }
                                        }
                                        if (cyberAddonOn) {
                                            DesktopSettingsChoiceChip(label = "CYBER STYLE", selected = false) {
                                                onWidgetCyberStyle(widget.id)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DesktopMenuDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DesktopTextChip(label = "ALL SETTINGS", enabled = true, onClick = onOpenAllSettings)
                DesktopTextChip(label = "CLOSE", enabled = true, onClick = onDismiss)
            }
        }
    }
    keyCapture?.let { which ->
        val currentKey = when (which) {
            "apps" -> desktop.appsKey
            "panel" -> desktop.panelKey
            "radial" -> desktop.radialKey
            "clear_recents" -> desktop.clearRecentsKey
            "clear_one_recent" -> desktop.clearOneRecentKey
            else -> desktop.finderKey
        }
        val dialogTitle = when (which) {
            "apps" -> "APPS GRID KEY"
            "panel" -> "LYN PANEL KEY"
            "radial" -> "RADIAL MENU KEY"
            "clear_recents" -> "CLEAR RECENTS KEY"
            "clear_one_recent" -> "CLEAR ONE RECENT KEY"
            else -> "APP FINDER KEY"
        }
        ShortcutKeyCaptureDialog(
            title = dialogTitle,
            currentLabel = KeyNames.label(currentKey),
            onDismiss = { keyCapture = null },
            onCapture = { keyCode ->
                keyNote = when (which) {
                    "apps" -> viewModel.setDesktopAppsKey(keyCode)
                    "panel" -> viewModel.setDesktopPanelKey(keyCode)
                    "radial" -> viewModel.setDesktopRadialKey(keyCode)
                    "clear_recents" -> viewModel.setDesktopClearRecentsKey(keyCode)
                    "clear_one_recent" -> viewModel.setDesktopClearOneRecentKey(keyCode)
                    else -> viewModel.setDesktopFinderKey(keyCode)
                }
                keyCapture = null
            },
        )
    }
}

@Composable
private fun DesktopSettingsSection(title: String) {
    val palette = LocalLynPalette.current
    Text(
        text = title,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun DesktopSettingsToggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DesktopSettingsChoiceChip(label = "ON", selected = on) { onChange(true) }
            DesktopSettingsChoiceChip(label = "OFF", selected = !on) { onChange(false) }
        }
    }
}

@Composable
private fun DesktopSettingsChipLine(label: String, chips: @Composable () -> Unit) {
    val palette = LocalLynPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            chips()
        }
    }
}

@Composable
private fun DesktopSettingsChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(
                if (selected) palette.accentCoral.copy(alpha = 0.24f) else palette.surfaceSecondary.copy(alpha = 0.16f),
            )
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = if (selected) palette.accentAmber else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
    }
}

@Composable
private fun DesktopSettingsSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
        )
        Text(
            text = format(local),
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
    }
    Slider(
        value = local,
        onValueChange = { local = it.coerceIn(range.start, range.endInclusive) },
        onValueChangeFinished = { onCommit(local) },
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = palette.accentCoral,
            activeTrackColor = palette.accentCoral,
            inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(12.dp)),
    )
}

@Composable
private fun DesktopSettingsKeyRow(
    label: String,
    keyCode: Int,
    hint: String? = null,
    onChange: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp,
            )
            hint?.let {
                Text(
                    text = it,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.5.sp,
                )
            }
        }
        Text(
            text = "CTRL+" + KeyNames.label(keyCode),
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        DesktopTextChip(label = "CHANGE", enabled = true, onClick = onChange)
    }
}

// ---- quick controls ----

private const val RADIAL_BRIGHTNESS_STEP = 26
private const val RADIAL_BRIGHTNESS_LOW = 16

/**
 * Quick-controls panel from the dock panel. States are real reads from Android.
 * Volume changes directly. Wi-Fi, Bluetooth and brightness open the Android panels, because a
 * normal app cannot toggle them. Media uses the active session and the picked music app.
 */
@Composable
private fun DesktopQuickControls(
    musicState: NowPlayingState,
    media: MediaUiState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val context = LocalContext.current
    val feedback = LocalLynFeedback.current
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var panel by remember { mutableStateOf(readPanelState(context)) }
    var bluetooth by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        while (isActive) {
            panel = readPanelState(context)
            bluetooth = readBluetoothEnabled()
            delay(2_000L)
        }
    }
    val changeVolume: (Int) -> Unit = { step ->
        val manager = audio
        if (manager != null) {
            val max = runCatching { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            if (max > 0) {
                val now = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
                runCatching {
                    manager.setStreamVolume(AudioManager.STREAM_MUSIC, (now + step).coerceIn(0, max), 0)
                }
                panel = readPanelState(context)
            }
        }
    }
    val wifiLabel = when (panel.wifi) {
        true -> "ON"
        false -> "OFF"
        else -> "--"
    }
    val bluetoothLabel = when (bluetooth) {
        true -> "ON"
        false -> "OFF"
        else -> "--"
    }
    Column(
        modifier = modifier
            .width(380.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(20.dp), elevation = 20.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "QUICK CONTROLS",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
            )
            DesktopCloseChip(onClick = onDismiss)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTile(
                label = "WI-FI",
                value = wifiLabel,
                active = panel.wifi == true,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        openSystemScreen(context, Settings.Panel.ACTION_WIFI)
                    } else {
                        openSystemScreen(context, Settings.ACTION_WIFI_SETTINGS)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                label = "BLUETOOTH",
                value = bluetoothLabel,
                active = bluetooth == true,
                onClick = { openSystemScreen(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTile(
                label = "BRIGHTNESS",
                value = panel.brightnessPercent?.let { "$it%" } ?: "OPEN",
                active = false,
                onClick = { openSystemScreen(context, Settings.ACTION_DISPLAY_SETTINGS) },
                modifier = Modifier.weight(1f),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "VOLUME",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StepChip(label = "-", onClickLabel = "Lower volume") { changeVolume(-1) }
                    Text(
                        text = panel.volumePercent?.let { "$it%" } ?: "--",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    StepChip(label = "+", onClickLabel = "Raise volume") { changeVolume(1) }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "MEDIA",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
            )
            Text(
                text = musicState.title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = musicState.artist,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MediaControlChip(
                    onClickLabel = "Previous track",
                    onClick = {
                        feedback?.mediaButton()
                        onPrev()
                    },
                ) { tint -> PrevGlyph(tint = tint, iconSize = 12.dp) }
                MediaControlChip(
                    onClickLabel = if (musicState.isPlaying) "Pause" else "Play",
                    onClick = {
                        feedback?.mediaButton()
                        onTogglePlay()
                    },
                ) { tint -> PlayPauseGlyph(playing = musicState.isPlaying, tint = tint, iconSize = 12.dp) }
                MediaControlChip(
                    onClickLabel = "Next track",
                    onClick = {
                        feedback?.mediaButton()
                        onNext()
                    },
                ) { tint -> NextGlyph(tint = tint, iconSize = 12.dp) }
                Text(
                    text = if (musicState.isPlaying) "PLAYING" else "PAUSED",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                )
            }
            if (!musicState.hasSession) {
                Text(
                    text = if (media.hasAccess) {
                        "NO ACTIVE SESSION. PLAY USES YOUR PICKED MUSIC APP OR THE ANDROID MEDIA KEYS."
                    } else {
                        "NO MEDIA ACCESS. PLAY USES YOUR PICKED MUSIC APP OR THE ANDROID MEDIA KEYS."
                    },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                )
            }
        }
        Text(
            text = "STATES COME FROM ANDROID. VOLUME CHANGES DIRECTLY. WI-FI, BLUETOOTH AND BRIGHTNESS OPEN THE ANDROID PANELS, BECAUSE A NORMAL APP CANNOT TOGGLE THEM.",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            lineHeight = 11.sp,
        )
    }
}

@Composable
private fun QuickTile(
    label: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .navFocus(shape)
            .clip(shape)
            .background(
                if (active) palette.accentCoral.copy(alpha = 0.22f) else palette.surfaceSecondary.copy(alpha = 0.14f),
            )
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (active) palette.accentAmber else palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun StepChip(label: String, onClickLabel: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.24f))
            .navClickable(onClickLabel = onClickLabel) { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun MediaControlChip(
    onClickLabel: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.24f))
            .navClickable(onClickLabel = onClickLabel) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(palette.textOnDark)
    }
}

// ---- desktop windows ----

private const val SNAP_EDGE = 0.018f

private enum class SnapHint { LEFT, RIGHT, TOP }

// Snap helpers for Cyber Glass desktop widgets: 0.02 grid steps and the left, middle and right edges.
private fun snapCyberAxis(value: Float, size: Float): Float {
    val max = (1f - size).coerceAtLeast(0f)
    val edges = listOf(0f, 0.5f - size / 2f, 1f - size).filter { it in 0f..max }
    edges.firstOrNull { abs(value - it) <= 0.02f }?.let { return it }
    return (((value / 0.02f).roundToInt() * 0.02f).coerceIn(0f, max))
}

private fun snapCyberSize(value: Float, min: Float, max: Float): Float =
    ((value / 0.02f).roundToInt() * 0.02f).coerceIn(min.coerceAtMost(max), max.coerceAtLeast(min))

private fun panelTab(panel: String): LynTab? = when (DesktopPanels.clean(panel)) {
    DesktopPanels.SETTINGS -> LynTab.CONFIG
    DesktopPanels.MEDIA -> LynTab.MEDIA
    DesktopPanels.WIDGETS -> LynTab.HOME
    DesktopPanels.GAMES -> LynTab.GAME
    else -> null
}

/**
 * Window layer over the desktop grid. Each window is positioned with graphicsLayer translation and
 * scale, so a drag or a snap does not relayout the desktop. A snap preview shows the edge target.
 */
@Composable
private fun DesktopWindowLayer(
    windows: List<DesktopWindow>,
    panelContent: @Composable (LynTab) -> Unit,
    focusedPanel: String?,
    snapHint: SnapHint?,
    dragging: Boolean,
    focusRequesters: Map<String, FocusRequester>,
    onFocusWindow: (String) -> Unit,
    onWindowDragStart: (String) -> Unit,
    onWindowDrag: (String, Float, Float) -> Unit,
    onWindowDragEnd: (String) -> Unit,
    onWindowResize: (String, Float, Float) -> Unit,
    onWindowResizeEnd: () -> Unit,
    onWindowMinimize: (String) -> Unit,
    onWindowMaximize: (String) -> Unit,
    onWindowClose: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val dockDropPx = with(density) { 34.dp.toPx() }
        if (snapHint != null && dragging) {
            var px = 0f
            var py = 0f
            var pw = 1f
            var ph = 1f
            when (snapHint) {
                SnapHint.LEFT -> {
                    px = 0f
                    py = 0f
                    pw = 0.5f
                    ph = 1f
                }
                SnapHint.RIGHT -> {
                    px = 0.5f
                    py = 0f
                    pw = 0.5f
                    ph = 1f
                }
                SnapHint.TOP -> {
                    px = 0f
                    py = 0f
                    pw = 1f
                    ph = 1f
                }
            }
            val previewShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .size(
                        width = with(density) { (pw * widthPx).toDp() },
                        height = with(density) { (ph * heightPx).toDp() },
                    )
                    .graphicsLayer {
                        translationX = px * widthPx
                        translationY = py * heightPx
                    }
                    .clip(previewShape)
                    .background(palette.accentAmber.copy(alpha = 0.14f))
                    .border(1.5.dp, palette.accentAmber.copy(alpha = 0.6f), previewShape),
            )
        }
        windows.forEach { win ->
            val panel = DesktopPanels.clean(win.panel) ?: return@forEach
            val tab = panelTab(panel) ?: return@forEach
            key(panel) {
                DesktopWindowFrame(
                    window = win,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    dockDropPx = dockDropPx,
                    focused = panel == focusedPanel,
                    focusRequester = focusRequesters[panel],
                    onFocus = { onFocusWindow(panel) },
                    onDragStart = { onWindowDragStart(panel) },
                    onDrag = { dragX, dragY -> onWindowDrag(panel, dragX / widthPx, dragY / heightPx) },
                    onDragEnd = { onWindowDragEnd(panel) },
                    onResize = { deltaW, deltaH -> onWindowResize(panel, deltaW / widthPx, deltaH / heightPx) },
                    onResizeEnd = onWindowResizeEnd,
                    onMinimize = { onWindowMinimize(panel) },
                    onMaximize = { onWindowMaximize(panel) },
                    onClose = { onWindowClose(panel) },
                    content = { panelContent(tab) },
                )
            }
        }
    }
}

/**
 * One window. The title bar drags the window, the bottom-right grip resizes it. Minimize fades and
 * shrinks the window toward the dock, and restore grows it back to the saved bounds.
 * Panels are LYN's own screens. Other apps' windows cannot be controlled by a normal app.
 */
@Composable
private fun DesktopWindowFrame(
    window: DesktopWindow,
    widthPx: Float,
    heightPx: Float,
    dockDropPx: Float,
    focused: Boolean,
    focusRequester: FocusRequester?,
    onFocus: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onResize: (Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val density = LocalDensity.current
    val feedback = LocalLynFeedback.current
    val scope = rememberCoroutineScope()
    // Reduced motion and performance levels skip the enter and minimize motion.
    val noMotion = effects.reducedMotion || effects.performance
    val appear = remember { Animatable(if (noMotion) 1f else 0f) }
    val vanish = remember { Animatable(0f) }
    var minimizing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            runCatching {
                appear.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
            }
            if (appear.value < 1f) runCatching { appear.snapTo(1f) }
        }
    }
    val bx = if (window.maximized) 0f else window.x
    val by = if (window.maximized) 0f else window.y
    val bw = if (window.maximized) 1f else window.w
    val bh = if (window.maximized) 1f else window.h
    val frameW = with(density) { (bw * widthPx).toDp() }
    val frameH = with(density) { (bh * heightPx).toDp() }
    // Dock point below the window layer, in layer pixels.
    val dockDx = widthPx / 2f - (bx + bw / 2f) * widthPx
    val dockDy = (heightPx + dockDropPx) - (by + bh / 2f) * heightPx
    // t = 0 at the saved bounds, 1 at the dock.
    val t = if (vanish.value > 0f) vanish.value else (1f - appear.value)
    val startMinimize: () -> Unit = {
        if (!minimizing) {
            minimizing = true
            feedback?.dockTap()
            if (noMotion) {
                onMinimize()
            } else {
                scope.launch {
                    runCatching { vanish.animateTo(1f, tween(durationMillis = 220)) }
                    onMinimize()
                }
            }
        }
    }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .size(frameW, frameH)
            .zIndex(window.z.toFloat() + if (minimizing) 2f else 0f)
            .graphicsLayer {
                translationX = bx * widthPx + dockDx * t
                translationY = by * heightPx + dockDy * t
                val scale = 1f - 0.92f * t
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.82f * t
            }
            .pointerInput(window.panel) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) onFocus()
                    }
                }
            }
            .clip(shape)
            .glass(palette.surfaceContrast, shape, elevation = 22.dp)
            .then(
                if (focused) {
                    Modifier.border(1.2.dp, palette.accentCoral.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.24f))
                    .then(
                        if (focusRequester != null) {
                            Modifier
                                .focusRequester(focusRequester)
                                .navFocus(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                .focusable()
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (window.maximized) {
                            Modifier
                        } else {
                            Modifier.pointerInput(window.panel) {
                                detectDragGestures(
                                    onDragStart = {
                                        onFocus()
                                        onDragStart()
                                    },
                                    onDrag = { change, delta ->
                                        change.consume()
                                        onDrag(delta.x, delta.y)
                                    },
                                    onDragEnd = { onDragEnd() },
                                    onDragCancel = { onDragEnd() },
                                )
                            }
                        },
                    )
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accentCoral.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = DesktopPanels.label(window.panel).take(1),
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    )
                }
                Text(
                    text = DesktopPanels.label(window.panel),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                WindowControl(label = "Minimize", onClick = startMinimize) { tint ->
                    MinimizeGlyph(tint = tint, iconSize = 12.dp)
                }
                WindowControl(
                    label = if (window.maximized) "Restore" else "Maximize",
                    onClick = {
                        feedback?.dockTap()
                        onMaximize()
                    },
                ) { tint ->
                    if (window.maximized) {
                        RestoreGlyph(tint = tint, iconSize = 12.dp)
                    } else {
                        MaximizeGlyph(tint = tint, iconSize = 12.dp)
                    }
                }
                WindowControl(
                    label = "Close",
                    onClick = {
                        feedback?.dockTap()
                        onClose()
                    },
                ) { tint -> CloseGlyph(tint = tint, iconSize = 11.dp) }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                // The panel sits on the window glass, so it skips a second blur pass.
                CompositionLocalProvider(LocalLynGlassDepth provides 1) {
                    content()
                }
            }
        }
        if (!window.maximized) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .zIndex(2f)
                    .navFocus(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.5f))
                    .pointerInput(window.panel) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, delta ->
                                change.consume()
                                onResize(delta.x, delta.y)
                            },
                            onDragEnd = { onResizeEnd() },
                            onDragCancel = { onResizeEnd() },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                ResizeGlyph(tint = palette.textOnDark, iconSize = 13.dp)
            }
        }
    }
}

@Composable
private fun WindowControl(
    label: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .size(24.dp)
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .navClickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content(palette.textOnDark)
    }
}

/** Minimized windows sit in a small glass tray above the dock. Tap one to restore it. */
@Composable
private fun DesktopMinimizedTray(
    windows: List<DesktopWindow>,
    onRestore: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 14.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "MINIMIZED",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        windows.forEach { win ->
            val panel = DesktopPanels.clean(win.panel) ?: return@forEach
            val shape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .navFocus(shape)
                    .clip(shape)
                    .background(palette.surfaceSecondary.copy(alpha = 0.24f))
                    .navClickable(onClickLabel = "Restore ${DesktopPanels.label(panel)}") { onRestore(panel) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = DesktopPanels.label(panel).take(1),
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
                Text(
                    text = DesktopPanels.label(panel),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}
