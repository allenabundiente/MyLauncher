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
import com.example.lynlauncher.ui.SettingsCard
import com.example.lynlauncher.ui.SettingsChipOptions
import com.example.lynlauncher.ui.SettingsChipRow
import com.example.lynlauncher.ui.SettingsChoiceChip
import com.example.lynlauncher.ui.SettingsFieldLabel
import com.example.lynlauncher.ui.SettingsNote
import com.example.lynlauncher.ui.SettingsSectionTitle
import com.example.lynlauncher.ui.SettingsSliderRow
import com.example.lynlauncher.ui.SettingsToggleRow
import com.example.lynlauncher.ui.glass
import com.example.lynlauncher.ui.navClickable
import com.example.lynlauncher.ui.navFocus
import com.example.lynlauncher.ui.navSlider

/** Live sample of the Cyber Glass look: glass base, accent edge, notched frame and hazard stripes. */
@Composable
internal fun CyberGlassPreview(settings: CyberGlassSettings, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val desktopScope = LocalCyberDesktopScope.current
    val wallpaperAccents = LocalCyberWallpaperAccents.current
    val fallbackAccent = LocalCyberAutoAccent.current
    val style = settings.surfaceFor(
        autoAccent = wallpaperAccents?.auto ?: fallbackAccent,
        desktop = desktopScope,
        contrastAccent = wallpaperAccents?.contrast ?: fallbackAccent,
        wallpaperBrightness = wallpaperAccents?.brightness,
    )
    val previewPalette = cyberPalette(
        palette,
        settings.accent,
        desktop = desktopScope,
        accentOverride = LocalCyberAutoAccent.current,
        glassId = settings.glassColor,
        wallpaperBrightness = wallpaperAccents?.brightness,
    )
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
                fill = previewPalette.surfaceContrast,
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
                color = previewPalette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "GLASS BASE · ACCENT FRAME · HAZARD STRIPES",
                color = previewPalette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
            )
        }
    }
}

