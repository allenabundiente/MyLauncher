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
internal fun SectionGlyph(
    id: String,
    tint: Color,
    sizeDp: Int = 15,
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val s = size.minDimension
        val stroke = 1.4.dp.toPx().coerceAtMost(s * 0.14f)
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val c = Offset(size.width / 2f, size.height / 2f)
        when (id) {
            "effects" -> {
                // Sparkle star.
                val r = s * 0.42f
                val path = Path()
                path.moveTo(c.x, c.y - r)
                path.lineTo(c.x + r * 0.30f, c.y - r * 0.30f)
                path.lineTo(c.x + r, c.y)
                path.lineTo(c.x + r * 0.30f, c.y + r * 0.30f)
                path.lineTo(c.x, c.y + r)
                path.lineTo(c.x - r * 0.30f, c.y + r * 0.30f)
                path.lineTo(c.x - r, c.y)
                path.lineTo(c.x - r * 0.30f, c.y - r * 0.30f)
                path.close()
                drawPath(path, tint, style = style)
            }
            "palette", "wallpaper", "artifact" -> {
                drawCircle(tint, radius = s * 0.36f, center = c, style = style)
                drawCircle(tint, radius = s * 0.11f, center = c)
            }
            "media_wave", "sound" -> {
                // Wave line.
                val path = Path()
                val half = s * 0.42f
                var first = true
                for (i in 0..12) {
                    val t = i / 12f
                    val x = c.x - half + t * half * 2f
                    val y = c.y + kotlin.math.sin(t * 2f * kotlin.math.PI.toFloat() * 1.5f) * s * 0.20f
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                }
                drawPath(path, tint, style = style)
            }
            "key_mapping", "prompts", "game_intro" -> {
                // Small pad with two dots.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.42f, c.y - s * 0.24f),
                    size = Size(s * 0.84f, s * 0.48f),
                    cornerRadius = CornerRadius(s * 0.22f, s * 0.22f),
                    style = style,
                )
                drawCircle(tint, radius = s * 0.06f, center = Offset(c.x - s * 0.14f, c.y - s * 0.02f))
                drawCircle(tint, radius = s * 0.06f, center = Offset(c.x + s * 0.14f, c.y - s * 0.02f))
            }
            "home_pages", "packs", "backup", "changelog", "web_apps" -> {
                // Page rect with a second line.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.32f, c.y - s * 0.38f),
                    size = Size(s * 0.64f, s * 0.76f),
                    cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                    style = style,
                )
                drawLine(
                    color = tint,
                    start = Offset(c.x - s * 0.16f, c.y - s * 0.10f),
                    end = Offset(c.x + s * 0.16f, c.y - s * 0.10f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(c.x - s * 0.16f, c.y + s * 0.10f),
                    end = Offset(c.x + s * 0.10f, c.y + s * 0.10f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            "cleaner", "hidden" -> {
                // Eye.
                drawOval(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.42f, c.y - s * 0.24f),
                    size = Size(s * 0.84f, s * 0.48f),
                    style = style,
                )
                drawCircle(tint, radius = s * 0.10f, center = c)
            }
            "desktop" -> {
                // Screen with a stand.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.38f, c.y - s * 0.34f),
                    size = Size(s * 0.76f, s * 0.46f),
                    cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
                    style = style,
                )
                drawLine(tint, Offset(c.x, c.y + s * 0.12f), Offset(c.x, c.y + s * 0.32f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(c.x - s * 0.20f, c.y + s * 0.32f), Offset(c.x + s * 0.20f, c.y + s * 0.32f), stroke, StrokeCap.Round)
            }
            "folders", "glass_icons" -> {
                // Grid of four tiles.
                val r = s * 0.15f
                val d = s * 0.22f
                listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).forEach { (dx, dy) ->
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(c.x + dx * d - r, c.y + dy * d - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
                        style = style,
                    )
                }
            }
            else -> {
                // Sliders: two lines with knobs.
                val half = s * 0.42f
                drawLine(
                    color = tint,
                    start = Offset(c.x - half, c.y - s * 0.16f),
                    end = Offset(c.x + half, c.y - s * 0.16f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(tint, radius = s * 0.10f, center = Offset(c.x - s * 0.10f, c.y - s * 0.16f))
                drawLine(
                    color = tint,
                    start = Offset(c.x - half, c.y + s * 0.16f),
                    end = Offset(c.x + half, c.y + s * 0.16f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(tint, radius = s * 0.10f, center = Offset(c.x + s * 0.12f, c.y + s * 0.16f))
            }
        }
    }
}

/** One CONFIG section. Only the active section shows its content. */
@Composable
internal fun ConfigSection(
    id: String,
    title: String,
    subtitle: String,
    activeId: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (id != activeId) return
    val palette = LocalLynPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = configSidebarLabel(id),
            color = palette.textOnDark,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = palette.mutedText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun SectionLabel(text: String) {
    val palette = LocalLynPalette.current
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
internal fun ConfigCard(content: @Composable ColumnScope.() -> Unit) {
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
internal fun FieldLabel(text: String) {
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
internal fun ChipRow(content: @Composable () -> Unit) {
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
internal fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            // A clear frame on the chosen chip helps touch use on bright wallpapers.
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, palette.accentAmber, RoundedCornerShape(999.dp))
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
internal fun PillButton(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean = true,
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

@Composable
internal fun ConfigSlider(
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

@Composable
internal fun ConfigRow(
    title: String,
    description: String,
    actionLabel: String,
    radiusDp: Float,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radiusDp.dp))
            .navFocus(RoundedCornerShape(radiusDp.dp))
            .navClickable(enabled = enabled, onClickLabel = title) { onClick() }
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
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (enabled) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.3f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                color = if (enabled) palette.bg else palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/**
 * Opens the Android screen for an optional desktop extra: overlay, usage access or the
 * desktop navigation accessibility service. Falls back to the top-level settings page.
 */
internal fun openDesktopPermission(context: Context, which: String) {
    val intent = when (which) {
        "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        else -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Opens a system settings page. Falls back to the top-level settings page. */
internal fun openSystemSettings(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
