package com.example.lynlauncher.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * First-run guide. Pick a theme, restore a backup or set LYN as home.
 * Skip keeps the working default layout. Every choice can be changed later in CONFIG.
 */
@Composable
internal fun FirstRunSetupDialog(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onSetHome: () -> Unit,
    onRestoreBackup: () -> Unit,
    onSkip: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onSkip) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "WELCOME TO LYN",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "Three short steps. Everything can change later in CONFIG.",
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )

            StepTitle("1 · PICK A THEME")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LynPalettes.PRESETS.forEach { preset ->
                    PillChip(
                        label = preset.label,
                        selected = state.design.preset == preset.id,
                        onClick = { viewModel.setPreset(preset.id) },
                    )
                }
            }

            StepTitle("2 · RESTORE A BACKUP")
            Text(
                text = "Have a LYN profile file? Pick it now. You see a preview before it replaces data.",
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            PillButton(
                label = "RESTORE BACKUP",
                bg = palette.surfaceSecondary.copy(alpha = 0.28f),
                fg = palette.textOnDark,
                onClick = onRestoreBackup,
            )

            StepTitle("3 · SET LYN AS HOME")
            Text(
                text = "The HOME button and the tablet start button open LYN.",
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            PillButton(
                label = "SET AS HOME",
                bg = palette.accentAmber,
                fg = palette.bg,
                onClick = onSetHome,
            )

            Text(
                text = "If you skip, the default layout stays ready to use.",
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
                    label = "SKIP",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onSkip,
                )
                PillButton(
                    label = "START USING LYN",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onSkip,
                )
            }
        }
    }
}

@Composable
private fun StepTitle(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentCoral,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp,
    )
}
