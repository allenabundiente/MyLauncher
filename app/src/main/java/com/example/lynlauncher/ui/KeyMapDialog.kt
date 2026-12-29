package com.example.lynlauncher.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * One page with every controller action and desktop shortcut, plus a live input test.
 * Keys pressed here only test the map. They do not run launcher actions or change bindings.
 */
@Composable
internal fun KeyMapDialog(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    var pressedCode by remember { mutableStateOf<Int?>(null) }
    var pressedCtrl by remember { mutableStateOf(false) }
    var pressedAlt by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        viewModel.setKeyMapTestActive(true)
        onDispose { viewModel.setKeyMapTestActive(false) }
    }
    val desktop = state.desktop
    val desktopShortcuts = listOf(
        Triple("DESKTOP MODE", KeyEvent.KEYCODE_D, "Ctrl+Alt"),
        Triple("DESKTOP SEARCH", KeyEvent.KEYCODE_SPACE, "Ctrl"),
        Triple("APP FINDER", desktop.finderKey, "Ctrl"),
        Triple("APPS GRID", desktop.appsKey, "Ctrl"),
        Triple("LYN PANEL", desktop.panelKey, "Ctrl"),
        Triple("RADIAL MENU", desktop.radialKey, "Ctrl"),
        Triple("CLEAR RECENTS", desktop.clearRecentsKey, "Ctrl"),
        Triple("CLEAR ONE RECENT", desktop.clearOneRecentKey, "Ctrl"),
    )
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    if (native.keyCode == KeyEvent.KEYCODE_BACK) {
                        if (event.type == KeyEventType.KeyDown) onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        pressedCode = native.keyCode
                        pressedCtrl = native.isCtrlPressed
                        pressedAlt = native.isAltPressed
                    }
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KEY MAP & TEST",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.1.sp,
                    )
                    Text(
                        text = "EVERY CONTROLLER AND KEYBOARD SHORTCUT",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 0.5.sp,
                    )
                }
                PillButton(
                    label = "CLOSE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onDismiss,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentAmber.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                val code = pressedCode
                if (code == null) {
                    Text(
                        text = "PRESS ANY CONTROLLER BUTTON OR KEY TO TEST",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                } else {
                    val ctrl = when {
                        pressedCtrl && pressedAlt -> "CTRL + ALT + "
                        pressedCtrl -> "CTRL + "
                        else -> ""
                    }
                    val keyName = KeyNames.label(code)
                    val action = when {
                        pressedCtrl && pressedAlt && code == KeyEvent.KEYCODE_D -> "DESKTOP MODE"
                        pressedCtrl && code == KeyEvent.KEYCODE_SPACE -> "DESKTOP SEARCH"
                        pressedCtrl && code == desktop.finderKey -> "APP FINDER"
                        pressedCtrl && code == desktop.appsKey -> "APPS GRID"
                        pressedCtrl && code == desktop.panelKey -> "LYN PANEL"
                        pressedCtrl && code == desktop.radialKey -> "RADIAL MENU"
                        pressedCtrl && code == desktop.clearRecentsKey -> "CLEAR RECENTS"
                        pressedCtrl && code == desktop.clearOneRecentKey -> "CLEAR ONE RECENT"
                        else -> state.keyMappings.actionFor(code)?.let { ControlActions.label(it) }
                    }
                    Text(
                        text = "PRESSED: $ctrl$keyName",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Text(
                        text = if (action != null) "ACTION: $action" else "NO ACTION MAPPED TO THIS INPUT",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                }
                Text(
                    text = "TEST ONLY. CHANGE A BINDING IN THE KEY MAPPING LIST.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    lineHeight = 10.sp,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CONTROLLER & KEYS",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                ControlActions.ALL.forEach { action ->
                    KeyMapRow(
                        keyLabel = state.keyMappings.actionLabel(action),
                        title = ControlActions.label(action),
                        detail = ControlActions.hint(action),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "DESKTOP MODE",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
                desktopShortcuts.forEach { (label, code, prefix) ->
                    KeyMapRow(
                        keyLabel = "$prefix+${KeyNames.label(code)}",
                        title = label,
                        detail = "Works while desktop mode is on",
                    )
                }
                Text(
                    text = "D-PAD MOVES FOCUS · CONFIRM OPENS · BACK CLOSES.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    lineHeight = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun KeyMapRow(
    keyLabel: String,
    title: String,
    detail: String,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceSecondary.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = keyLabel,
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            modifier = Modifier.padding(end = 2.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.4.sp,
            )
            Text(
                text = detail.uppercase(),
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                lineHeight = 10.sp,
            )
        }
    }
}
