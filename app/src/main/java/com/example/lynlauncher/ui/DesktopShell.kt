package com.example.lynlauncher.ui

import android.bluetooth.BluetoothAdapter
import android.Manifest
import android.content.Context
import android.content.res.Configuration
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
import androidx.compose.ui.platform.LocalConfiguration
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
/** Transient desktop UI state, grouped so callbacks capture one holder instead of many states. */
internal class DesktopChromeState {
    var menuOpen by mutableStateOf(false)
    var quickOpen by mutableStateOf(false)
    var appGridOpen by mutableStateOf(false)
    var searchOpen by mutableStateOf(false)
    var openFolderId by mutableStateOf<String?>(null)
    var dockOption by mutableStateOf<DockOption?>(null)
    var itemOption by mutableStateOf<DesktopItem?>(null)
    var refocusTick by mutableIntStateOf(0)
    var finderOpen by mutableStateOf(false)
    var openDockFolder by mutableStateOf<String?>(null)
    var dockFolderOption by mutableStateOf<String?>(null)
    var dockDropTarget by mutableStateOf<String?>(null)
    var dockPicker by mutableStateOf<DockPicker?>(null)
    var pileOpen by mutableStateOf(false)
    var pileHoverPile by mutableStateOf(false)
    var pileHoverFan by mutableStateOf(false)
    var pileHoverArmed by mutableStateOf(false)
    var pileBounds by mutableStateOf(Rect.Zero)
    var windowOverviewOpen by mutableStateOf(false)
    var gridMenuOpen by mutableStateOf(false)
    var gridMenuNote by mutableStateOf<String?>(null)
    var folderDraft by mutableStateOf<FolderDraft?>(null)
    var folderAddAnchor by mutableStateOf<String?>(null)
    var widgetEdit by mutableStateOf(false)
    var widgetAddOpen by mutableStateOf(false)
    var radialOpen by mutableStateOf(false)
    var widgetOptions by mutableStateOf<String?>(null)
    var widgetLook by mutableStateOf<String?>(null)
    var widgetPick by mutableStateOf<String?>(null)
    var widgetStyle by mutableStateOf<String?>(null)
    var widgetCyberStyle by mutableStateOf<String?>(null)
    var widgetNote by mutableStateOf<String?>(null)
    var widgetControls by mutableStateOf<String?>(null)
    var navPrompt by mutableStateOf(false)
    var settingsOpen by mutableStateOf(false)
    var wallpaperOpen by mutableStateOf(false)
    var finderDropCell by mutableStateOf<Pair<Int, Int>?>(null)
    val dragState = FinderDragState()
    val dragSpace = DesktopDragSpace()
    val undoStore = DesktopUndoStore()
    val selectionStore = DesktopSelectionStore()
}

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
    val feedback = LocalLynFeedback.current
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

    val ui = remember { DesktopChromeState() }
    with(ui) {
    LaunchedEffect(state.decorEditMode) {
        if (state.decorEditMode) widgetEdit = false
    }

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
        snapHint = moved?.let { windowSnapHint(it) }
    }
    val finishMove: (String) -> Unit = { panel ->
        val hint = snapHint
        snapHint = null
        dragPanel = null
        commitWindows(
            localWindows.map { w ->
                if (w.panel == panel && hint != null) snapWindow(w, hint) else w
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
    // One step of UNDO for desktop layout edits: grid, widgets and folders.
    val recordUndo: (String) -> Unit = { label ->
        undoStore.push(label, gridItems, desktop.widgets, state.folders, desktop.dockPins, desktop.dockFolders)
    }
    LaunchedEffect(openFolderId, folders) {
        if (openFolderId != null && folders.none { it.id == openFolderId }) openFolderId = null
    }
    LaunchedEffect(desktop.widgets.isEmpty()) {
        if (desktop.widgets.isEmpty() && widgetEdit) widgetEdit = false
    }
    LaunchedEffect(widgetEdit) {
        if (widgetEdit && selectionStore.active) selectionStore.clear()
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
            wallpaperOpen = false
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
                    wallpaperOpen = false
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
                wallpaperOpen = false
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
                state.decorEditMode -> {
                    launcherViewModel.setDecorEditMode(false)
                    refocusDesktop()
                    true
                }
                radialOpen -> {
                    radialOpen = false
                    refocusDesktop()
                    true
                }
                selectionStore.active -> {
                    selectionStore.clear()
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
    // Drops a grid item on a cell: joins a folder, swaps icons, or moves to a free cell.
    val moveGridItem: (DesktopItem, Int, Int) -> Unit = dropGrid@{ from, targetCol, targetRow ->
        if (desktop.layoutLocked) return@dropGrid
        val current = liveItems.toMutableList()
        val fromIndex = current.indexOfFirst { it.kind == from.kind && it.ref == from.ref }
        if (fromIndex < 0) return@dropGrid
        recordUndo("MOVE")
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
        recordUndo("ARRANGE")
        launcherViewModel.saveDesktopGrid(next)
        feedback?.dockTap()
        gridMenuNote = null
        gridMenuOpen = false
    }
    // Desktop widgets: add at a free spot, then move, resize, restyle or remove each one.
    val addWidget: (String) -> Boolean = addW@{ type ->
        val next = DesktopWidgets.added(desktop.widgets, type) ?: return@addW false
        recordUndo("ADD WIDGET")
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
            recordUndo("ADD WIDGET")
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
            recordUndo("ADD WIDGET")
            launcherViewModel.saveDesktopWidgets(next)
            feedback?.dockTap()
            true
        }
    }
    // TIDY WIDGETS: pack widgets in reading order on free grid spots without overlap.
    val tidyAllWidgets: () -> Unit = tidy@{
        if (desktop.widgets.isEmpty() || dragSpace.cols <= 0 || dragSpace.rows <= 0) return@tidy
        val next = tidyWidgets(desktop.widgets, dragSpace.cols, dragSpace.rows)
        if (next == desktop.widgets) return@tidy
        recordUndo("TIDY WIDGETS")
        launcherViewModel.saveDesktopWidgets(next)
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
        wallpaperOpen = false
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
        selectionStore.clear()
        navPrompt = false
        closePile()
        if (localWindows.any { it.open && !it.minimized }) {
            commitWindows(localWindows.map { w -> if (w.open && !w.minimized) w.copy(minimized = true) else w })
        }
        refocusDesktop()
    }
    // Native navigation: RECENTS uses the optional LYN desktop navigation accessibility service.
    val nativeRecents: () -> Unit = {
        feedback?.dockTap()
        if (!DesktopNavService.recents()) navPrompt = true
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
            DesktopSurface(
                ui = ui,
                state = state,
                apps = apps,
                liveItems = liveItems,
                gridItems = gridItems,
                appByKey = appByKey,
                folderById = folderById,
                appsByPackage = appsByPackage,
                musicState = musicState,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeek = onSeek,
                launch = launch,
                launcherViewModel = launcherViewModel,
                askAlarmPermission = askAlarmPermission,
                addToDockFolder = addToDockFolder,
                moveGridItem = moveGridItem,
                tidyAllWidgets = tidyAllWidgets,
                recordUndo = recordUndo,
                dockDropAnchorAt = dockDropAnchorAt,
                refocusDesktop = refocusDesktop,
            )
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
                desktop = desktop,
                onHome = dexHome,
                onRecents = nativeRecents,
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

        DesktopOverlaysHost(
            ui = ui,
            state = state,
            apps = apps,
            launcherViewModel = launcherViewModel,
            musicState = musicState,
            media = media,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            launch = launch,
            onAppLongPress = onAppLongPress,
            onOpenConfigSection = onOpenConfigSection,
            onOpenTab = onOpenTab,
            openPanel = openPanel,
            refocusDesktop = refocusDesktop,
            closePile = closePile,
            clearRecents = clearRecents,
            addToDockFolder = addToDockFolder,
            moveGridItem = moveGridItem,
            recordUndo = recordUndo,
            restoreWindow = restoreWindow,
            closeWindow = closeWindow,
            commitWindows = commitWindows,
            localWindows = localWindows,
            focusedPanel = focusedPanel,
        )

    }

    DesktopDialogsHost(
        ui = ui,
        state = state,
        apps = apps,
        appByKey = appByKey,
        folderById = folderById,
        pinnedKeys = pinnedKeys,
        liveItems = liveItems,
        launcherViewModel = launcherViewModel,
        launch = launch,
        onAppLongPress = onAppLongPress,
        toggleDockApp = toggleDockApp,
        removeRecent = removeRecent,
        addToDockFolder = addToDockFolder,
        recordUndo = recordUndo,
        arrangeGrid = arrangeGrid,
        tidyAllWidgets = tidyAllWidgets,
        addWidget = addWidget,
        addAppWidget = addAppWidget,
        addFolderWidget = addFolderWidget,
        changeWidget = changeWidget,
        refocusDesktop = refocusDesktop,
    )
    }
}

/** Overlays that float over the desktop surface: panel, search, app grid, finder, dock card and pile. */
@Composable
private fun BoxScope.DesktopOverlaysHost(
    ui: DesktopChromeState,
    state: LauncherUiState,
    apps: List<AppEntry>,
    launcherViewModel: LauncherViewModel,
    musicState: NowPlayingState,
    media: MediaUiState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    launch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onOpenConfigSection: (String) -> Unit,
    onOpenTab: (LynTab?) -> Unit,
    openPanel: (String) -> Unit,
    refocusDesktop: () -> Unit,
    closePile: () -> Unit,
    clearRecents: () -> Unit,
    addToDockFolder: (String, String) -> Boolean,
    moveGridItem: (DesktopItem, Int, Int) -> Unit,
    recordUndo: (String) -> Unit,
    restoreWindow: (String) -> Unit,
    closeWindow: (String) -> Unit,
    commitWindows: (List<DesktopWindow>) -> Unit,
    localWindows: List<DesktopWindow>,
    focusedPanel: String?,
) {
    val feedback = LocalLynFeedback.current
    val effects = LocalLynEffects.current
    val context = LocalContext.current
    val desktop = state.desktop
    val folders = state.folders
    val appByKey = remember(apps) { apps.associateBy { appKey(it) } }
    val folderById = remember(folders) { folders.associateBy { it.id } }
    val appsByPackage = remember(apps) { apps.groupBy { it.packageName } }
    val pinnedKeys = remember(desktop.dockPins, appByKey) {
        (desktop.dockPins ?: defaultDockPins(apps)).filter { it in appByKey }
    }
    val dockFolderApps = remember(desktop.dockFolders, appByKey) {
        desktop.dockFolders.mapNotNull { folder ->
            val apps = folder.apps.filter { it in appByKey }
            if (apps.isEmpty()) null else folder.anchor to apps
        }.toMap()
    }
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
    val shownRecentKeys = remember(recentKeys, desktop.showRecents, desktop.recentCount) {
        if (desktop.showRecents) recentKeys.take(desktop.recentCount) else emptyList()
    }
    val pileRecentKeys = remember(recentKeys, desktop.showRecents, desktop.recentCount) {
        if (desktop.showRecents) recentKeys.drop(desktop.recentCount) else emptyList()
    }
    val pileApps = remember(pileRecentKeys, appByKey) { pileRecentKeys.mapNotNull { appByKey[it] } }
    val gridItems = remember(desktop.grid, apps, folders, desktop.finder) {
        when {
            desktop.grid != null -> desktop.grid
            desktop.finder -> emptyList()
            else -> defaultDesktopGrid(apps, folders)
        }
    }
    val liveItems = remember(gridItems, appByKey, folderById) {
        gridItems.filter { item ->
            when (item.kind) {
                DesktopSettings.KIND_APP -> item.ref in appByKey
                DesktopSettings.KIND_FOLDER -> item.ref in folderById
                else -> false
            }
        }
    }
    val desktopKeys = remember(liveItems) { liveItems.mapTo(HashSet()) { desktopItemKey(it) } }
    val keyMappingsNow = LocalKeyMappings.current
    val finderShortcut = remember(desktop.finderKey) { "CTRL+" + KeyNames.label(desktop.finderKey) }
    val appsShortcut = remember(desktop.appsKey) { "CTRL+" + KeyNames.label(desktop.appsKey) }
    val clearRecentsShortcut = remember(desktop.clearRecentsKey) {
        "CTRL+" + KeyNames.label(desktop.clearRecentsKey)
    }
    val radialShortcut = remember(keyMappingsNow, desktop.radialKey) {
        "CTRL+" + KeyNames.label(desktop.radialKey) + " · " + KeyNames.label(keyMappingsNow.keyFor(ControlActions.RADIAL))
    }
    val pickWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.onWallpaperPicked(uri)
    }
    val nativeHome: () -> Unit = {
        feedback?.dockTap()
        if (DesktopExtras.homeIsSelf(context)) {
            onOpenTab(LynTab.HOME)
        } else {
            DesktopExtras.openHome(context)
        }
    }
    val dragSpace = ui.dragSpace
    val dragState = ui.dragState
    val folderAnchor = ui.openDockFolder
    val folderExtraKeys = folderAnchor?.let { dockFolderApps[it] }
    val dockFolderPopupAt: (Offset) -> String? = { point ->
        val open = folderAnchor != null && folderAnchor in pinnedKeys && folderAnchor in dockFolderApps
        if (open && dragSpace.dockFolderRect.contains(point)) folderAnchor else null
    }
    val dockDropAnchorAt: (Offset) -> String? = { point ->
        dockFolderPopupAt(point) ?: dragSpace.dockKeyAt(point)?.takeIf { it in pinnedKeys }
    }
    with(ui) {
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
            recordUndo("MOVE")
            launcherViewModel.saveDesktopGrid(current)
            feedback?.dockTap()
        }
    }
    // Grid drags that start on the dock folder popup backdrop reuse the finder drag ghost
    // and drop targets, so the open popup no longer blocks desktop grid drags.
    val gridDragStart: (Offset) -> Boolean = gridStart@{ rootPoint ->
        if (desktop.layoutLocked) return@gridStart false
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
                    recordUndo("MOVE")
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
                if (state.decorEditMode) {
                    launcherViewModel.setDecorEditMode(false)
                    widgetEdit = false
                } else {
                    widgetEdit = !widgetEdit
                }
                if (!widgetEdit) refocusDesktop()
            },
            widgetEdit = widgetEdit,
            layoutLocked = desktop.layoutLocked,
            onToggleLayoutLock = {
                menuOpen = false
                feedback?.toggle()
                launcherViewModel.setDesktopLayoutLock(!desktop.layoutLocked)
            },
            hasWidgets = desktop.widgets.isNotEmpty(),
            hasIcons = liveItems.isNotEmpty(),
            selectionMode = selectionStore.active,
            onSelectIcons = {
                menuOpen = false
                if (selectionStore.active) {
                    selectionStore.clear()
                } else {
                    if (widgetEdit) widgetEdit = false
                    if (state.decorEditMode) launcherViewModel.setDecorEditMode(false)
                    selectionStore.start()
                }
                refocusDesktop()
            },
            decorEditMode = state.decorEditMode,
            onEditDecor = {
                menuOpen = false
                widgetEdit = false
                launcherViewModel.setDecorEditMode(!state.decorEditMode)
                refocusDesktop()
            },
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
            onOpenWallpaper = {
                menuOpen = false
                settingsOpen = false
                wallpaperOpen = true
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

    if (wallpaperOpen) {
        DesktopWallpaperDialog(
            design = state.design,
            wallpaperPath = state.wallpaperPath,
            onPickImage = { pickWallpaper.launch(arrayOf("image/*")) },
            onSetStyle = launcherViewModel::setWallpaperStyle,
            onSetStrength = launcherViewModel::setWallpaperStrength,
            onSetBlur = launcherViewModel::setWallpaperBlur,
            onDismiss = {
                wallpaperOpen = false
                refocusDesktop()
            },
        )
    }

    if (appGridOpen) {
        DesktopAppGrid(
            apps = apps,
            folders = folders,
            appsByPackage = appsByPackage,
            gridColumns = desktop.gridColumns,
            desktopKeys = desktopKeys,
            onLaunch = { app ->
                appGridOpen = false
                launch(app)
            },
            onOpenFolder = { folder ->
                appGridOpen = false
                feedback?.folderOpen()
                openFolderId = folder.id
            },
            onAppOptions = { app ->
                appGridOpen = false
                onAppLongPress(app)
            },
            onEditFolder = { folder ->
                appGridOpen = false
                folderDraft = FolderDraft(folder.id, folder.title, folder.accentKey, folder.packages, false)
            },
            onAddToDesktop = { kind, ref ->
                if (liveItems.none { it.kind == kind && it.ref == ref }) {
                    placeFinderItem(FinderDragItem(kind, ref), 0, 0)
                }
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
            onCloseAll = {
                feedback?.toggle()
                commitWindows(localWindows.map { it.copy(open = false, minimized = false) })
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
}

/** The desktop surface: widgets, decorations, icon grid, selection tools and undo. */
@Composable
private fun BoxScope.DesktopSurface(
    ui: DesktopChromeState,
    state: LauncherUiState,
    apps: List<AppEntry>,
    liveItems: List<DesktopItem>,
    gridItems: List<DesktopItem>,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    appsByPackage: Map<String, List<AppEntry>>,
    musicState: NowPlayingState,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    launch: (AppEntry) -> Unit,
    launcherViewModel: LauncherViewModel,
    askAlarmPermission: () -> Unit,
    addToDockFolder: (String, String) -> Boolean,
    moveGridItem: (DesktopItem, Int, Int) -> Unit,
    tidyAllWidgets: () -> Unit,
    recordUndo: (String) -> Unit,
    dockDropAnchorAt: (Offset) -> String?,
    refocusDesktop: () -> Unit,
) {
    val feedback = LocalLynFeedback.current
    val desktop = state.desktop
    val folders = state.folders
    val decorOrientation = if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        "landscape"
    } else {
        "portrait"
    }
    val decorKey = "desktop:$decorOrientation"
    val decorItems = state.decorLayouts[decorKey].orEmpty()
    val finderShortcut = remember(desktop.finderKey) { "CTRL+" + KeyNames.label(desktop.finderKey) }
    val snapDesk = state.cyberGlass.desktopOn
    val moveSelected: (DesktopItem, Int, Int) -> Unit = moveSel@{ from, targetCol, targetRow ->
        if (desktop.layoutLocked) return@moveSel
        val next = moveGridSelection(
            items = liveItems,
            selectedKeys = ui.selectionStore.selected,
            from = from,
            targetCol = targetCol,
            targetRow = targetRow,
            cols = ui.dragSpace.cols,
            rows = ui.dragSpace.rows,
        ) ?: return@moveSel
        recordUndo("MOVE")
        launcherViewModel.saveDesktopGrid(next)
        feedback?.dockTap()
    }
    val removeSelected: () -> Unit = {
        if (ui.selectionStore.selected.isNotEmpty()) {
            recordUndo("REMOVE")
            launcherViewModel.saveDesktopGrid(
                liveItems.filterNot { desktopItemKey(it) in ui.selectionStore.selected },
            )
            feedback?.toggle()
            ui.selectionStore.clear()
        }
    }
    val moveWidget: (DesktopWidget, Float, Float) -> Unit = moveW@{ widget, nx, ny ->
        if (desktop.layoutLocked) return@moveW
        val dragSpace = ui.dragSpace
        val gridReady = dragSpace.gridRect.width > 0f && dragSpace.gridRect.height > 0f
        val x = when {
            gridReady -> snapWidgetGridAxis(nx, widget.w, dragSpace.cols)
            snapDesk -> snapCyberAxis(nx, widget.w)
            else -> nx
        }
        val y = when {
            gridReady -> snapWidgetGridAxis(ny, widget.h, dragSpace.rows)
            snapDesk -> snapCyberAxis(ny, widget.h)
            else -> ny
        }
        if (x == widget.x && y == widget.y) return@moveW
        val desired = widget.copy(x = x, y = y)
        val placed = moveWidgetWithoutOverlap(
            current = widget,
            desired = desired,
            widgets = desktop.widgets,
            cols = if (gridReady) dragSpace.cols else 0,
            rows = if (gridReady) dragSpace.rows else 0,
        )
        if (placed == widget) return@moveW
        recordUndo("MOVE WIDGET")
        launcherViewModel.saveDesktopWidgets(
            desktop.widgets.map { if (it.id == widget.id) placed else it },
        )
        feedback?.dockTap()
    }
    val resizeWidget: (DesktopWidget, Float, Float) -> Unit = resizeW@{ widget, nw, nh ->
        if (desktop.layoutLocked) return@resizeW
        val dragSpace = ui.dragSpace
        val gridReady = dragSpace.gridRect.width > 0f && dragSpace.gridRect.height > 0f
        val w = when {
            gridReady -> snapWidgetGridSize(nw, DesktopWidgets.MIN_W, 1f - widget.x, dragSpace.cols)
            snapDesk -> snapCyberSize(nw, DesktopWidgets.MIN_W, 1f - widget.x)
            else -> nw
        }
        val h = when {
            gridReady -> snapWidgetGridSize(nh, DesktopWidgets.MIN_H, 1f - widget.y, dragSpace.rows)
            snapDesk -> snapCyberSize(nh, DesktopWidgets.MIN_H, 1f - widget.y)
            else -> nh
        }
        if (w == widget.w && h == widget.h) return@resizeW
        val desired = widget.copy(w = w, h = h)
        val placed = resizeWidgetWithoutOverlap(widget, desired, desktop.widgets)
        if (placed == widget) return@resizeW
        recordUndo("RESIZE WIDGET")
        launcherViewModel.saveDesktopWidgets(
            desktop.widgets.map { if (it.id == widget.id) placed else it },
        )
        feedback?.dockTap()
    }
    with(ui) {
    // Empty-desktop right-click layer. It sits under the widgets and the icon grid, so
    // it never takes a tap or a hold away from a widget or an icon.
    DesktopBackdropMenu(
        onMenu = {
            gridMenuNote = null
            gridMenuOpen = true
        },
        modifier = Modifier
            .matchParentSize()
            .zIndex(-1f),
    )
    // Desktop widgets sit on the desktop surface. The icon grid has no full-area touch
    // handler, so widgets stay interactive under it and icons stay reachable above it.
    // On the Cyber desktop the widget layer sits above the grid, and decorations sit
    // above the widgets: wallpaper -> widgets -> decorations. In widget edit mode the
    // widget layer rises above the grid so drags, the corner grip and the OPTIONS chip
    // work anywhere. Windows, dock and overlays stay on top.
    if (desktop.widgets.isNotEmpty()) {
        DesktopWidgetLayer(
            widgets = desktop.widgets,
            editMode = widgetEdit,
            layoutLocked = desktop.layoutLocked,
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
                .zIndex(
                    when {
                        widgetEdit -> 2f
                        state.cyberGlass.desktopOn -> 1.5f
                        else -> 0f
                    },
                ),
        )
    }
    if (decorItems.isNotEmpty() && !state.decorEditMode) {
        // Locked decorations have no pointer input, so touches pass through to widgets.
        DecorDisplayLayer(
            items = decorItems,
            modifier = Modifier
                .matchParentSize()
                .zIndex(if (state.cyberGlass.desktopOn) 1.6f else 0.8f),
        )
    }
    DesktopGrid(
        items = liveItems,
        appByKey = appByKey,
        folderById = folderById,
        appsByPackage = appsByPackage,
        gridColumns = desktop.gridColumns,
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
            // After a rotation, a size change or a density change, fit icons and widgets.
            if (dragSpace.fitCols != cols || dragSpace.fitRows != rows) {
                dragSpace.fitCols = cols
                dragSpace.fitRows = rows
                val fittedGrid = fitGridToBounds(gridItems, cols, rows)
                val fittedWidgets = fitWidgetsToGrid(desktop.widgets, cols, rows)
                val gridChanged = fittedGrid != gridItems
                val widgetsChanged = fittedWidgets != desktop.widgets
                if (gridChanged || widgetsChanged) {
                    recordUndo("GRID FIT")
                    if (gridChanged) launcherViewModel.saveDesktopGrid(fittedGrid)
                    if (widgetsChanged) launcherViewModel.saveDesktopWidgets(fittedWidgets)
                }
            }
        },
        dropTarget = finderDropCell,
        dockKeyAt = dockDropAnchorAt,
        dockTarget = dockDropTarget,
        onDockTarget = { key -> dockDropTarget = key },
        onDockDrop = { from, anchor ->
            if (from.kind == DesktopSettings.KIND_APP && addToDockFolder(from.ref, anchor)) {
                recordUndo("MOVE")
                launcherViewModel.saveDesktopGrid(
                    liveItems.filterNot { it.kind == from.kind && it.ref == from.ref },
                )
            }
        },
        emptyHint = if (desktop.finder && liveItems.isEmpty()) {
            "DESKTOP IS EMPTY. OPEN THE FINDER ($finderShortcut) TO ADD ITEMS."
        } else {
            null
        },
        onDrop = { from, targetCol, targetRow -> moveGridItem(from, targetCol, targetRow) },
        selectionMode = selectionStore.active,
        selectedKeys = selectionStore.selected,
        onToggleSelect = { item ->
            selectionStore.toggle(desktopItemKey(item))
            feedback?.dockTap()
        },
        onMoveSelection = moveSelected,
        dragLocked = desktop.layoutLocked,
        showGridGuide = widgetEdit,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (selectionStore.active) 2f else 1f),
    )
    if (selectionStore.active) {
        DesktopSelectionBar(
            count = selectionStore.selected.size,
            total = liveItems.size,
            onSelectAll = {
                selectionStore.selectAll(liveItems.map { desktopItemKey(it) })
                feedback?.dockTap()
            },
            onSelectNone = { selectionStore.selectNone() },
            onRemove = removeSelected,
            onDone = {
                selectionStore.clear()
                refocusDesktop()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .zIndex(3f),
        )
    }
    if (widgetEdit) {
        DesktopWidgetEditBar(
            onTidy = tidyAllWidgets,
            onDone = {
                widgetEdit = false
                refocusDesktop()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .zIndex(3f),
        )
    }
    undoStore.snapshot?.let { snapshot ->
        DesktopUndoChip(
            label = snapshot.label,
            onUndo = {
                val saved = undoStore.take()
                if (saved != null) {
                    launcherViewModel.saveDesktopGrid(saved.grid)
                    launcherViewModel.saveDesktopWidgets(saved.widgets)
                    if (saved.folders != state.folders) launcherViewModel.saveFolders(saved.folders)
                    if (saved.dockPins != desktop.dockPins) launcherViewModel.saveDesktopDock(saved.dockPins)
                    if (saved.dockFolders != desktop.dockFolders) {
                        launcherViewModel.saveDesktopDockFolders(saved.dockFolders)
                    }
                    feedback?.toggle()
                }
            },
            onDismiss = { undoStore.dismiss() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .zIndex(3.5f),
        )
    }
    if (state.decorEditMode) {
        DecorEditorLayer(
            layoutKey = decorKey,
            label = "DESKTOP · ${decorOrientation.uppercase()}",
            items = decorItems,
            selectedId = state.decorSelectedId,
            viewModel = launcherViewModel,
            modifier = Modifier
                .matchParentSize()
                .zIndex(4f),
        )
    }
    }
}

/** Dialogs that belong to the desktop shell: folders, dock, grid menu and widgets. */
@Composable
private fun DesktopDialogsHost(
    ui: DesktopChromeState,
    state: LauncherUiState,
    apps: List<AppEntry>,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    pinnedKeys: List<String>,
    liveItems: List<DesktopItem>,
    launcherViewModel: LauncherViewModel,
    launch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    toggleDockApp: (AppEntry) -> Unit,
    removeRecent: (String) -> Unit,
    addToDockFolder: (String, String) -> Boolean,
    recordUndo: (String) -> Unit,
    arrangeGrid: (Boolean) -> Unit,
    tidyAllWidgets: () -> Unit,
    addWidget: (String) -> Boolean,
    addAppWidget: (AppEntry) -> Boolean,
    addFolderWidget: (FolderSpec) -> Boolean,
    changeWidget: (String, (DesktopWidget) -> DesktopWidget) -> Unit,
    refocusDesktop: () -> Unit,
) {
    val feedback = LocalLynFeedback.current
    val context = LocalContext.current
    val desktop = state.desktop
    val folders = state.folders
    val openFolder = ui.openFolderId?.let { folderById[it] }
    with(ui) {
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
                ?: "AUTO ARRANGE SORTS FOLDERS THEN APPS.",
            actions = buildList {
                if (liveItems.isNotEmpty()) {
                    add(
                        "SELECT ICONS" to {
                            gridMenuOpen = false
                            gridMenuNote = null
                            widgetEdit = false
                            selectionStore.start()
                        },
                    )
                }
                add("AUTO ARRANGE" to { arrangeGrid(true) })
                add("CLEAR EMPTY CELLS" to { arrangeGrid(false) })
                if (folders.size < 8) {
                    add(
                        "NEW FOLDER" to {
                            gridMenuOpen = false
                            gridMenuNote = null
                            folderDraft = newFolderDraft(folders)
                        },
                    )
                }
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
                    add(
                        "TIDY WIDGETS" to {
                            gridMenuOpen = false
                            gridMenuNote = null
                            tidyAllWidgets()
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
        recordUndo = recordUndo,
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
                    "TAP AN APP TO ADD OR REMOVE IT."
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
            if (folder != null) {
                actions.add("EDIT FOLDER" to {
                    itemOption = null
                    folderDraft = FolderDraft(folder.id, folder.title, folder.accentKey, folder.packages, false)
                })
            }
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
                recordUndo("REMOVE")
                launcherViewModel.saveDesktopGrid(
                    liveItems.filterNot { it.kind == item.kind && it.ref == item.ref },
                )
            })
            actions.add("SELECT ICONS" to {
                itemOption = null
                widgetEdit = false
                selectionStore.start(desktopItemKey(item))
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

    folderDraft?.let { draft ->
        DesktopFolderDialogs(
            draft = draft,
            folders = state.folders,
            apps = apps,
            items = liveItems,
            cols = dragSpace.cols,
            rows = dragSpace.rows,
            viewModel = launcherViewModel,
            onDismiss = { folderDraft = null },
            recordUndo = recordUndo,
        )
    }
    }
}

/**
 * Cyber Glass radial shortcut ring. Reads the live quick-control state while it is open and
 * closes itself through the callbacks before it opens another desktop overlay.
 */
@Composable
internal fun BoxScope.DesktopRadialOverlay(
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
internal fun DesktopDockDialogs(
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
                subtitle = "PICK AN APP TO ADD.",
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
internal fun DesktopWidgetDialogs(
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
    recordUndo: (String) -> Unit = {},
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
                        recordUndo("ADD WIDGET")
                        launcherViewModel.saveDesktopWidgets(next)
                        feedback?.dockTap()
                    }
                },
                onMoveResize = {
                    onWidgetEdit(true)
                    refocusDesktop()
                },
                onRemove = {
                    recordUndo("REMOVE WIDGET")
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
                backgroundOpacity = widget.backgroundOpacity,
                tint = widget.tint,
                onDismiss = { onWidgetLook(null) },
                onSave = { borderOn, opacity, radius, cardOpacity, tint ->
                    changeWidget(id) {
                        it.copy(
                            borderEnabled = borderOn,
                            borderOpacity = opacity,
                            cornerRadiusDp = radius,
                            backgroundOpacity = cardOpacity,
                            tint = tint,
                        )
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

internal data class DockOption(val key: String, val recent: Boolean)

internal data class DockPicker(val replaceKey: String?)

internal data class FinderDragItem(val kind: String, val ref: String)

/** Position and item of an app or folder dragged out of the finder card. */
internal class FinderDragState {
    var item by mutableStateOf<FinderDragItem?>(null)
    var pos by mutableStateOf(Offset.Zero)
}

/** Measured desktop root, grid and dock slots, so a drag can find its target cell or dock icon. */
internal class DesktopDragSpace {
    var rootOrigin: Offset = Offset.Zero
    var gridRect: Rect = Rect.Zero
    var cellW: Float = 1f
    var cellH: Float = 1f
    var cols: Int = 4
    var rows: Int = 1
    /** Last grid size that ran the fit pass, so later callbacks do not redo an undoable fit. */
    var fitCols: Int = -1
    var fitRows: Int = -1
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
internal fun nearestFreeCell(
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
internal fun defaultDockPins(apps: List<AppEntry>): List<String> {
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
internal fun defaultDesktopGrid(apps: List<AppEntry>, folders: List<FolderSpec>): List<DesktopItem> {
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

internal fun readWifiEnabled(context: Context): Boolean? = runCatching {
    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    wifi?.isWifiEnabled
}.getOrNull()

internal fun readBluetoothEnabled(): Boolean? = runCatching {
    @Suppress("DEPRECATION")
    BluetoothAdapter.getDefaultAdapter()?.isEnabled
}.getOrNull()

