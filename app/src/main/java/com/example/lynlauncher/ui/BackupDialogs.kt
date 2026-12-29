package com.example.lynlauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.BackupMediaOptions
import com.example.lynlauncher.plugin.BackupPreview
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/** Lets the user pick optional media before exporting a profile. */
@Composable
internal fun BackupExportDialog(
    heroCount: Int,
    webIconCount: Int,
    hasIntroVideo: Boolean,
    onDismiss: () -> Unit,
    onExport: (BackupMediaOptions) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    var includeHero by remember { mutableStateOf(heroCount > 0) }
    var includeIcons by remember { mutableStateOf(webIconCount > 0) }
    var includeVideo by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "EXPORT PROFILE",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Text(
                text = "Setup and packs always save. Pick extra media to include.",
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            CleanToggle(
                title = "HERO ART",
                description = if (heroCount > 0) "$heroCount images" else "No hero art on this phone",
                checked = includeHero && heroCount > 0,
                onChange = { includeHero = it },
            )
            CleanToggle(
                title = "WEB APP ICONS",
                description = if (webIconCount > 0) "$webIconCount saved icons" else "No saved web icons",
                checked = includeIcons && webIconCount > 0,
                onChange = { includeIcons = it },
            )
            CleanToggle(
                title = "INTRO VIDEO",
                description = if (hasIntroVideo) "Up to 40 MB" else "No intro video on this phone",
                checked = includeVideo && hasIntroVideo,
                onChange = { includeVideo = it },
            )
            Text(
                text = "Media makes the file larger. Max profile size: 72 MB.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 12.sp,
            )
            Spacer(Modifier.height(2.dp))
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
                    label = "EXPORT",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = {
                        onExport(
                            BackupMediaOptions(
                                heroArts = includeHero && heroCount > 0,
                                webIcons = includeIcons && webIconCount > 0,
                                introVideo = includeVideo && hasIntroVideo,
                            ),
                        )
                    },
                )
            }
        }
    }
}

/** Shows what a picked profile contains before it replaces current data. */
@Composable
internal fun BackupPreviewDialog(
    preview: BackupPreview,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp)
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (preview.legacy) "RESTORE OLD BACKUP?" else "RESTORE PROFILE?",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Text(
                text = "This replaces your current setup. Current data changes only after you confirm.",
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(2.dp))
            PreviewLine("PACK FILES", preview.packCount.toString())
            PreviewLine("HOME FOLDERS", if (preview.hasUserFolders) "INCLUDED" else "NOT INCLUDED")
            PreviewLine("HOME LAYOUTS", preview.homePageCount.toString())
            PreviewLine("CUSTOM THEMES", preview.customThemeCount.toString())
            PreviewLine("WEB APPS", preview.webAppCount.toString())
            PreviewLine("WALLPAPER IMAGE", if (preview.hasWallpaper) "INCLUDED" else "NOT INCLUDED")
            PreviewLine("HERO ART", preview.heroArtCount.toString())
            PreviewLine("WEB APP ICONS", preview.webIconCount.toString())
            PreviewLine("INTRO VIDEO", if (preview.introVideoIncluded) "INCLUDED" else "NOT INCLUDED")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Media not in the file keeps the copy on this phone.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 12.sp,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onCancel,
                )
                PillButton(
                    label = "REPLACE SETUP",
                    bg = palette.accentRose,
                    fg = palette.bg,
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun PreviewLine(label: String, value: String) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceSecondary.copy(alpha = 0.14f), RoundedCornerShape(8.dp), blur = false)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.5.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
        )
    }
}
