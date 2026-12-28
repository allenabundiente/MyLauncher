package com.example.lynlauncher.ui

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.DesktopItem
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.theme.LocalLynCardOverrides
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Desktop Mode: a second layout over the wallpaper.
 * Top menu bar with the launcher menu and status readouts, an icon grid with drag, snap and
 * folders, and a floating glass dock with pinned apps, a divider and recent apps.
 * The wallpaper, palette, glass and effect level come from the normal launcher.
 * A normal app cannot move, close or resize other apps' windows, so Wi-Fi and Bluetooth items
 * open the Android panels. Recent apps are the apps that LYN launched, not Usage access data.
 */
@Composable
internal fun DesktopScreen(
    state: LauncherUiState,
    apps: List<AppEntry>,
    launcherViewModel: LauncherViewModel,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onOpenTab: (LynTab?) -> Unit,
    firstFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    val bridge = LocalControllerBridge.current
    val bridgeOwner = remember { Any() }
    val desktop = state.desktop
    val folders = state.folders
    val appByKey = remember(apps) { apps.associateBy { appKey(it) } }
    val folderById = remember(folders) { folders.associateBy { it.id } }

    var menuOpen by remember { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var dockOption by remember { mutableStateOf<DockOption?>(null) }
    var itemOption by remember { mutableStateOf<DesktopItem?>(null) }

    // Saved dock pins or defaults. Missing apps are left out.
    val pinnedKeys = remember(desktop.dockPins, appByKey) {
        (desktop.dockPins ?: defaultDockPins(apps)).filter { it in appByKey }
    }
    val recentKeys = remember(desktop.recents, appByKey) {
        desktop.recents.filter { it in appByKey }
    }
    val gridItems = remember(desktop.grid, apps, folders) {
        desktop.grid ?: defaultDesktopGrid(apps, folders)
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

    // BACK closes the launcher menu or the open folder first. The shell then leaves desktop mode.
    SideEffect {
        bridge.setBack(bridgeOwner) {
            when {
                menuOpen -> {
                    menuOpen = false
                    true
                }
                openFolderId != null -> {
                    openFolderId = null
                    true
                }
                else -> false
            }
        }
    }
    DisposableEffect(bridge, bridgeOwner) { onDispose { bridge.setBack(bridgeOwner, null) } }

    val toggleDockApp: (AppEntry) -> Unit = { app ->
        val key = appKey(app)
        val next = if (key in pinnedKeys) pinnedKeys.filterNot { it == key } else pinnedKeys + key
        launcherViewModel.saveDesktopDock(next)
        feedback?.toggle()
    }
    val removeRecent: (String) -> Unit = { key ->
        launcherViewModel.saveDesktopRecents(desktop.recents.filterNot { it == key })
    }
    val launch: (AppEntry) -> Unit = { app ->
        feedback?.mediaButton()
        onLaunchApp(app)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            DesktopMenuBar(
                menuOpen = menuOpen,
                onMenuToggle = {
                    feedback?.dockTap()
                    menuOpen = !menuOpen
                },
                launcherFocus = firstFocusRequester,
            )
            Spacer(Modifier.height(10.dp))
            DesktopGrid(
                items = liveItems,
                appByKey = appByKey,
                folderById = folderById,
                onOpenApp = launch,
                onOpenFolder = { folder ->
                    feedback?.folderOpen()
                    openFolderId = folder.id
                },
                onLongPress = { item ->
                    feedback?.dockTap()
                    itemOption = item
                },
                onDrop = { from, targetCol, targetRow ->
                    val current = liveItems.toMutableList()
                    val fromIndex = current.indexOfFirst { it.kind == from.kind && it.ref == from.ref }
                    if (fromIndex < 0) return@DesktopGrid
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
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            Spacer(Modifier.height(8.dp))
            DesktopDock(
                pinnedKeys = pinnedKeys,
                recentKeys = recentKeys,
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
                    launcherViewModel.saveDesktopRecents(next)
                    feedback?.dockTap()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        if (menuOpen) {
            // Scrim: a tap anywhere outside the menu closes it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .pointerInput(Unit) {
                        detectTapGestures { menuOpen = false }
                    },
            )
            DesktopLauncherMenu(
                onOpenTab = onOpenTab,
                onDismiss = { menuOpen = false },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 50.dp)
                    .zIndex(3f),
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

    dockOption?.let { option ->
        val app = appByKey[option.key]
        if (app == null) {
            LaunchedEffect(option) { dockOption = null }
        } else {
            val actions = ArrayList<Pair<String, () -> Unit>>()
            actions.add("OPEN" to {
                dockOption = null
                launch(app)
            })
            if (option.recent) {
                if (option.key !in pinnedKeys) {
                    actions.add("PIN TO DOCK" to {
                        dockOption = null
                        toggleDockApp(app)
                    })
                }
                actions.add("REMOVE FROM RECENTS" to {
                    dockOption = null
                    removeRecent(option.key)
                })
            } else {
                actions.add("REMOVE FROM DOCK" to {
                    dockOption = null
                    toggleDockApp(app)
                })
            }
            DesktopActionDialog(
                title = app.label,
                subtitle = if (option.recent) "RECENT APP" else "PINNED APP",
                actions = actions,
                onDismiss = { dockOption = null },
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
            DesktopActionDialog(
                title = title,
                subtitle = if (app != null) "DESKTOP APP" else "DESKTOP FOLDER",
                actions = actions,
                onDismiss = { itemOption = null },
            )
        }
    }
}

private data class DockOption(val key: String, val recent: Boolean)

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

// ---- top menu bar ----

@Composable
private fun DesktopMenuBar(
    menuOpen: Boolean,
    onMenuToggle: () -> Unit,
    modifier: Modifier = Modifier,
    launcherFocus: FocusRequester? = null,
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 14.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .then(if (launcherFocus != null) Modifier.focusRequester(launcherFocus) else Modifier)
                .fillMaxHeight()
                .navFocus(RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(if (menuOpen) palette.accentCoral.copy(alpha = 0.24f) else Color.Transparent)
                .navClickable(onClickLabel = "Launcher menu") { onMenuToggle() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "LYN",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
            )
            ChevronGlyph(down = !menuOpen, tint = palette.textOnDark, iconSize = 9.dp)
        }
        Spacer(Modifier.width(10.dp))
        if (!clean.hideTitles) {
            Text(
                text = "DESKTOP",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        // Wi-Fi and Bluetooth show read state and open the Android panels.
        DesktopStatusItem(
            label = "WI-FI",
            on = wifi,
            icon = { tint -> WifiGlyph(tint, iconSize = 13.dp) },
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    openSystemScreen(context, Settings.Panel.ACTION_WIFI)
                } else {
                    openSystemScreen(context, Settings.ACTION_WIFI_SETTINGS)
                }
            },
        )
        DesktopStatusItem(
            label = "BT",
            on = bluetooth,
            icon = { tint -> BluetoothGlyph(tint, iconSize = 12.dp) },
            onClick = { openSystemScreen(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
        )
        if (!clean.hideStatusLabels) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.35f)),
            )
            Text(
                text = timeText,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun DesktopStatusItem(
    label: String,
    on: Boolean?,
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val tint = if (on == true) palette.accentAmber else palette.mutedText
    val state = when (on) {
        true -> "ON"
        false -> "OFF"
        else -> "--"
    }
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon(tint)
        Text(
            text = "$label $state",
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
private fun DesktopLauncherMenu(
    onOpenTab: (LynTab?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Column(
        modifier = modifier
            .width(240.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(20.dp), elevation = 20.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val items = listOf(
            LynTab.HOME to "HOME",
            LynTab.APPS to "APPS",
            LynTab.MEDIA to "MEDIA",
            LynTab.SYS to "SYS",
            LynTab.GAME to "GAME",
            LynTab.CONFIG to "SETTINGS",
        )
        items.forEach { (tab, label) ->
            DesktopMenuRow(label = label) {
                onDismiss()
                onOpenTab(tab)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .height(1.dp)
                .background(palette.surfaceSecondary.copy(alpha = 0.3f)),
        )
        DesktopMenuRow(label = "TURN OFF DESKTOP MODE", accent = palette.accentAmber) {
            onDismiss()
            onOpenTab(null)
        }
    }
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

// ---- desktop grid ----

@Composable
private fun DesktopGrid(
    items: List<DesktopItem>,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    onOpenApp: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onLongPress: (DesktopItem) -> Unit,
    onDrop: (DesktopItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effects = LocalLynEffects.current
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf<DesktopItem?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier = modifier) {
        val columns = (maxWidth / 104.dp).toInt().coerceIn(4, DesktopSettings.MAX_COLS)
        val cellW = maxWidth / columns
        val cellH = 104.dp
        val rows = (maxHeight / cellH).toInt().coerceIn(1, DesktopSettings.MAX_ROWS)
        val cellWpx = with(density) { cellW.toPx() }
        val cellHpx = with(density) { cellH.toPx() }
        val visible = items.filter { it.col < columns && it.row < rows }
        val springSpec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

        Box(modifier = Modifier.fillMaxSize()) {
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
                                detectDragGestures(
                                    onDragStart = {
                                        dragging = item
                                        dragOffset = Offset.Zero
                                    },
                                    onDrag = { change, delta ->
                                        change.consume()
                                        dragOffset += delta
                                    },
                                    onDragEnd = {
                                        val from = dragging ?: return@detectDragGestures
                                        val targetCol = (from.col + (dragOffset.x / cellWpx).roundToInt())
                                            .coerceIn(0, columns - 1)
                                        val targetRow = (from.row + (dragOffset.y / cellHpx).roundToInt())
                                            .coerceIn(0, rows - 1)
                                        dragging = null
                                        dragOffset = Offset.Zero
                                        if (targetCol != from.col || targetRow != from.row) {
                                            onDrop(from, targetCol, targetRow)
                                        }
                                    },
                                    onDragCancel = {
                                        dragging = null
                                        dragOffset = Offset.Zero
                                    },
                                )
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DesktopTile(
                            app = app,
                            folder = folder,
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

// ---- floating dock ----

@Composable
private fun DesktopDock(
    pinnedKeys: List<String>,
    recentKeys: List<String>,
    appByKey: Map<String, AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (key: String, recent: Boolean) -> Unit,
    onReorderPinned: (List<String>) -> Unit,
    onReorderRecent: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val total = pinnedKeys.size + recentKeys.size
        val iconSize: Dp = if (total > 8) 30.dp else 38.dp
        val slotStep = iconSize + 14.dp
        val maxItems = ((maxWidth - 28.dp) / slotStep).toInt().coerceAtLeast(2)
        // Narrow screens keep the pinned apps and shorten the recent side.
        val shownPins = if (total > maxItems) {
            pinnedKeys.take((maxItems - minOf(recentKeys.size, 1)).coerceAtLeast(1))
        } else {
            pinnedKeys
        }
        val shownRecents = recentKeys.take((maxItems - shownPins.size).coerceAtLeast(0))
        val slotStepPx = with(density) { slotStep.toPx() }
        Row(
            modifier = Modifier
                .glass(palette.surfaceContrast, RoundedCornerShape(26.dp), elevation = 20.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (shownPins.isNotEmpty()) {
                DockGroup(
                    keys = shownPins,
                    recent = false,
                    appByKey = appByKey,
                    iconSize = iconSize,
                    slotWidth = slotStep - 4.dp,
                    slotStepPx = slotStepPx,
                    onLaunch = onLaunch,
                    onLongPress = { key -> onLongPress(key, false) },
                    onReorder = onReorderPinned,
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
                    slotWidth = slotStep - 4.dp,
                    slotStepPx = slotStepPx,
                    onLaunch = onLaunch,
                    onLongPress = { key -> onLongPress(key, true) },
                    onReorder = onReorderRecent,
                )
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
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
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
        order.forEach { key ->
            val app = appByKey[key] ?: return@forEach
            val isDragging = dragKey == key
            val scale by animateFloatAsState(
                targetValue = if (isDragging) 1.12f else 1f,
                animationSpec = if (effects.reducedMotion) snap() else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                label = "dockDragScale",
            )
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .zIndex(if (isDragging) 2f else 0f)
                    .graphicsLayer {
                        translationX = if (isDragging) dragOffset else 0f
                        scaleX = scale
                        scaleY = scale
                        alpha = if (isDragging) 0.94f else 1f
                    }
                    .navFocus(shape)
                    .clip(shape)
                    .semantics { contentDescription = app.label }
                    .navCombinedClickable(
                        onClickLabel = "Open ${app.label}",
                        onLongClickLabel = "Dock options",
                        onLongClick = { onLongPress(key) },
                        onClick = { onLaunch(app) },
                    )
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
                    DockIcon(app = app, iconSize = iconSize, recent = recent)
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
            contentAlignment = Alignment.Center,
        ) {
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
