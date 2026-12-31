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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.semantics.selected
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
import com.example.lynlauncher.plugin.CardLooks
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
import com.example.lynlauncher.plugin.ThemeProfiles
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

// ---- desktop settings popup ----

/**
 * Quick desktop settings popup from the LYN dock button. Page 1 holds dock behavior, recents,
 * finder card and Ctrl shortcut keys. Page 2 holds dock look (card presets, opacity, tint and
 * border), desktop window looks and desktop widget customization. ALL SETTINGS opens the full window.
 */
@Composable
private fun DesktopWindowLookSection(
    windows: List<DesktopWindow>,
    onWindowLook: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    SettingsSectionTitle("DESKTOP WINDOWS")
    windows.forEach { win ->
        val panel = DesktopPanels.clean(win.panel) ?: return@forEach
        val radius = (win.cornerRadiusDp ?: DesktopWindows.DEFAULT_RADIUS_DP).coerceIn(0f, 40f)
        val borderLabel = if (win.borderEnabled) {
            "BORDER ${(win.borderOpacity.coerceIn(0f, 1f) * 100).toInt()}%"
        } else {
            "BORDER OFF"
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = DesktopPanels.label(panel),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                )
                Text(
                    text = "CARD ${(win.backgroundOpacity.coerceIn(0f, 1f) * 100).toInt()}% · " +
                        "TINT ${WidgetTints.label(win.tint)} · $borderLabel · " +
                        "RADIUS ${radius.toInt()} DP",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.5.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsChoiceChip(label = "LOOK", selected = false) {
                    onWindowLook(panel)
                }
            }
        }
    }
}

