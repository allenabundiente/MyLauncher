package com.example.lynlauncher.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.LynDesign
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynPalette
import kotlin.math.roundToInt

/**
 * Wallpaper settings opened from the desktop LYN dock menu.
 * It edits the shared wallpaper used behind HOME and desktop mode: style, strength, blur and image.
 */
@Composable
internal fun DesktopWallpaperDialog(
    design: LynDesign,
    wallpaperPath: String?,
    onPickImage: () -> Unit,
    onSetStyle: (String) -> Unit,
    onSetStrength: (Float) -> Unit,
    onSetBlur: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val style = WallpaperStyles.clean(design.wallpaperStyle)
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
                        text = "WALLPAPER",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "STYLE, STRENGTH, IMAGE AND BLUR",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp,
                    )
                }
                DesktopCloseChip(onClick = onDismiss)
            }
            DesktopMenuDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesktopSettingsSection("STYLE")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WallpaperStyles.ALL.forEach { option ->
                        DesktopSettingsChoiceChip(
                            label = option.uppercase(),
                            selected = style == option,
                            onClick = { onSetStyle(option) },
                        )
                    }
                }
                DesktopSettingsSlider(
                    label = "STRENGTH",
                    value = design.wallpaperStrength,
                    range = 0.15f..1f,
                    format = { "${(it * 100f).roundToInt()}%" },
                    onCommit = onSetStrength,
                )
                DesktopSettingsSection("WALLPAPER BLUR")
                DesktopSettingsToggle(
                    label = "BLUR WALLPAPER",
                    on = design.wallpaperBlur,
                ) { onSetBlur(it) }
                Text(
                    text = "OFF keeps wallpaper crisp. Panel blur stays.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                )
                DesktopSettingsSection("CUSTOM IMAGE")
                Text(
                    text = when {
                        style == WallpaperStyles.CUSTOM && wallpaperPath != null ->
                            "CUSTOM IMAGE SET."
                        style == WallpaperStyles.CUSTOM ->
                            "NO CUSTOM IMAGE YET."
                        else ->
                            "PICKING AN IMAGE USES CUSTOM STYLE."
                    },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                )
                PillButton(
                    label = if (style == WallpaperStyles.CUSTOM && wallpaperPath != null) {
                        "CHANGE WALLPAPER IMAGE"
                    } else {
                        "PICK WALLPAPER IMAGE"
                    },
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onPickImage,
                )
            }
            DesktopMenuDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                DesktopTextChip(label = "DONE", enabled = true, onClick = onDismiss)
            }
        }
    }
}
