package com.example.lynlauncher.cyberglass

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lynlauncher.addons.AddonCatalog
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.ui.glass
import com.example.lynlauncher.ui.navClickable
import com.example.lynlauncher.ui.navFocus
import com.example.lynlauncher.ui.navSlider

@Composable
private fun CyberCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(18.dp),
        content = content,
    )
}

@Composable
private fun CyberLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun CyberNote(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.mutedText,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    )
}

@Composable
private fun CyberChips(
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (label, chosen) ->
            val palette = LocalLynPalette.current
            val shape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (chosen) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
                    .then(if (chosen) Modifier.border(1.5.dp, palette.accentAmber, shape) else Modifier)
                    .semantics {
                        contentDescription = label
                        selected = chosen
                    }
                    .navClickable(onClickLabel = label) { onPick(index) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (chosen) palette.bg else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

@Composable
private fun CyberSlotChip(
    label: String,
    onClickLabel: String,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .navClickable(onClickLabel = onClickLabel) { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CyberToggleRow(
    label: String,
    value: Boolean,
    onChange: (Boolean) -> Unit,
) {
    CyberLabel(label)
    CyberChips(listOf("ON" to value, "OFF" to !value)) { index -> onChange(index == 0) }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun CyberSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
        Text(
            text = format(local),
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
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
            .navFocus(RoundedCornerShape(12.dp))
            .navSlider(local, range) { next ->
                local = next
                onCommit(next)
            }
            .semantics { contentDescription = label },
    )
}

/** Live sample of the Cyber Glass look: glass base, accent edge, notched frame and hazard stripes. */
@Composable
internal fun CyberGlassPreview(settings: CyberGlassSettings, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val style = settings.surfaceFor(autoAccent = LocalCyberAutoAccent.current)
    // When the add-on already applies here, the glass hook draws the frame and applies the blur
    // and opacity. Draw the sample frame here only when the hook is off, so one frame shows.
    val hooked = cyberGlassActive(settings)
    val shape = RoundedCornerShape(geometry.cardRadiusDp.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .glass(
                fill = palette.surfaceContrast,
                shape = shape,
                elevation = 6.dp,
                opacityScale = if (hooked) 1f else style.opacity,
                blurScale = if (hooked) 1f else style.blur,
            )
            .then(
                if (hooked) {
                    Modifier
                } else {
                    Modifier.cyberOverlay(
                        style = style,
                        softGlow = !style.performance,
                        radiusDp = geometry.cardRadiusDp,
                    )
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text(
                text = "CYBER GLASS PREVIEW",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "GLASS BASE · ACCENT FRAME · HAZARD STRIPES",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
            )
        }
    }
}

/**
 * CONFIG > CYBER GLASS. Two separate toggles, both off by default, plus the accent, glass and
 * frame controls. Per-widget overrides live in the second card when desktop widgets exist.
 */
@Composable
fun CyberGlassConfigSection(
    settings: CyberGlassSettings,
    widgets: List<DesktopWidget>,
    onUpdate: (CyberGlassSettings) -> Unit,
    onImportWidgets: (List<DesktopWidget>) -> Unit = {},
    wallpaperBlur: Boolean = true,
    onWallpaperBlur: (Boolean) -> Unit = {},
) {
    var editingWidget by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var profileNote by remember { mutableStateOf<String?>(null) }
    var statusTick by remember { mutableStateOf(0) }
    val exportProfile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val text = CyberProfile.encode(settings, widgets)
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray())
                } != null
            }.getOrDefault(false)
            profileNote = if (ok) "PROFILE EXPORTED" else "EXPORT FAILED: NO FILE ACCESS"
        }
    }
    val importProfile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val imported = CyberProfile.decode(text)
            if (imported == null) {
                profileNote = "IMPORT FAILED: NOT A CYBER GLASS PROFILE"
            } else {
                onUpdate(imported.first)
                onImportWidgets(imported.second)
                profileNote = "PROFILE IMPORTED: SETTINGS AND ${imported.second.size} WIDGETS"
            }
        }
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { statusTick += 1 }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { statusTick += 1 }
    val notifyOk = remember(statusTick) { CyberAlarmScheduler.canPostNotifications(context) }
    val exactOk = remember(statusTick) { CyberAlarmScheduler.canScheduleExact(context) }
    Box {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CyberCard {
            CyberLabel("CYBER GLASS ADD-ON")
            CyberNote(
                "An optional add-on for the launcher and its Dex desktop mode. Both toggles are off " +
                    "by default, so everything looks and works as before. Glass stays the base: " +
                    "blur, translucency, a thin light edge and soft depth. The accent adds notched " +
                    "or angled frames, corner brackets and hazard stripes drawn with Canvas. One " +
                    "accent color per theme; the default is lime. Text stays readable on any wallpaper.",
            )
            Spacer(Modifier.height(10.dp))
            CyberToggleRow(label = "THEME ADD-ON", value = settings.themeOn) { on ->
                onUpdate(settings.copy(themeOn = on))
            }
            CyberToggleRow(label = "DESKTOP ADD-ON", value = settings.desktopOn) { on ->
                onUpdate(settings.copy(desktopOn = on))
            }
            Text(
                text = "THEME: ${if (settings.themeOn) "ON" else "OFF"} · DESKTOP: ${if (settings.desktopOn) "ON" else "OFF"}",
                color = LocalLynPalette.current.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            )
        }
        CyberCard {
            CyberLabel("WALLPAPER BLUR")
            CyberNote(
                "Separate from panel glass blur. Turn it off to keep the wallpaper crisp and sharp " +
                    "under the panels and icons. Panel glass blur and effect presets still work as before.",
            )
            Spacer(Modifier.height(10.dp))
            CyberToggleRow(label = "BLUR WALLPAPER", value = wallpaperBlur) { on ->
                onWallpaperBlur(on)
            }
            Text(
                text = if (wallpaperBlur) "WALLPAPER BLUR: ON" else "WALLPAPER BLUR: OFF · CRISP WALLPAPER",
                color = LocalLynPalette.current.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            )
        }
        CyberCard {
            CyberLabel("PNG DECORATIONS & FREE TEXT")
            CyberNote(
                "Borderless PNGs and free text live on a shared layer list between widgets and apps. " +
                    "On HOME tap the DECOR chip in the page bar. In desktop mode open the dock panel and tap " +
                    "EDIT DECORATIONS. Add PNG or TEXT, drag freely, pinch to resize, twist to rotate, then DONE " +
                    "to lock the layout. Text supports bundled open-license fonts, palette or custom color, " +
                    "outline, glow and vertical mode. Shared layers are saved per HOME page and orientation " +
                    "and separately for desktop mode.",
            )
        }
        CyberCard {
            CyberLabel("ACCENT & GLASS")
            CyberNote(
                "Controls for the add-on. They apply when a toggle above is on. AUTO takes one accent " +
                    "color from the wallpaper and keeps it readable with a contrast check, like the " +
                    "light text. Corner style and border decoration are drawn around every glass panel. " +
                    "Performance mode turns off live blur and uses solid translucent fills; AUTO " +
                    "PERFORMANCE also turns it on while the battery is low and not charging.",
            )
            Spacer(Modifier.height(10.dp))
            CyberLabel("ACCENT")
            CyberChips(CyberAccents.GLOBAL.map { CyberAccents.label(it) to (it == settings.accent) }) { index ->
                onUpdate(settings.copy(accent = CyberAccents.GLOBAL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberSliderRow(
                label = "BLUR STRENGTH",
                value = settings.blur,
                range = 0f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(blur = next)) }
            CyberSliderRow(
                label = "GLASS OPACITY",
                value = settings.opacity,
                range = 0.4f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(opacity = next)) }
            Spacer(Modifier.height(10.dp))
            CyberLabel("CORNER STYLE")
            CyberChips(CyberCorners.ALL.map { CyberCorners.label(it) to (it == settings.corner) }) { index ->
                onUpdate(settings.copy(corner = CyberCorners.ALL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberLabel("BORDER DECORATION")
            CyberChips(CyberBorders.ALL.map { CyberBorders.label(it) to (it == settings.border) }) { index ->
                onUpdate(settings.copy(border = CyberBorders.ALL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberToggleRow(label = "PERFORMANCE MODE", value = settings.performance) { on ->
                onUpdate(settings.copy(performance = on))
            }
            CyberToggleRow(label = "AUTO PERFORMANCE ON LOW BATTERY", value = settings.autoPerformance) { on ->
                onUpdate(settings.copy(autoPerformance = on))
            }
            Spacer(Modifier.height(4.dp))
            CyberGlassPreview(settings)
        }
        CyberCard {
            CyberLabel("SYSTEM ALARM")
            CyberNote(
                "Cyber alarm widgets also ring with an Android notification when LYN is in the background or " +
                    "the screen is off, with STOP and SNOOZE 5 MIN actions. Android 13 and newer need notification " +
                    "permission; Android 12 and newer need alarm access for exact timing. Without alarm access the " +
                    "ring can be a few minutes late. LYN does not show a full-screen alarm over the lock screen. " +
                    "The in-app ring stays as a fallback when notifications are blocked.",
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "NOTIFICATION: ${if (notifyOk) "ALLOWED" else "NOT ALLOWED"} · " +
                    "EXACT ALARMS: ${if (exactOk) "ALLOWED" else "NOT ALLOWED"}",
                color = LocalLynPalette.current.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            )
            Spacer(Modifier.height(8.dp))
            CyberChips(
                options = buildList {
                    add(
                        (if (Build.VERSION.SDK_INT >= 33 && !notifyOk) "ALLOW NOTIFICATIONS" else "NOTIFICATION SETTINGS") to false,
                    )
                    if (Build.VERSION.SDK_INT >= 31) add("ALARM ACCESS" to false)
                },
            ) { index ->
                if (Build.VERSION.SDK_INT >= 33 && !notifyOk && index == 0) {
                    runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
                } else if (index == 0) {
                    openCyberSystemScreen(context, Settings.ACTION_APP_NOTIFICATION_SETTINGS, context.packageName)
                } else {
                    openCyberSystemScreen(context, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, context.packageName)
                }
            }
        }
        CyberCard {
            CyberLabel("RADIAL MENU SLOTS")
            CyberNote(
                "Choose the actions that sit on the radial SHORTCUTS ring. Pinned dock apps come " +
                    "first, then these slots in order. Wi-Fi and Bluetooth open the Android panels, " +
                    "because a normal app cannot toggle them. Torch toggles the flashlight and stays " +
                    "on the ring. Volume raises media volume one step and wraps to zero at max. " +
                    "Brightness raises screen brightness one step when LYN has write access, else it " +
                    "opens display settings. Each new selection on the ring gives a light haptic tick.",
            )
            Spacer(Modifier.height(10.dp))
            val palette = LocalLynPalette.current
            val slots = settings.radialSlots
            if (slots.isEmpty()) {
                CyberNote(
                    "NO SLOTS CHOSEN. THE RING SHOWS PINNED APPS ONLY, OR THE DEFAULT SLOTS WHEN NO APPS ARE PINNED.",
                )
                Spacer(Modifier.height(8.dp))
            }
            slots.forEachIndexed { index, id ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceSecondary.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${index + 1} · ${CyberRadialSlots.label(id)}",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = CyberRadialSlots.hint(id),
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                        )
                    }
                    CyberSlotChip("UP", "Move ${CyberRadialSlots.label(id)} up") {
                        if (index > 0) {
                            val next = slots.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index - 1, moved)
                            onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(next)))
                        }
                    }
                    CyberSlotChip("DOWN", "Move ${CyberRadialSlots.label(id)} down") {
                        if (index < slots.lastIndex) {
                            val next = slots.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index + 1, moved)
                            onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(next)))
                        }
                    }
                    CyberSlotChip("X", "Remove ${CyberRadialSlots.label(id)}") {
                        onUpdate(
                            settings.copy(
                                radialSlots = slots.filterIndexed { i, _ -> i != index },
                            ),
                        )
                    }
                }
            }
            val unused = CyberRadialSlots.ALL.filter { it !in slots && slots.size < CyberRadialSlots.MAX }
            if (unused.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                CyberLabel("ADD SLOT")
                CyberChips(unused.map { CyberRadialSlots.label(it) to false }) { index ->
                    val id = unused.getOrNull(index)
                    if (id != null) {
                        onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(slots + id)))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "SLOTS ${slots.size}/${CyberRadialSlots.MAX}",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                CyberSlotChip("RESET SLOTS", "Reset radial slots to the defaults") {
                    onUpdate(settings.copy(radialSlots = CyberRadialSlots.DEFAULT))
                }
            }
        }
        CyberCard {
            CyberLabel("RADIAL MENU LOOK")
            CyberNote(
                "Choose the ring shape, opacity and size of the Cyber Glass radial menu. CIRCLE " +
                    "is the classic ring. HEXAGON and OCTAGON draw the ring, the guide lines and the " +
                    "center as a polygon. OPACITY fades the menu and its backdrop. SIZE scales the " +
                    "ring, its nodes and labels. Each new selection gives a light haptic tick and a " +
                    "short tech beep that follows the active SOUND STYLE.",
            )
            Spacer(Modifier.height(10.dp))
            CyberLabel("SHAPE")
            CyberChips(
                CyberRadialShapes.ALL.map { CyberRadialShapes.label(it) to (it == settings.radialShape) },
            ) { index ->
                onUpdate(settings.copy(radialShape = CyberRadialShapes.ALL[index]))
            }
            CyberSliderRow(
                label = "OPACITY",
                value = settings.radialOpacity,
                range = 0.35f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(radialOpacity = next)) }
            CyberSliderRow(
                label = "SIZE",
                value = settings.radialSize,
                range = 0.75f..1.35f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(radialSize = next)) }
        }
        CyberCard {
            CyberLabel("ADD-ON PROFILE")
            CyberNote(
                "Export or import the add-on settings, per-widget styles and desktop widget layout in one JSON " +
                    "file. Import replaces the add-on settings and the desktop widgets. A file that is not a " +
                    "Cyber Glass profile is refused.",
            )
            Spacer(Modifier.height(8.dp))
            CyberChips(listOf("EXPORT PROFILE" to false, "IMPORT PROFILE" to false)) { index ->
                if (index == 0) {
                    exportProfile.launch("lyn_cyber_glass_profile.json")
                } else {
                    importProfile.launch(arrayOf("application/json", "*/*"))
                }
            }
            profileNote?.let { note ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note,
                    color = LocalLynPalette.current.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                )
            }
        }
        CyberCard {
            CyberLabel("PER-WIDGET STYLE")
            CyberNote(
                "Give one desktop widget its own accent, corner, border, blur and opacity. " +
                    "A widget with no override follows the global controls above. You can also " +
                    "long press a desktop widget and tap CYBER STYLE.",
            )
            Spacer(Modifier.height(10.dp))
            if (widgets.isEmpty()) {
                CyberNote(
                    "No desktop widgets yet. Turn DESKTOP ADD-ON on, open Desktop Mode and tap ADD WIDGET.",
                )
            } else {
                val palette = LocalLynPalette.current
                widgets.forEach { widget ->
                    val style = settings.widgetStyles[widget.id] ?: CyberWidgetStyle.NONE
                    val shape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .navFocus(shape)
                            .clip(shape)
                            .background(palette.surfaceSecondary.copy(alpha = 0.16f))
                            .navClickable(onClickLabel = "Edit style for ${CyberWidgets.displayName(widget.type)}") {
                                editingWidget = widget.id
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = CyberWidgets.displayName(widget.type),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = if (style.isEmpty) "FOLLOW GLOBAL" else "CUSTOM",
                            color = if (style.isEmpty) palette.mutedText else palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
        }
        editingWidget?.let { id ->
            val widget = widgets.firstOrNull { it.id == id }
            if (widget == null) {
                LaunchedEffect(id) { editingWidget = null }
            } else {
                CyberWidgetStyleDialog(
                    widgetType = widget.type,
                    style = settings.widgetStyles[id] ?: CyberWidgetStyle.NONE,
                    global = settings,
                    onSave = { style ->
                        val next = settings.widgetStyles.toMutableMap()
                        if (style.isEmpty) next.remove(id) else next[id] = style
                        onUpdate(settings.copy(widgetStyles = next))
                        editingWidget = null
                    },
                    onDismiss = { editingWidget = null },
                )
            }
        }
    }
}

/** CONFIG > ADD-ONS: the list of optional built-in add-ons with their on/off chips. */
@Composable
fun AddonsConfigSection(
    settings: CyberGlassSettings,
    onUpdate: (CyberGlassSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CyberCard {
            CyberLabel("ADD-ONS")
            CyberNote(
                "Add-ons are optional extras built into LYN, not separate apps. Each add-on has its own " +
                    "on/off chips and its own settings section in CONFIG. While an add-on is off it does not " +
                    "change the launcher. New add-ons can use the same theme and desktop slots in later builds.",
            )
            Spacer(Modifier.height(10.dp))
            AddonCatalog.ALL.forEach { addon ->
                CyberLabel("${addon.name} · INSTALLED")
                CyberNote(addon.summary)
                Spacer(Modifier.height(8.dp))
                if (addon.id == AddonCatalog.CYBER_GLASS) {
                    CyberToggleRow(label = "THEME ADD-ON", value = settings.themeOn) { on ->
                        onUpdate(settings.copy(themeOn = on))
                    }
                    CyberToggleRow(label = "DESKTOP ADD-ON", value = settings.desktopOn) { on ->
                        onUpdate(settings.copy(desktopOn = on))
                    }
                    CyberNote("DETAILED SETTINGS ARE IN THE CYBER GLASS SECTION IN CONFIG.")
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

private fun openCyberSystemScreen(context: Context, action: String, packageName: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    } else {
        intent.data = Uri.parse("package:$packageName")
    }
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