@Composable
internal fun DesktopSettingsDialog(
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
    var windowLookPanel by remember { mutableStateOf<String?>(null) }
    val lookWindow = windowLookPanel?.let { panel -> desktop.windows.firstOrNull { it.panel == panel } }
    if (lookWindow != null) {
        WindowLookDialog(
            window = lookWindow,
            onDismiss = { windowLookPanel = null },
            onSave = { borderOn, opacity, radius, cardOpacity, tint ->
                viewModel.saveDesktopWindows(
                    desktop.windows.map { win ->
                        if (win.panel == lookWindow.panel) {
                            win.copy(
                                borderEnabled = borderOn,
                                borderOpacity = opacity,
                                cornerRadiusDp = radius,
                                backgroundOpacity = cardOpacity,
                                tint = tint,
                            )
                        } else {
                            win
                        }
                    },
                )
                windowLookPanel = null
            },
        )
        return
    }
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
                SettingsChoiceChip(label = "GENERAL", selected = page == 0) { page = 0 }
                SettingsChoiceChip(label = "DOCK & WIDGETS", selected = page == 1) { page = 1 }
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
                SettingsSectionTitle("DOCK")
                SettingsToggleRow(
                    label = "HOME & RECENTS BUTTONS",
                    on = desktop.navButtons,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopNavButtons(on)
                }
                SettingsToggleRow(
                    label = "SHOW RECENTS IN DOCK",
                    on = desktop.showRecents,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopShowRecents(on)
                }
                SettingsChipRow(label = "RECENT DOCK ICONS") {
                    for (count in DesktopSettings.MIN_DOCK_RECENT_ICONS..DesktopSettings.MAX_DOCK_RECENT_ICONS) {
                        SettingsChoiceChip(
                            label = count.toString(),
                            selected = desktop.recentCount == count,
                        ) {
                            feedback?.toggle()
                            viewModel.setDesktopRecentCount(count)
                        }
                    }
                }
                val pileStyle = RecentPileStyles.clean(desktop.pileStyle)
                SettingsChipRow(label = "PILE STYLE") {
                    RecentPileStyles.ALL.forEach { id ->
                        SettingsChoiceChip(
                            label = RecentPileStyles.label(id),
                            selected = pileStyle == id,
                        ) {
                            feedback?.toggle()
                            viewModel.setDesktopPileStyle(id)
                        }
                    }
                }
                SettingsToggleRow(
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
                    SettingsChoiceChip(
                        label = "CLEAR RECENT APPS",
                        selected = false,
                        onClick = { viewModel.clearDesktopRecents() },
                    )
                }
                SettingsSectionTitle("DESKTOP GRID")
                SettingsChipRow(label = "GRID COLUMNS") {
                    DesktopSettings.GRID_COLUMN_OPTIONS.forEach { count ->
                        SettingsChoiceChip(
                            label = if (count == DesktopSettings.AUTO_GRID_COLUMNS) "AUTO" else count.toString(),
                            selected = desktop.gridColumns == count,
                        ) {
                            feedback?.toggle()
                            viewModel.setDesktopGridColumns(count)
                        }
                    }
                }
                SettingsNote("AUTO FITS THE SCREEN. WIDGETS SNAP TO THE CHOSEN GRID.")
                SettingsSectionTitle("LAYOUT LOCK")
                SettingsToggleRow(
                    label = "LOCK DESKTOP LAYOUT",
                    on = desktop.layoutLocked,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopLayoutLock(on)
                }
                SettingsNote("BLOCKS ICON DRAGS AND WIDGET MOVES UNTIL YOU UNLOCK IT.")
                SettingsSectionTitle("APP FINDER CARD")
                SettingsToggleRow(
                    label = "APP FINDER CARD",
                    on = desktop.finder,
                ) { on ->
                    feedback?.toggle()
                    viewModel.setDesktopFinder(on)
                }
                SettingsSectionTitle("SHORTCUTS  CTRL + KEY")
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
                        SettingsSectionTitle("DOCK LOOK")
                        val dockLook = CardLooks.match(desktop.dockBackgroundOpacity, desktop.dockTint)
                        SettingsChipRow(label = "CARD LOOK") {
                            CardLooks.ALL.forEach { preset ->
                                SettingsChoiceChip(
                                    label = preset.label,
                                    selected = dockLook?.id == preset.id,
                                ) {
                                    feedback?.toggle()
                                    viewModel.setDesktopDockLook(preset.opacity, preset.tint)
                                }
                            }
                        }
                        SettingsSliderRow(
                            label = "CARD OPACITY",
                            value = desktop.dockBackgroundOpacity,
                            range = 0f..1f,
                            format = { "${(it * 100).toInt()}%" },
                        ) { value -> viewModel.setDesktopDockOpacity(value) }
                        val dockTint = WidgetTints.clean(desktop.dockTint)
                        val customTint = WidgetTints.isCustom(dockTint)
                        SettingsChipRow(label = "HOLOGRAM TINT") {
                            WidgetTints.ALL.forEach { id ->
                                SettingsChoiceChip(
                                    label = WidgetTints.label(id),
                                    selected = dockTint == id,
                                ) {
                                    feedback?.toggle()
                                    viewModel.setDesktopDockTint(id)
                                }
                            }
                            SettingsChoiceChip(label = "CUSTOM", selected = customTint) {
                                feedback?.toggle()
                                val picked = if (customTint) {
                                    dockTint
                                } else {
                                    WidgetTints.custom(ThemeProfiles.hex(palette.accentCoral))
                                }
                                viewModel.setDesktopDockTint(picked)
                            }
                        }
                        if (customTint) {
                            val channels = WidgetTints.customChannels(dockTint) ?: Triple(57, 230, 255)
                            val red = channels.first
                            val green = channels.second
                            val blue = channels.third
                            SettingsSliderRow(
                                label = "TINT RED",
                                value = red.toFloat(),
                                range = 0f..255f,
                                format = { it.toInt().toString() },
                            ) { value ->
                                viewModel.setDesktopDockTint(WidgetTints.customFromChannels(value.toInt(), green, blue))
                            }
                            SettingsSliderRow(
                                label = "TINT GREEN",
                                value = green.toFloat(),
                                range = 0f..255f,
                                format = { it.toInt().toString() },
                            ) { value ->
                                viewModel.setDesktopDockTint(WidgetTints.customFromChannels(red, value.toInt(), blue))
                            }
                            SettingsSliderRow(
                                label = "TINT BLUE",
                                value = blue.toFloat(),
                                range = 0f..255f,
                                format = { it.toInt().toString() },
                            ) { value ->
                                viewModel.setDesktopDockTint(WidgetTints.customFromChannels(red, green, value.toInt()))
                            }
                        }
                        SettingsNote("0% KEEPS THE DOCK CLEAR. TINT COLORS THE BASE CARD ONLY. CUSTOM USES THE RGB SLIDERS.")
                        SettingsToggleRow(
                            label = "DOCK BORDER",
                            on = desktop.dockBorderEnabled,
                        ) { on ->
                            feedback?.toggle()
                            viewModel.setDesktopDockBorder(on)
                        }
                        if (desktop.dockBorderEnabled) {
                            SettingsSliderRow(
                                label = "BORDER OPACITY",
                                value = desktop.dockBorderOpacity,
                                range = 0.05f..1f,
                                format = { "${(it * 100).toInt()}%" },
                            ) { value -> viewModel.setDesktopDockBorderOpacity(value) }
                        }
                        SettingsNote("DOCK BAR BORDER")
                        SettingsSliderRow(
                            label = "DOCK ICON SIZE",
                            value = desktop.dockIconScale,
                            range = 0.7f..1.4f,
                            format = { "${(it * 100).toInt()}%" },
                        ) { value -> viewModel.setDesktopDockIconScale(value) }
                        SettingsNote("100% KEEPS THE CURRENT DOCK ICON SIZE.")
                        DesktopWindowLookSection(
                            windows = desktop.windows,
                            onWindowLook = { panel ->
                                feedback?.toggle()
                                windowLookPanel = panel
                            },
                        )
                        SettingsSectionTitle("DESKTOP WIDGETS")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SettingsChoiceChip(label = "ADD WIDGET", selected = false) { onAddWidget() }
                            if (widgets.isNotEmpty()) {
                                SettingsChoiceChip(label = "MOVE & RESIZE", selected = false) { onWidgetEdit() }
                            }
                        }
                        if (widgets.isEmpty()) {
                            SettingsNote("NO DESKTOP WIDGETS YET. TAP ADD WIDGET.")
                        } else {
                            widgets.forEach { widget ->
                                val cardShape = RoundedCornerShape(12.dp)
                                val cardOpacity = widget.backgroundOpacity
                                    .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
                                val borderLabel = if (widget.borderEnabled) {
                                    "BORDER ${(widget.borderOpacity.coerceIn(0f, 1f) * 100).toInt()}%"
                                } else {
                                    "BORDER OFF"
                                }
                                val widgetRadius = (widget.cornerRadiusDp ?: LocalLynGeometry.current.cardRadiusDp)
                                    .coerceIn(0f, 40f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(cardShape)
                                        .background(palette.surfaceSecondary.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = BentoCardTypes.label(widget.type),
                                            color = palette.textOnDark,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.7.sp,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "CARD ${(cardOpacity * 100).toInt()}% · " +
                                                "TINT ${WidgetTints.label(widget.tint)} · $borderLabel · " +
                                                "RADIUS ${widgetRadius.toInt()} DP",
                                            color = palette.mutedText,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 7.sp,
                                            letterSpacing = 0.5.sp,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        SettingsChoiceChip(label = "LOOK", selected = false) {
                                            onWidgetLook(widget.id)
                                        }
                                        if (BentoCardTypes.hasVariants(widget.type) || CyberWidgets.isType(widget.type)) {
                                            SettingsChoiceChip(label = "STYLE", selected = false) {
                                                onWidgetStyle(widget.id)
                                            }
                                        }
                                        if (cyberAddonOn) {
                                            SettingsChoiceChip(label = "CYBER STYLE", selected = false) {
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
internal fun DesktopSettingsKeyRow(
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

internal const val RADIAL_BRIGHTNESS_STEP = 26
internal const val RADIAL_BRIGHTNESS_LOW = 16

/**
 * Quick-controls panel from the dock panel. States are real reads from Android.
 * Volume changes directly. Wi-Fi, Bluetooth and brightness open the Android panels, because a
 * normal app cannot toggle them. Media uses the active session and the picked music app.
 */
@Composable
internal fun DesktopQuickControls(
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
                        "NO ACTIVE SESSION."
                    } else {
                        "NO MEDIA ACCESS."
                    },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                )
            }
        }
        Text(
            text = "SYSTEM PANELS OPEN IN ANDROID. VOLUME CHANGES HERE.",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            lineHeight = 11.sp,
        )
    }
}

@Composable
internal fun QuickTile(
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
internal fun StepChip(label: String, onClickLabel: String, onClick: () -> Unit) {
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
internal fun MediaControlChip(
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

internal const val SNAP_EDGE = 0.018f

internal enum class SnapHint { LEFT, RIGHT, TOP, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

/** Snap target for a window near an edge or corner. Corners win over edges. */
internal fun windowSnapHint(w: DesktopWindow): SnapHint? {
    if (w.maximized) return null
    val left = w.x <= SNAP_EDGE
    val right = w.x + w.w >= 1f - SNAP_EDGE
    val top = w.y <= SNAP_EDGE
    val bottom = w.y + w.h >= 1f - SNAP_EDGE
    return when {
        left && top -> SnapHint.TOP_LEFT
        right && top -> SnapHint.TOP_RIGHT
        left && bottom -> SnapHint.BOTTOM_LEFT
        right && bottom -> SnapHint.BOTTOM_RIGHT
        left -> SnapHint.LEFT
        right -> SnapHint.RIGHT
        top -> SnapHint.TOP
        else -> null
    }
}

/** Saved bounds after a window drop on a snap target. */
internal fun snapWindow(w: DesktopWindow, hint: SnapHint): DesktopWindow = when (hint) {
    SnapHint.LEFT -> w.copy(x = 0f, y = 0f, w = 0.5f, h = 1f, maximized = false)
    SnapHint.RIGHT -> w.copy(x = 0.5f, y = 0f, w = 0.5f, h = 1f, maximized = false)
    SnapHint.TOP -> w.copy(maximized = true)
    SnapHint.TOP_LEFT -> w.copy(x = 0f, y = 0f, w = 0.5f, h = 0.5f, maximized = false)
    SnapHint.TOP_RIGHT -> w.copy(x = 0.5f, y = 0f, w = 0.5f, h = 0.5f, maximized = false)
    SnapHint.BOTTOM_LEFT -> w.copy(x = 0f, y = 0.5f, w = 0.5f, h = 0.5f, maximized = false)
    SnapHint.BOTTOM_RIGHT -> w.copy(x = 0.5f, y = 0.5f, w = 0.5f, h = 0.5f, maximized = false)
}

// Snap helpers for Cyber Glass desktop widgets: 0.02 grid steps and the left, middle and right edges.
internal fun snapCyberAxis(value: Float, size: Float): Float {
    val max = (1f - size).coerceAtLeast(0f)
    val edges = listOf(0f, 0.5f - size / 2f, 1f - size).filter { it in 0f..max }
    edges.firstOrNull { abs(value - it) <= 0.02f }?.let { return it }
    return (((value / 0.02f).roundToInt() * 0.02f).coerceIn(0f, max))
}

internal fun snapCyberSize(value: Float, min: Float, max: Float): Float =
    ((value / 0.02f).roundToInt() * 0.02f).coerceIn(min.coerceAtMost(max), max.coerceAtLeast(min))

/** Snaps a desktop widget edge to the app grid columns or rows, with left, center and right magnets. */
internal fun snapWidgetGridAxis(value: Float, size: Float, cells: Int): Float {
    val max = (1f - size).coerceAtLeast(0f)
    if (value <= 0.02f) return 0f
    if (value >= max - 0.02f) return max
    val center = 0.5f - size / 2f
    if (center in 0f..max && abs(value - center) <= 0.02f) return center
    if (cells <= 0) return value.coerceIn(0f, max)
    return ((value * cells).roundToInt() / cells.toFloat()).coerceIn(0f, max)
}

/** Snaps a desktop widget width or height to whole app grid cells, inside the size limits. */
internal fun snapWidgetGridSize(value: Float, min: Float, max: Float, cells: Int): Float {
    val low = min.coerceAtMost(max).coerceAtLeast(0f)
    val high = max.coerceAtLeast(low)
    if (cells <= 0) return value.coerceIn(low, high)
    val snapped = ((value * cells).roundToInt().coerceAtLeast(1)) / cells.toFloat()
    return snapped.coerceIn(low, high)
}

internal fun panelTab(panel: String): LynTab? = when (DesktopPanels.clean(panel)) {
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
internal fun DesktopWindowLayer(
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
                SnapHint.TOP_LEFT -> {
                    px = 0f
                    py = 0f
                    pw = 0.5f
                    ph = 0.5f
                }
                SnapHint.TOP_RIGHT -> {
                    px = 0.5f
                    py = 0f
                    pw = 0.5f
                    ph = 0.5f
                }
                SnapHint.BOTTOM_LEFT -> {
                    px = 0f
                    py = 0.5f
                    pw = 0.5f
                    ph = 0.5f
                }
                SnapHint.BOTTOM_RIGHT -> {
                    px = 0.5f
                    py = 0.5f
                    pw = 0.5f
                    ph = 0.5f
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
internal fun DesktopWindowFrame(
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
    val radiusDp = (window.cornerRadiusDp ?: DesktopWindows.DEFAULT_RADIUS_DP).coerceIn(0f, 40f)
    val shape = RoundedCornerShape(radiusDp.dp)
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
            .glass(
                fill = palette.surfaceContrast,
                shape = shape,
                elevation = 22.dp,
                showBorder = window.borderEnabled,
                borderOpacity = window.borderOpacity,
                opacityScale = window.backgroundOpacity.coerceIn(0f, 1f),
                holoTint = widgetTintColor(window.tint, palette),
            )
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
                                .navFocus(RoundedCornerShape(topStart = radiusDp.dp, topEnd = radiusDp.dp))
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
            // Right and bottom edge grips resize one axis. The corner grip resizes both.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(14.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                    .pointerInput(window.panel) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, delta ->
                                change.consume()
                                onResize(delta.x, 0f)
                            },
                            onDragEnd = { onResizeEnd() },
                            onDragCancel = { onResizeEnd() },
                        )
                    },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                    .pointerInput(window.panel) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, delta ->
                                change.consume()
                                onResize(0f, delta.y)
                            },
                            onDragEnd = { onResizeEnd() },
                            onDragCancel = { onResizeEnd() },
                        )
                    },
            )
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
internal fun WindowControl(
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
internal fun DesktopMinimizedTray(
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
