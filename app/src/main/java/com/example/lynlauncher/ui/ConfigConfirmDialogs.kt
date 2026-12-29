package com.example.lynlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.BrowserChoice
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.cyberglass.AddonsConfigSection
import com.example.lynlauncher.cyberglass.CyberGlassConfigSection
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.Changelog
import com.example.lynlauncher.plugin.ControllerPromptFamilies
import com.example.lynlauncher.plugin.ControllerPromptInput
import com.example.lynlauncher.plugin.ControllerPromptStyles
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.RecentPileStyles
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.plugin.DockSettings
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.FocusRingColors
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GameIntroColors
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.GameRules
import com.example.lynlauncher.plugin.CustomTheme
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.HomePage
import com.example.lynlauncher.plugin.HomePageThemes
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.LynEffects
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.PackFiles
import com.example.lynlauncher.plugin.PageTransitions
import com.example.lynlauncher.plugin.SoundStyles
import com.example.lynlauncher.plugin.TabThemes
import com.example.lynlauncher.plugin.ThemeColorRole
import com.example.lynlauncher.plugin.ThemeCombo
import com.example.lynlauncher.plugin.ThemeModes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.ThemeTones
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import com.example.lynlauncher.theme.LynPaletteScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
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
                color = palette.mutedText,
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

/** Waits for one controller button or key, assigns it, or cancels. */
@Composable
internal fun KeyCaptureDialog(
    action: String,
    currentLabel: String,
    onDismiss: () -> Unit,
    onCapture: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    val opener = remember { FocusMemory.opener() }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    DisposableEffect(Unit) {
        onDispose { restoreFocusToOpener(opener) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    if (native.repeatCount > 0) return@onPreviewKeyEvent true
                    val code = native.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                        onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    if (ControlActions.isAssignable(code)) {
                        onCapture(code)
                        return@onPreviewKeyEvent true
                    }
                    note = "KEY NOT ALLOWED. PRESS A CONTROLLER BUTTON OR ANOTHER KEY."
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = "KEY MAPPING",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PRESS A BUTTON FOR ${ControlActions.label(action)}",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CURRENT KEY: $currentLabel",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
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
            }
        }
    }
}

/** Waits for one key to pair with Ctrl for a desktop view. Space stays with center search. */
@Composable
internal fun ShortcutKeyCaptureDialog(
    title: String,
    currentLabel: String,
    onDismiss: () -> Unit,
    onCapture: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    val opener = remember { FocusMemory.opener() }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    DisposableEffect(Unit) {
        onDispose { restoreFocusToOpener(opener) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    if (native.repeatCount > 0) return@onPreviewKeyEvent true
                    val code = native.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                        onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    val modifier = code == android.view.KeyEvent.KEYCODE_CTRL_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_CTRL_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_SHIFT_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_SHIFT_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_ALT_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_ALT_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_META_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_META_RIGHT
                    if (code == android.view.KeyEvent.KEYCODE_SPACE) {
                        note = "SPACE STAYS WITH THE CENTER SEARCH. PRESS ANOTHER KEY."
                        return@onPreviewKeyEvent true
                    }
                    if (modifier || !ControlActions.isAssignable(code)) {
                        note = "KEY NOT ALLOWED. PRESS A NORMAL KEY."
                        return@onPreviewKeyEvent true
                    }
                    onCapture(code)
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PRESS A KEY TO USE WITH CTRL",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CURRENT: CTRL+$currentLabel",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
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
            }
        }
    }
}

