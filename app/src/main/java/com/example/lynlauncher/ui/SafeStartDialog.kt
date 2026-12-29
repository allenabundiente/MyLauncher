package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Shown when the last launch with desktop mode on crashed before its first frame.
 * LYN opens in normal mode and lets the user retry desktop mode, open settings,
 * share the saved crash log, or stay in normal mode.
 */
@Composable
internal fun LaunchRecoveryDialog(
    crashLog: String?,
    onEnableDesktop: () -> Unit,
    onOpenConfig: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), elevation = 24.dp, blur = false)
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "DESKTOP MODE DID NOT OPEN",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Text(
                text = "LYN crashed when it started in desktop mode, so it opened in normal mode this time. " +
                    "Your settings and layout are still saved.",
                color = palette.textOnDark,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            if (crashLog != null) {
                Text(
                    text = "LAST CRASH LOG SAVED",
                    color = palette.accentCoral,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = crashLog.trim().lineSequence().toList().takeLast(5).joinToString("\n"),
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 86.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                        .padding(8.dp),
                )
            }
            RecoveryButton(
                label = "TURN DESKTOP MODE ON AGAIN",
                bg = palette.accentCoral,
                fg = palette.bg,
                onClick = onEnableDesktop,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RecoveryButton(
                    label = "OPEN CONFIG",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.accentAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenConfig,
                )
                if (crashLog != null) {
                    RecoveryButton(
                        label = "SHARE CRASH LOG",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.accentAmber,
                        modifier = Modifier.weight(1f),
                        onClick = onShare,
                    )
                }
            }
            RecoveryButton(
                label = "STAY IN NORMAL MODE",
                bg = Color.Transparent,
                fg = palette.mutedText,
                onClick = onDismiss,
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun RecoveryButton(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}
