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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import com.example.lynlauncher.plugin.WidgetTints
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

// ---- dock panel: launcher menu, quick controls, status readouts and clock ----

/**
 * Panel that pops out above the dock from the LYN dock button. It holds the launcher menu,
 * the quick-controls entry and the real Wi-Fi, Bluetooth, battery and clock readouts.
 * Wi-Fi and Bluetooth items open the Android panels, because a normal app cannot toggle them.
 */
@Composable
internal fun DesktopDockPanel(
    finder: Boolean,
    finderShortcut: String,
    appsShortcut: String,
    clearRecentsShortcut: String,
    widgetEdit: Boolean,
    layoutLocked: Boolean = false,
    onToggleLayoutLock: () -> Unit = {},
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
    hasIcons: Boolean = false,
    selectionMode: Boolean = false,
    onSelectIcons: () -> Unit = {},
    decorEditMode: Boolean = false,
    onEditDecor: () -> Unit = {},
    onClearRecents: () -> Unit,
    onNativeHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaper: () -> Unit = {},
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
            .heightIn(max = 620.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(22.dp), elevation = 20.dp)
            .verticalScroll(rememberScrollState())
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
        DesktopMenuRow(label = "WALLPAPER SETTINGS", accent = palette.accentAmber) {
            onDismiss()
            onOpenWallpaper()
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
        if (hasIcons || selectionMode) {
            DesktopMenuRow(
                label = if (selectionMode) "DONE SELECT ICONS" else "SELECT ICONS",
                accent = palette.accentAmber,
            ) {
                onDismiss()
                onSelectIcons()
            }
        }
        DesktopMenuRow(
            label = if (layoutLocked) "UNLOCK LAYOUT" else "LOCK LAYOUT",
            accent = palette.accentAmber,
        ) {
            onDismiss()
            onToggleLayoutLock()
        }
        DesktopMenuRow(
            label = if (decorEditMode) "DONE DECOR EDIT" else "EDIT DECORATIONS",
            accent = palette.accentAmber,
        ) {
            onDismiss()
            onEditDecor()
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

internal fun dockStatusLabel(on: Boolean?): String = when (on) {
    true -> "ON"
    false -> "OFF"
    else -> "--"
}

@Composable
internal fun DockPanelChip(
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
internal fun DesktopMenuDivider() {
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
internal fun DesktopMenuRow(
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

/**
 * Empty-desktop surface under the widgets and the grid icons. A right-click on empty space
 * opens the desktop grid menu. Widgets and icons keep their own touches above it.
 */
@Composable
internal fun DesktopBackdropMenu(
    onMenu: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.onSecondaryClick { point -> onMenu(point) })
}

@Composable
internal fun DesktopGrid(
    items: List<DesktopItem>,
    appByKey: Map<String, AppEntry>,
    folderById: Map<String, FolderSpec>,
    appsByPackage: Map<String, List<AppEntry>> = emptyMap(),
    gridColumns: Int = DesktopSettings.AUTO_GRID_COLUMNS,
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
    selectionMode: Boolean = false,
    selectedKeys: Set<String> = emptySet(),
    onToggleSelect: (DesktopItem) -> Unit = {},
    onMoveSelection: (DesktopItem, Int, Int) -> Unit = { _, _, _ -> },
    dragLocked: Boolean = false,
    showGridGuide: Boolean = false,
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
        val autoColumns = (maxWidth / 104.dp).toInt().coerceIn(4, DesktopSettings.MAX_COLS)
        val columns = if (gridColumns in DesktopSettings.MIN_GRID_COLUMNS..DesktopSettings.MAX_COLS) {
            gridColumns
        } else {
            autoColumns
        }
        val cellW = maxWidth / columns
        // Spread the rows over the full desktop height instead of leaving a strip at the bottom.
        val rows = (maxHeight / 104.dp).toInt().coerceIn(1, DesktopSettings.MAX_ROWS)
        val cellH = maxHeight / rows.toFloat()
        val cellWpx = with(density) { cellW.toPx() }
        val cellHpx = with(density) { cellH.toPx() }
        // Small cells for dense grids get smaller icons so every tile stays inside its cell.
        val tileIconSize = (cellW * 0.46f).coerceIn(26.dp, 46.dp)
        val visible = items.filter { it.col < columns && it.row < rows }
        val dragCell = dragging?.let { from ->
            val targetCol = (from.col + (dragOffset.x / cellWpx).roundToInt()).coerceIn(0, columns - 1)
            val targetRow = (from.row + (dragOffset.y / cellHpx).roundToInt()).coerceIn(0, rows - 1)
            if (targetCol == from.col && targetRow == from.row) null else targetCol to targetRow
        }
        val springSpec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    gridOrigin.value = coords.positionInRoot()
                    onGridBounds(coords.boundsInRoot(), cellWpx, cellHpx, columns, rows)
                },
        ) {
            // Grid guide in widget edit mode, so widgets and icons share one visible grid.
            if (showGridGuide) {
                androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                    val line = palette.accentAmber.copy(alpha = 0.24f)
                    val stroke = 1.dp.toPx()
                    for (col in 0..columns) {
                        val x = col * cellWpx
                        drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                    }
                    for (row in 0..rows) {
                        val y = row * cellHpx
                        drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
                    }
                }
            }
            // Cell that a dragged icon or finder item will land in.
            (dropTarget ?: dragCell)?.let { (col, row) ->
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
                            .pointerInput(item.kind, item.ref, cellWpx, cellHpx, columns, rows, selectionMode, selectedKeys, dragLocked) {
                                if (dragLocked) return@pointerInput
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
                                        if (item.kind == DesktopSettings.KIND_APP && !selectionMode) {
                                            onDockTarget(currentDockKeyAt(pointerRoot(item)))
                                        }
                                    },
                                    onDragEnd = {
                                        val from = dragging ?: return@detectDragGestures
                                        val dockKey = if (from.kind == DesktopSettings.KIND_APP && !selectionMode) {
                                            currentDockKeyAt(pointerRoot(from))
                                        } else {
                                            null
                                        }
                                        val targetCol = (from.col + (dragOffset.x / cellWpx).roundToInt())
                                            .coerceIn(0, columns - 1)
                                        val targetRow = (from.row + (dragOffset.y / cellHpx).roundToInt())
                                            .coerceIn(0, rows - 1)
                                        val grouped = selectionMode && desktopItemKey(from) in selectedKeys
                                        dragging = null
                                        dragOffset = Offset.Zero
                                        onDockTarget(null)
                                        if (dockKey != null) {
                                            onDockDrop(from, dockKey)
                                        } else if (targetCol != from.col || targetRow != from.row) {
                                            if (grouped) {
                                                onMoveSelection(from, targetCol, targetRow)
                                            } else {
                                                onDrop(from, targetCol, targetRow)
                                            }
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
                            iconSize = tileIconSize,
                            selectionMode = selectionMode,
                            selected = selectionMode && desktopItemKey(item) in selectedKeys,
                            onClick = {
                                if (selectionMode) {
                                    onToggleSelect(item)
                                } else if (app != null) {
                                    onOpenApp(app)
                                } else if (folder != null) {
                                    onOpenFolder(folder)
                                }
                            },
                            onLongClick = {
                                if (selectionMode) onToggleSelect(item) else onLongPress(item)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DesktopTile(
    app: AppEntry?,
    folder: FolderSpec?,
    folderApps: List<AppEntry> = emptyList(),
    iconSize: Dp = 46.dp,
    selectionMode: Boolean = false,
    selected: Boolean = false,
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
            .background(if (selected) palette.accentAmber.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.2.dp, palette.accentAmber.copy(alpha = 0.7f), shape)
                } else {
                    Modifier
                },
            )
            .navCombinedClickable(
                onClickLabel = when {
                    selected -> "Deselect $label"
                    selectionMode -> "Select $label"
                    else -> "Open $label"
                },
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
                    .size(iconSize)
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
                    folder != null && folderApps.isNotEmpty() -> FolderPreview(
                        apps = folderApps,
                        accent = accent,
                        iconSize = ((iconSize - 8.dp) / 2f - 1.dp).coerceIn(8.dp, 17.dp),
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
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(palette.accentAmber),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "\u2713",
                        color = palette.surfaceContrast,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    )
                }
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
internal fun FolderPreview(apps: List<AppEntry>, accent: Color, iconSize: Dp = 17.dp) {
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
                                .size(iconSize)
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
internal fun DockPanelButton(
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
internal fun DockNavButton(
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
internal fun DesktopDock(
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
    desktop: DesktopUiState = DesktopUiState(),
    onHome: () -> Unit = {},
    onRecents: () -> Unit = {},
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
    val showNavButtons = desktop.navButtons
    // Solid and super performance skip magnification. Reduced motion keeps it but snaps, no spring.
    val magnify = !effects.performance
    BoxWithConstraints(modifier = modifier) {
        val directRecents = recentKeys.take(DesktopSettings.MAX_DOCK_RECENT_ICONS)
        val showPile = pileKeys.isNotEmpty()
        val navCount = if (showNavButtons) 2 else 0
        val total = pinnedKeys.size + directRecents.size + if (showPile) 1 else 0 + navCount
        val iconScale = desktop.dockIconScale.coerceIn(0.7f, 1.4f)
        val baseIcon: Dp = if (total > 8) 30.dp else 38.dp
        val iconSize: Dp = baseIcon * iconScale
        val slotStep = iconSize + 14.dp
        // Dividers keep their default 38 dp height at 100% and follow the icon size.
        val dividerHeight: Dp = 38.dp * iconScale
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
                        showBorder = desktop.dockBorderEnabled,
                        borderOpacity = desktop.dockBorderOpacity,
                        opacityScale = desktop.dockBackgroundOpacity.coerceIn(0f, 1f),
                        holoTint = widgetTintColor(desktop.dockTint, palette),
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
                            .height(dividerHeight)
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
                            .height(dividerHeight)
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
                            .height(dividerHeight)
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
internal fun DockGroup(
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
internal fun DockIcon(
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
internal fun RecentPileIcon(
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
internal fun DesktopRecentPileOverlay(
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
internal fun DesktopDockFolderCard(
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

internal data class FinderEntry(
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
internal fun DesktopFinderCard(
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
                text = "TAP TO OPEN · DRAG TO DESKTOP OR DOCK",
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
internal fun DesktopFinderRecentApp(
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
internal fun DesktopFinderTile(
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
internal fun DesktopFinderGhost(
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
internal fun DesktopDockPickerDialog(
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
internal fun DesktopActionDialog(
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
internal fun DesktopFolderAddDialog(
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
internal fun DesktopWindowOverview(
    windows: List<DesktopWindow>,
    focusedPanel: String?,
    onOpen: (String) -> Unit,
    onClose: (String) -> Unit,
    onCloseAll: () -> Unit,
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
                val minimizedCount = windows.count { it.minimized }
                Text(
                    text = if (minimizedCount > 0) {
                        "${windows.size - minimizedCount} OPEN · $minimizedCount MINIMIZED"
                    } else {
                        "${windows.size} OPEN"
                    },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.weight(1f),
                )
                if (windows.isNotEmpty()) {
                    val closeAllShape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .navFocus(closeAllShape)
                            .clip(closeAllShape)
                            .background(palette.accentRose.copy(alpha = 0.28f))
                            .navClickable(onClickLabel = "Close all windows") { onCloseAll() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "CLOSE ALL",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
                DesktopCloseChip(
                    onClick = onDismiss,
                    modifier = if (windows.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier,
                )
            }
            if (windows.isEmpty()) {
                Text(
                    text = "NO OPEN WINDOWS.",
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
                text = "TAP TO FOCUS OR RESTORE · X CLOSES",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
                lineHeight = 12.sp,
            )
        }
    }
}

/** Editor for a desktop folder. A new folder joins the desktop grid at the nearest free cell. */
@Composable
internal fun DesktopFolderDialogs(
    draft: FolderDraft,
    folders: List<FolderSpec>,
    apps: List<AppEntry>,
    items: List<DesktopItem>,
    cols: Int,
    rows: Int,
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit,
    recordUndo: (String) -> Unit = {},
) {
    val feedback = LocalLynFeedback.current
    var confirmDelete by remember { mutableStateOf(false) }
    val desktopCount = items.count { it.kind == DesktopSettings.KIND_FOLDER && it.ref == draft.id }
    val deleteFolder: () -> Unit = {
        recordUndo("FOLDER")
        viewModel.saveFolders(folders.filter { it.id != draft.id })
        viewModel.saveDesktopGrid(
            items.filterNot { it.kind == DesktopSettings.KIND_FOLDER && it.ref == draft.id },
        )
        onDismiss()
    }
    FolderEditorDialog(
        draft = draft,
        installedApps = apps,
        canDelete = !draft.isNew && folders.size > 1,
        onDismiss = onDismiss,
        onSave = { folder ->
            recordUndo("FOLDER")
            val nextFolders = if (draft.isNew) {
                folders + folder
            } else {
                folders.map { if (it.id == folder.id) folder else it }
            }
            viewModel.saveFolders(nextFolders)
            if (draft.isNew) {
                val current = items.toMutableList()
                if (current.size < DesktopSettings.MAX_GRID_ITEMS) {
                    val free = nearestFreeCell(current, 0, 0, cols, rows)
                    if (free != null) {
                        current.add(DesktopItem(DesktopSettings.KIND_FOLDER, folder.id, free.first, free.second))
                        viewModel.saveDesktopGrid(current)
                    }
                }
            }
            feedback?.folderOpen()
            onDismiss()
        },
        onDelete = {
            if (desktopCount > 0) {
                confirmDelete = true
            } else {
                deleteFolder()
            }
        },
    )
    if (confirmDelete) {
        val itemWord = if (desktopCount == 1) "ITEM" else "ITEMS"
        DesktopActionDialog(
            title = "DELETE FOLDER?",
            subtitle = "THIS FOLDER IS ON THE DESKTOP. DELETE REMOVES IT AND $desktopCount DESKTOP $itemWord.",
            actions = listOf(
                "DELETE FOLDER" to {
                    confirmDelete = false
                    deleteFolder()
                },
                "KEEP FOLDER" to { confirmDelete = false },
            ),
            onDismiss = { confirmDelete = false },
        )
    }
}

// ---- shared small parts ----

internal const val APP_GRID_CELL_WIDTH_DP = 108f
internal const val APP_GRID_CELL_HEIGHT_DP = 108f
internal const val APP_GRID_MAX_COLS = 8
internal const val SEARCH_MAX_APPS = 24
internal const val SEARCH_MAX_SECTIONS = 8

/** Text field value: no control characters, length limited. Spaces stay, so two words can be typed. */
internal fun searchInput(raw: String): String =
    raw.filterNot { it.isISOControl() }.take(DesktopSearch.MAX_QUERY)

@Composable
internal fun DesktopCloseChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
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
internal fun DesktopSearchField(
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

private data class AppGridEntry(
    val key: String,
    val app: AppEntry? = null,
    val folder: FolderSpec? = null,
    val search: String,
)

/**
 * Full-screen app grid over the desktop: pages, a search field and a page count.
 * Folders sit before the apps. A folder matches search by its title or its app names.
 */
@Composable
internal fun DesktopAppGrid(
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    appsByPackage: Map<String, List<AppEntry>>,
    gridColumns: Int = DesktopSettings.AUTO_GRID_COLUMNS,
    desktopKeys: Set<String> = emptySet(),
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onAppOptions: (AppEntry) -> Unit = {},
    onEditFolder: (FolderSpec) -> Unit = {},
    onAddToDesktop: (String, String) -> Unit = { _, _ -> },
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
    var pageCount by remember { mutableIntStateOf(1) }
    var menuEntry by remember { mutableStateOf<AppGridEntry?>(null) }
    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    val tokens = remember(query) { DesktopSearch.tokens(query) }
    val entries = remember(apps, folders) {
        val labels = apps.associate { it.packageName to it.label }
        val folderEntries = folders.map { folder ->
            val names = folder.packages.mapNotNull { labels[it] }.joinToString(" ")
            AppGridEntry(
                key = "folder:" + folder.id,
                folder = folder,
                search = folder.title + " " + names,
            )
        }
        val appEntries = apps.map { app ->
            AppGridEntry(key = appKey(app), app = app, search = app.label)
        }
        folderEntries + appEntries
    }
    val filtered = remember(entries, tokens) {
        if (tokens.isEmpty()) entries else entries.filter { DesktopSearch.matches(it.search, tokens) }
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
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_ESCAPE -> {
                        closeSearch()
                        onDismiss()
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                    android.view.KeyEvent.KEYCODE_PAGE_UP -> {
                        if (!searchActive && page > 0) {
                            page -= 1
                            true
                        } else {
                            false
                        }
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                    android.view.KeyEvent.KEYCODE_PAGE_DOWN -> {
                        if (!searchActive && page < pageCount - 1) {
                            page += 1
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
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
                    text = "${filtered.size} ITEMS",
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
                val autoCols = (maxWidth / APP_GRID_CELL_WIDTH_DP.dp).toInt().coerceIn(3, APP_GRID_MAX_COLS)
                val cols = if (gridColumns in DesktopSettings.MIN_GRID_COLUMNS..APP_GRID_MAX_COLS) {
                    gridColumns
                } else {
                    autoCols
                }
                val rows = (maxHeight / APP_GRID_CELL_HEIGHT_DP.dp).toInt().coerceAtLeast(1)
                val pageSize = (cols * rows).coerceAtLeast(1)
                val pages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                LaunchedEffect(pages) {
                    pageCount = pages
                    if (page > pages - 1) page = pages - 1
                }
                val current = page.coerceIn(0, pages - 1)
                val pageItems = filtered.drop(current * pageSize).take(pageSize)
                val appTileIcon = ((maxWidth / cols) * 0.46f).coerceIn(26.dp, 46.dp)
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "NO APPS OR FOLDERS MATCH \"${query.trim().uppercase()}\"",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(pages, current) {
                                var total = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { total = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        total += dragAmount
                                    },
                                    onDragEnd = {
                                        if (total <= -swipeThreshold && current < pages - 1) {
                                            page = current + 1
                                        } else if (total >= swipeThreshold && current > 0) {
                                            page = current - 1
                                        }
                                    },
                                    onDragCancel = { total = 0f },
                                )
                            },
                    ) {
                        pageItems.chunked(cols).forEach { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                rowItems.forEach { entry ->
                                    key(entry.key) {
                                        val folder = entry.folder
                                        val app = entry.app
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        ) {
                                            DesktopTile(
                                                app = app,
                                                folder = folder,
                                                folderApps = folder?.packages.orEmpty().take(4).mapNotNull { pkg ->
                                                    appsByPackage[pkg]?.firstOrNull()
                                                },
                                                iconSize = appTileIcon,
                                                onClick = {
                                                    closeSearch()
                                                    if (app != null) onLaunch(app) else if (folder != null) onOpenFolder(folder)
                                                },
                                                onLongClick = { menuEntry = entry },
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowItems.size) {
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
                        text = "PAGE ${current + 1} / $pages",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    DesktopTextChip(
                        label = "NEXT",
                        enabled = current < pages - 1,
                        onClick = { page = (current + 1).coerceAtMost(pages - 1) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "TAP SEARCH TO TYPE · SWIPE OR LEFT/RIGHT KEYS TO CHANGE PAGE",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
            )
        }
    }
    menuEntry?.let { entry ->
        val app = entry.app
        val folder = entry.folder
        val item = when {
            app != null -> DesktopItem(DesktopSettings.KIND_APP, appKey(app), 0, 0)
            folder != null -> DesktopItem(DesktopSettings.KIND_FOLDER, folder.id, 0, 0)
            else -> null
        }
        val onDesktop = item != null && desktopItemKey(item) in desktopKeys
        val actions = ArrayList<Pair<String, () -> Unit>>()
        if (app != null || folder != null) {
            actions.add("OPEN" to {
                menuEntry = null
                closeSearch()
                if (app != null) onLaunch(app) else if (folder != null) onOpenFolder(folder)
            })
        }
        if (app != null) {
            actions.add("APP OPTIONS" to {
                menuEntry = null
                closeSearch()
                onAppOptions(app)
            })
        }
        if (folder != null) {
            actions.add("EDIT FOLDER" to {
                menuEntry = null
                closeSearch()
                onEditFolder(folder)
            })
        }
        if (item != null && !onDesktop) {
            actions.add("ADD TO DESKTOP" to {
                menuEntry = null
                closeSearch()
                onAddToDesktop(item.kind, item.ref)
                onDismiss()
            })
        }
        DesktopActionDialog(
            title = app?.label ?: folder?.title ?: "",
            subtitle = if (folder != null) "APP GRID FOLDER" else "APP GRID APP",
            actions = actions,
            onDismiss = { menuEntry = null },
        )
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

/** Top bar shown while desktop icons can be multi-selected, moved as a group or removed. */
@Composable
internal fun DesktopSelectionBar(
    count: Int,
    total: Int,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false)
            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (count == 0) "TAP ICONS TO SELECT" else "$count SELECTED · DRAG TO MOVE",
            color = if (count == 0) palette.accentAmber else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        DesktopTextChip(label = "ALL", enabled = count < total, onClick = onSelectAll)
        DesktopTextChip(label = "NONE", enabled = count > 0, onClick = onSelectNone)
        DesktopTextChip(label = "REMOVE", enabled = count > 0, onClick = onRemove)
        DesktopTextChip(label = "DONE", enabled = true, onClick = onDone)
    }
}

/** Top bar shown while desktop widgets can be dragged and resized. */
@Composable
internal fun DesktopWidgetEditBar(
    onTidy: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false)
            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "WIDGETS: DRAG TO MOVE · GRID SNAP",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        DesktopTextChip(label = "TIDY", enabled = true, onClick = onTidy)
        DesktopTextChip(label = "DONE", enabled = true, onClick = onDone)
    }
}

/** One-tap UNDO chip for desktop layout edits. */
@Composable
internal fun DesktopUndoChip(
    label: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceContrast.copy(alpha = 0.88f))
            .border(1.dp, palette.accentAmber.copy(alpha = 0.45f), shape)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .navFocus(shape)
                .clip(shape)
                .navClickable(onClickLabel = "Undo $label") { onUndo() }
                .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Text(
                text = "UNDO $label",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .navFocus(shape)
                .clip(shape)
                .navClickable(onClickLabel = "Dismiss undo") { onDismiss() }
                .padding(horizontal = 7.dp, vertical = 5.dp),
        ) {
            Text(
                text = "X",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
            )
        }
    }
}

// ---- center search overlay ----

internal sealed interface SearchHit {
    data class AppHit(val app: AppEntry) : SearchHit
    data class SectionHit(val id: String, val label: String) : SearchHit
}

/**
 * Center search for apps and CONFIG settings, opened by Ctrl+Space or the SEARCH key.
 * Keys: type to filter, Up and Down choose, Enter, Confirm or D-pad center opens, Esc or Back closes.
 * The overlay sets [ControllerBridge.desktopSearchKeys], so the shell lets it take the keys.
 */
@Composable
internal fun DesktopSearchOverlay(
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
                    text = "TYPE TO FIND APPS AND SETTINGS",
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