/** Accent and glass color pickers, with preset swatches, CONTRAST, AUTO and custom RGB colors. */
@Composable
private fun CyberColorControls(
    settings: CyberGlassSettings,
    onUpdate: (CyberGlassSettings) -> Unit,
) {
    val wallpaperBrightness = LocalCyberWallpaperAccents.current?.brightness
    // Show the saved custom color first, so a profile import or reopen shows the right swatch.
    var accentCustomLast by remember { mutableStateOf(CyberAccents.DEFAULT_CUSTOM) }
    var glassCustomLast by remember { mutableStateOf(CyberGlassColors.DEFAULT_CUSTOM) }
    val accentCustomHex = CyberAccents.customHex(settings.accent) ?: accentCustomLast
    val glassCustomHex = CyberGlassColors.customHex(settings.glassColor) ?: glassCustomLast
    SettingsChipRow(label = "ACCENT", value = CyberAccents.label(settings.accent)) {
        CyberAccents.GLOBAL.forEach { id ->
            SettingsChoiceChip(
                label = CyberAccents.label(id),
                selected = id == settings.accent,
                swatch = if (id == CyberAccents.CONTRAST || id == CyberAccents.AUTO) {
                    null
                } else {
                    CyberAccents.color(id)
                },
            ) { onUpdate(settings.copy(accent = id)) }
        }
        SettingsChoiceChip(
            label = "CUSTOM",
            selected = CyberAccents.isCustom(settings.accent),
            swatch = CyberAccents.color(CyberAccents.custom(accentCustomHex)),
            description = "Custom accent color",
        ) {
            onUpdate(settings.copy(accent = CyberAccents.custom(accentCustomHex)))
        }
    }
    if (CyberAccents.isCustom(settings.accent)) {
        val channels = CyberAccents.customChannels(settings.accent) ?: Triple(255, 61, 139)
        val red = channels.first
        val green = channels.second
        val blue = channels.third
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "ACCENT RED",
            value = red.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberAccents.customFromChannels(value.toInt(), green, blue)
            accentCustomLast = CyberAccents.customHex(next) ?: accentCustomHex
            onUpdate(settings.copy(accent = next))
        }
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "ACCENT GREEN",
            value = green.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberAccents.customFromChannels(red, value.toInt(), blue)
            accentCustomLast = CyberAccents.customHex(next) ?: accentCustomHex
            onUpdate(settings.copy(accent = next))
        }
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "ACCENT BLUE",
            value = blue.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberAccents.customFromChannels(red, green, value.toInt())
            accentCustomLast = CyberAccents.customHex(next) ?: accentCustomHex
            onUpdate(settings.copy(accent = next))
        }
    }
    Spacer(Modifier.height(10.dp))
    SettingsChipRow(label = "GLASS COLOR", value = CyberGlassColors.label(settings.glassColor)) {
        CyberGlassColors.ALL.forEach { id ->
            SettingsChoiceChip(
                label = CyberGlassColors.label(id),
                selected = id == settings.glassColor,
                swatch = CyberGlassColors.panel(id, wallpaperBrightness = wallpaperBrightness),
            ) { onUpdate(settings.copy(glassColor = id)) }
        }
        SettingsChoiceChip(
            label = "CUSTOM",
            selected = CyberGlassColors.isCustom(settings.glassColor),
            swatch = CyberGlassColors.panel(CyberGlassColors.custom(glassCustomHex)),
            description = "Custom glass color",
        ) {
            onUpdate(settings.copy(glassColor = CyberGlassColors.custom(glassCustomHex)))
        }
    }
    if (CyberGlassColors.isCustom(settings.glassColor)) {
        val channels = CyberGlassColors.customChannels(settings.glassColor) ?: Triple(28, 42, 58)
        val red = channels.first
        val green = channels.second
        val blue = channels.third
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "GLASS RED",
            value = red.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberGlassColors.customFromChannels(value.toInt(), green, blue)
            glassCustomLast = CyberGlassColors.customHex(next) ?: glassCustomHex
            onUpdate(settings.copy(glassColor = next))
        }
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "GLASS GREEN",
            value = green.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberGlassColors.customFromChannels(red, value.toInt(), blue)
            glassCustomLast = CyberGlassColors.customHex(next) ?: glassCustomHex
            onUpdate(settings.copy(glassColor = next))
        }
        Spacer(Modifier.height(6.dp))
        SettingsSliderRow(
            label = "GLASS BLUE",
            value = blue.toFloat(),
            range = 0f..255f,
            format = { it.toInt().toString() },
            live = true,
        ) { value ->
            val next = CyberGlassColors.customFromChannels(red, green, value.toInt())
            glassCustomLast = CyberGlassColors.customHex(next) ?: glassCustomHex
            onUpdate(settings.copy(glassColor = next))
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
        SettingsCard {
            SettingsSectionTitle("CYBER GLASS ADD-ON")
            SettingsNote(
                "Optional accents for the launcher and desktop mode. Both toggles are off by default.",
            )
            Spacer(Modifier.height(10.dp))
            SettingsToggleRow(label = "THEME ADD-ON", on = settings.themeOn) { on ->
                onUpdate(settings.copy(themeOn = on))
            }
            SettingsToggleRow(label = "DESKTOP ADD-ON", on = settings.desktopOn) { on ->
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
        SettingsCard {
            SettingsSectionTitle("WALLPAPER BLUR")
            SettingsNote(
                "Separate from panel blur. OFF keeps wallpaper crisp.",
            )
            Spacer(Modifier.height(10.dp))
            SettingsToggleRow(label = "BLUR WALLPAPER", on = wallpaperBlur) { on ->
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
        SettingsCard {
            SettingsSectionTitle("PNG DECORATIONS & FREE TEXT")
            SettingsNote(
                "Tap DECOR on HOME, or EDIT DECORATIONS in the desktop LYN menu. Add PNG or TEXT, then DONE to lock.",
            )
        }
        SettingsCard {
            SettingsSectionTitle("ACCENT & GLASS")
            SettingsNote(
                "Accent, glass color, blur, corner and border for the add-on. CONTRAST picks colors that stand out from the wallpaper.",
            )
            Spacer(Modifier.height(10.dp))
            CyberColorControls(settings, onUpdate)
            Spacer(Modifier.height(6.dp))
            SettingsSliderRow(
                label = "BLUR STRENGTH",
                value = settings.blur,
                range = 0f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(blur = next)) }
            Spacer(Modifier.height(6.dp))
            SettingsSliderRow(
                label = "GLASS OPACITY",
                value = settings.opacity,
                range = 0.4f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(opacity = next)) }
            Spacer(Modifier.height(10.dp))
            SettingsChipRow(label = "CORNER STYLE") {
                CyberCorners.ALL.forEach { id ->
                    SettingsChoiceChip(
                        label = CyberCorners.label(id),
                        selected = id == settings.corner,
                    ) { onUpdate(settings.copy(corner = id)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            SettingsChipRow(label = "BORDER DECORATION") {
                CyberBorders.ALL.forEach { id ->
                    SettingsChoiceChip(
                        label = CyberBorders.label(id),
                        selected = id == settings.border,
                    ) { onUpdate(settings.copy(border = id)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            SettingsToggleRow(label = "PERFORMANCE MODE", on = settings.performance) { on ->
                onUpdate(settings.copy(performance = on))
            }
            SettingsToggleRow(label = "AUTO PERFORMANCE ON LOW BATTERY", on = settings.autoPerformance) { on ->
                onUpdate(settings.copy(autoPerformance = on))
            }
            Spacer(Modifier.height(4.dp))
            CyberGlassPreview(settings)
        }
        SettingsCard {
            SettingsSectionTitle("SYSTEM ALARM")
            SettingsNote(
                "Alarms ring with a notification in the background. Android 13+ needs notification permission.",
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
            SettingsChipOptions(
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
        SettingsCard {
            SettingsSectionTitle("RADIAL MENU SLOTS")
            SettingsNote(
                "Actions on the radial ring, after pinned dock apps.",
            )
            Spacer(Modifier.height(10.dp))
            val palette = LocalLynPalette.current
            val slots = settings.radialSlots
            if (slots.isEmpty()) {
                SettingsNote(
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
                    SettingsChoiceChip(
                        label = "UP",
                        selected = false,
                        description = "Move ${CyberRadialSlots.label(id)} up",
                    ) {
                        if (index > 0) {
                            val next = slots.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index - 1, moved)
                            onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(next)))
                        }
                    }
                    SettingsChoiceChip(
                        label = "DOWN",
                        selected = false,
                        description = "Move ${CyberRadialSlots.label(id)} down",
                    ) {
                        if (index < slots.lastIndex) {
                            val next = slots.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index + 1, moved)
                            onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(next)))
                        }
                    }
                    SettingsChoiceChip(
                        label = "X",
                        selected = false,
                        description = "Remove ${CyberRadialSlots.label(id)}",
                    ) {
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
                SettingsChipRow(label = "ADD SLOT") {
                    unused.forEach { id ->
                        SettingsChoiceChip(label = CyberRadialSlots.label(id), selected = false) {
                            onUpdate(settings.copy(radialSlots = CyberRadialSlots.cleanList(slots + id)))
                        }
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
                SettingsChoiceChip(
                    label = "RESET SLOTS",
                    selected = false,
                    description = "Reset radial slots to the defaults",
                ) {
                    onUpdate(settings.copy(radialSlots = CyberRadialSlots.DEFAULT))
                }
            }
        }
        SettingsCard {
            SettingsSectionTitle("RADIAL MENU LOOK")
            SettingsNote(
                "Shape, opacity and size of the radial menu.",
            )
            Spacer(Modifier.height(10.dp))
            SettingsChipRow(label = "SHAPE") {
                CyberRadialShapes.ALL.forEach { id ->
                    SettingsChoiceChip(
                        label = CyberRadialShapes.label(id),
                        selected = id == settings.radialShape,
                    ) { onUpdate(settings.copy(radialShape = id)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            SettingsSliderRow(
                label = "OPACITY",
                value = settings.radialOpacity,
                range = 0.35f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(radialOpacity = next)) }
            Spacer(Modifier.height(6.dp))
            SettingsSliderRow(
                label = "SIZE",
                value = settings.radialSize,
                range = 0.75f..1.35f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(radialSize = next)) }
        }
        SettingsCard {
            SettingsSectionTitle("ADD-ON PROFILE")
            SettingsNote(
                "Export or import add-on settings and desktop widgets.",
            )
            Spacer(Modifier.height(8.dp))
            SettingsChipOptions(listOf("EXPORT PROFILE" to false, "IMPORT PROFILE" to false)) { index ->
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
        SettingsCard {
            SettingsSectionTitle("PER-WIDGET STYLE")
            SettingsNote(
                "Per-widget accent, corner, border, blur and opacity.",
            )
            Spacer(Modifier.height(10.dp))
            if (widgets.isEmpty()) {
                SettingsNote(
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
        SettingsCard {
            SettingsSectionTitle("ADD-ONS")
            SettingsNote(
                "Built-in extras. Each has its own switches in CONFIG.",
            )
            Spacer(Modifier.height(10.dp))
            AddonCatalog.ALL.forEach { addon ->
                SettingsFieldLabel("${addon.name} · INSTALLED")
                SettingsNote(addon.summary)
                Spacer(Modifier.height(8.dp))
                if (addon.id == AddonCatalog.CYBER_GLASS) {
                    SettingsToggleRow(label = "THEME ADD-ON", on = settings.themeOn) { on ->
                        onUpdate(settings.copy(themeOn = on))
                    }
                    SettingsToggleRow(label = "DESKTOP ADD-ON", on = settings.desktopOn) { on ->
                        onUpdate(settings.copy(desktopOn = on))
                    }
                    SettingsNote("SETTINGS ARE IN THE CYBER GLASS SECTION.")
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
