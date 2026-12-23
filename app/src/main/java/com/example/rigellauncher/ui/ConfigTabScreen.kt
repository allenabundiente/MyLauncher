package com.example.rigellauncher.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.plugin.FolderSpec
import com.example.rigellauncher.plugin.IconShapes
import com.example.rigellauncher.plugin.AppOverrides
import com.example.rigellauncher.plugin.RigelGeometry
import com.example.rigellauncher.plugin.RigelPalettes
import com.example.rigellauncher.plugin.WallpaperStyles
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette
import kotlin.math.roundToInt

/**
 * CONFIG tab: system links, design tweaks, wallpaper, packs (safe mode),
 * backup, folders, art image, volume and haptics.
 */
@Composable
fun ConfigTabScreen(
    state: LauncherUiState,
    apps: List<AppEntry>,
    viewModel: LauncherViewModel,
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
    val radius = geometry.cardRadiusDp.dp
    val context = LocalContext.current

    var folderDraft by remember { mutableStateOf<FolderDraft?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    val presets = remember { listOf(RigelPalettes.PACK to "PACK") + RigelPalettes.PRESETS.map { it.id to it.label } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Column {
                Text(
                    text = "CONFIG // TERMINAL",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "SYSTEM LINKS",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }

            ConfigRow(
                title = "DEFAULT LAUNCHER",
                description = "Set Rigel Bento Terminal as the home app.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_HOME_SETTINGS) },
            )

            ConfigRow(
                title = "NOTIFICATION ACCESS",
                description = "Lets the media card read the active music session.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
            )

            SectionLabel("DESIGN // THEME")

            ConfigCard {
                FieldLabel("PALETTE")
                ChipRow {
                    presets.forEach { (id, label) ->
                        PillChip(label = label, selected = state.design.preset == id) { viewModel.setPreset(id) }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("ICON SHAPE")
                ChipRow {
                    IconShapes.ALL.forEach { shape ->
                        PillChip(label = shape.uppercase(), selected = state.design.iconShape == shape) {
                            viewModel.setIconShape(shape)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("TABLET DOCK")
                ChipRow {
                    PillChip(
                        label = "RAIL",
                        selected = state.geometry.dockMode == RigelGeometry.DOCK_RAIL_LEFT,
                    ) { viewModel.setDockMode(RigelGeometry.DOCK_RAIL_LEFT) }
                    PillChip(
                        label = "SPLIT",
                        selected = state.geometry.dockMode == RigelGeometry.DOCK_BOTTOM_SPLIT,
                    ) { viewModel.setDockMode(RigelGeometry.DOCK_BOTTOM_SPLIT) }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "TABLETS ONLY. DEFAULT COMES FROM geometry.dockMode IN THE THEME PACK. PHONES USE THE SPLIT DOCK.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(6.dp))

                ConfigSlider(
                    label = "CARD RADIUS",
                    value = state.geometry.cardRadiusDp,
                    range = 0f..40f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setCardRadius,
                )
                ConfigSlider(
                    label = "GRID GAP",
                    value = state.geometry.gridGapDp,
                    range = 0f..28f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setGridGap,
                )
                ConfigSlider(
                    label = "BLUR STRENGTH",
                    value = state.geometry.glassBlur,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassBlur,
                )
                ConfigSlider(
                    label = "GLASS TINT",
                    value = state.geometry.glassTint,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassTint,
                )
                ConfigSlider(
                    label = "GLASS OPACITY",
                    value = state.geometry.glassOpacity,
                    range = 0.4f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassOpacity,
                )
                ConfigSlider(
                    label = "BORDER WIDTH",
                    value = state.geometry.borderWidthDp,
                    range = 0f..3f,
                    format = { "${(it * 10).roundToInt() / 10f} DP" },
                    onCommit = viewModel::setBorderWidth,
                )
                ConfigSlider(
                    label = "SHADOW DEPTH",
                    value = state.geometry.shadowScale,
                    range = 0f..2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setShadowScale,
                )
            }

            SectionLabel("WALLPAPER")

            ConfigCard {
                FieldLabel("STYLE")
                ChipRow {
                    WallpaperStyles.ALL.forEach { style ->
                        PillChip(label = style.uppercase(), selected = state.design.wallpaperStyle == style) {
                            viewModel.setWallpaperStyle(style)
                        }
                    }
                }
                ConfigSlider(
                    label = "STRENGTH",
                    value = state.design.wallpaperStrength,
                    range = 0.15f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setWallpaperStrength,
                )
                if (state.design.wallpaperStyle == WallpaperStyles.CUSTOM) {
                    Text(
                        text = if (state.wallpaperPath != null) {
                            "CUSTOM IMAGE SET. THE LAUNCHER KEEPS A COPY."
                        } else {
                            "NO CUSTOM IMAGE YET. PICK ONE BELOW."
                        },
                        color = palette.surfaceSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                PillButton(
                    label = "PICK WALLPAPER IMAGE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onPickWallpaper,
                )
            }

            SectionLabel("ARTIFACT IMAGE")

            ConfigRow(
                title = "IMAGE PICKER",
                description = "Pick the image for the ARTIFACT_04 card. The launcher saves a copy.",
                actionLabel = "PICK",
                radiusDp = geometry.cardRadiusDp,
                onClick = onPickArt,
            )

            if (state.artPath != null) {
                ConfigRow(
                    title = "REMOVE ART",
                    description = "Clear the picked image and show the placeholder again.",
                    actionLabel = "REMOVE",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = viewModel::onRemoveArt,
                )
            }

            SectionLabel("PACKS // SAFE MODE")

            ConfigCard {
                FieldLabel("ACTIVE PACK FILES")
                state.packFiles.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = "${file.source} · ${file.sizeBytes} B · #${file.fingerprint}",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (file.source == "IMPORTED") {
                            PillButton(
                                label = "REMOVE",
                                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                                fg = palette.accentRose,
                            ) { viewModel.removePack(file.name) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "PACKS ARE DATA ONLY. NO CODE RUNS. EVERY VALUE IS CLAMPED. " +
                        "FINGERPRINT = SHA-256, FIRST 8 HEX DIGITS.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }

            ConfigRow(
                title = "PACK IMPORT",
                description = "Load launcher_theme, launcher_layout and sound JSON files, or a zip of them.",
                actionLabel = "IMPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportPack,
            )

            ConfigRow(
                title = "RESET TO DEFAULTS",
                description = "Remove imported packs, folder edits, wallpaper, design changes and sound settings. Art stays.",
                actionLabel = "RESET",
                radiusDp = geometry.cardRadiusDp,
                onClick = { confirmReset = true },
            )

            ConfigCard {
                FieldLabel("LAST MESSAGE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.message ?: "Bad pack values fall back to the defaults. Packs never run code.",
                    color = palette.surfaceSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }

            SectionLabel("BACKUP")

            ConfigRow(
                title = "EXPORT BACKUP",
                description = "Saves packs, folders, design and sound settings to one JSON file. Art images stay on this phone.",
                actionLabel = "EXPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onExportBackup,
            )

            ConfigRow(
                title = "IMPORT BACKUP",
                description = "Restores a Rigel backup file. Bad files are rejected before any change.",
                actionLabel = "LOAD",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportBackup,
            )

            SectionLabel("FOLDERS")

            ConfigCard {
                FieldLabel("HOME FOLDERS // ${state.folders.size} OF 8")
                state.folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.title,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "${folder.packages.size.toString().padStart(2, '0')} APPS · ${folder.accentKey.uppercase()}",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                            )
                        }
                        PillButton(
                            label = "EDIT",
                            bg = palette.accentCoral,
                            fg = palette.bg,
                        ) {
                            folderDraft = FolderDraft(folder.id, folder.title, folder.accentKey, folder.packages, false)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (state.folders.size < 8) {
                    PillButton(
                        label = "+ ADD FOLDER",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                    ) { folderDraft = newFolderDraft(state.folders) }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = "Folder edits save to launcher_layout_user.json and beat the pack layout. " +
                        "Dock pins still come from the pack.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }

            val hiddenApps = state.appOverrides.filterValues { it.hidden }
            SectionLabel("HIDDEN APPS // ${hiddenApps.size}")

            ConfigCard {
                if (hiddenApps.isEmpty()) {
                    Text(
                        text = "NO HIDDEN APPS. LONG PRESS AN APP ICON TO HIDE, RENAME OR PIN IT.",
                        color = palette.surfaceSecondary,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )
                } else {
                    hiddenApps.forEach { (key, override) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = override.label ?: override.name ?: key.substringBefore('/'),
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = key,
                                    color = palette.surfaceSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            PillButton(
                                label = "UNHIDE",
                                bg = palette.accentCoral,
                                fg = palette.bg,
                            ) {
                                viewModel.setAppHidden(
                                    packageName = AppOverrides.keyPackage(key),
                                    activityName = AppOverrides.keyActivity(key),
                                    displayName = override.name ?: override.label ?: "",
                                    hidden = false,
                                )
                            }
                        }
                    }
                }
            }

            SectionLabel("SOUND // FEEDBACK")

            ConfigCard {
                ConfigSlider(
                    label = "VOLUME",
                    value = state.soundVolume,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setVolume,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.setHaptics(!state.hapticsEnabled) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HAPTICS",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Short tick on dock, folder, media and game taps.",
                            color = palette.surfaceSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Switch(
                        checked = state.hapticsEnabled,
                        onCheckedChange = viewModel::setHaptics,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.accentCoral,
                            checkedTrackColor = palette.accentCoral.copy(alpha = 0.4f),
                            uncheckedThumbColor = palette.surfaceSecondary,
                            uncheckedTrackColor = palette.surfaceSecondary.copy(alpha = 0.25f),
                        ),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        folderDraft?.let { draft ->
            FolderEditorDialog(
                draft = draft,
                installedApps = apps,
                canDelete = !draft.isNew && state.folders.size > 1,
                onDismiss = { folderDraft = null },
                onSave = { folder ->
                    val list = if (draft.isNew) {
                        state.folders + folder
                    } else {
                        state.folders.map { if (it.id == folder.id) folder else it }
                    }
                    viewModel.saveFolders(list)
                    folderDraft = null
                },
                onDelete = {
                    viewModel.saveFolders(state.folders.filter { it.id != draft.id })
                    folderDraft = null
                },
            )
        }

        if (confirmReset) {
            ConfirmDialog(
                title = "RESET TO DEFAULTS?",
                body = "Imported packs, folder edits, wallpaper, design changes and sound settings go back to the defaults. This cannot be undone.",
                confirmLabel = "RESET",
                onDismiss = { confirmReset = false },
                onConfirm = {
                    confirmReset = false
                    viewModel.resetToDefaults()
                },
            )
        }
    }
}

// ---- dialogs ----

private data class FolderDraft(
    val id: String,
    val title: String,
    val accent: String,
    val packages: List<String>,
    val isNew: Boolean,
)

private fun newFolderDraft(existing: List<FolderSpec>): FolderDraft {
    var n = System.currentTimeMillis() % 2_176_782_336L
    var id: String
    do {
        id = "folder_" + n.toString(36)
        n += 1
    } while (existing.any { it.id == id })
    return FolderDraft(id = id, title = "", accent = "coral", packages = emptyList(), isNew = true)
}

@Composable
private fun FolderEditorDialog(
    draft: FolderDraft,
    installedApps: List<AppEntry>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (FolderSpec) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    var title by remember(draft.id) { mutableStateOf(draft.title) }
    var accent by remember(draft.id) { mutableStateOf(draft.accent) }
    var selected by remember(draft.id) { mutableStateOf(draft.packages.toSet()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = if (draft.isNew) "NEW FOLDER" else "EDIT FOLDER",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel("TITLE")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "FOLDER NAME",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { raw ->
                        title = raw.filter { !it.isISOControl() }.take(20)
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
                        .semantics { contentDescription = "Folder title" },
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("ACCENT")
            ChipRow {
                listOf("coral", "amber", "rose").forEach { key ->
                    PillChip(label = key.uppercase(), selected = accent == key) { accent = key }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("APPS // ${selected.size} OF 12")
            if (installedApps.isEmpty()) {
                Text(
                    text = "NO INSTALLED APPS FOUND",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    installedApps.forEach { app ->
                        val checked = app.packageName in selected
                        val icon = rememberAppIcon(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { this.selected = checked }
                                .clickable(onClickLabel = if (checked) "Remove ${app.label}" else "Add ${app.label}") {
                                    selected = when {
                                        checked -> selected - app.packageName
                                        selected.size >= 12 -> selected
                                        else -> selected + app.packageName
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(iconShape)
                                    .background(palette.surfacePrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = palette.textOnLight,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                color = if (checked) palette.textOnDark else palette.surfaceSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (checked) "OK" else "ADD",
                                color = if (checked) palette.accentAmber else palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canDelete) {
                    PillButton(
                        label = "DELETE",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.accentRose,
                        onClick = onDelete,
                    )
                }
                Spacer(Modifier.weight(1f))
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = "SAVE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    enabled = selected.isNotEmpty(),
                ) {
                    val cleanTitle = title.trim().uppercase().take(20).ifBlank {
                        draft.id.removePrefix("folder_").replace('_', ' ').uppercase().take(20)
                    }
                    onSave(
                        FolderSpec(
                            id = draft.id,
                            title = cleanTitle.ifBlank { "FOLDER" },
                            accentKey = accent,
                            packages = installedApps
                                .filter { it.packageName in selected }
                                .map { it.packageName }
                                .distinct()
                                .take(12),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = confirmLabel,
                    bg = palette.accentRose,
                    fg = palette.bg,
                    onClick = onConfirm,
                )
            }
        }
    }
}

// ---- building blocks ----

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalRigelPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun ConfigCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(18.dp),
        content = content,
    )
}

@Composable
private fun FieldLabel(text: String) {
    val palette = LocalRigelPalette.current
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
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalRigelPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .clickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.2f))
            .clickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) fg else fg.copy(alpha = 0.4f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    val palette = LocalRigelPalette.current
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
            .semantics { contentDescription = label },
    )
}

@Composable
private fun ConfigRow(
    title: String,
    description: String,
    actionLabel: String,
    radiusDp: Float,
    onClick: () -> Unit,
) {
    val palette = LocalRigelPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radiusDp.dp))
            .clickable(onClickLabel = title) { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentCoral)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Opens a system settings page. Falls back to the top-level settings page. */
private fun openSystemSettings(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
