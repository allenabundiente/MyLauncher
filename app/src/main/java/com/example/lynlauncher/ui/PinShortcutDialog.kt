package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.data.WebPinRequest
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Confirm dialog for a browser "Add to home screen" request.
 * LYN pins the shortcut only after the user taps ADD. CANCEL leaves it unpinned.
 * The request is already checked by [WebApps.readPinRequest].
 */
@Composable
fun PinShortcutDialog(
    request: WebPinRequest,
    busy: Boolean,
    note: String?,
    onDismiss: () -> Unit,
    onAccept: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = "ADD WEB APP?",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${request.browserName.uppercase()} WANTS TO ADD \"${request.label}\" AS A WEB APP.",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            request.link?.let { url ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = url,
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    request.listFull ->
                        "WEB APP LIMIT REACHED (${WebApps.MAX_APPS}). REMOVE ONE IN CONFIG > WEB APPS FIRST."
                    request.alreadyAdded ->
                        "THIS SHORTCUT IS ALREADY IN WEB APPS. ALLOW IT TO PIN IT AGAIN."
                    else ->
                        "LYN PINS THE SHORTCUT AND SHOWS IT IN APPS, FOLDERS, SEARCH AND HOME SHORTCUTS."
                },
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            note?.let { text ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PinDialogButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    enabled = !busy,
                    onClick = onDismiss,
                )
                PinDialogButton(
                    label = if (busy) "ADDING..." else "ADD",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    enabled = !busy && !request.listFull,
                    onClick = onAccept,
                )
            }
        }
    }
}

@Composable
private fun PinDialogButton(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.2f))
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
