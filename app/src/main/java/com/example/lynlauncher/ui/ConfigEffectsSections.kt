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

// ---- effects ----

@Composable
internal fun EffectsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val chosenLabel = EffectPresets.label(state.design.effectPreset)
    val effectiveLabel = EffectPresets.label(effects.effective)
    val activeWhy = when {
        effects.superPerformance -> "SUPER PERFORMANCE"
        effects.forcedReason != null -> effects.forcedReason
        effects.forceOverride && effects.autoReason != null -> "OVERRIDE ON · ${effects.autoReason}"
        effects.forceOverride -> "OVERRIDE ON"
        effects.reducedMotion -> "REDUCED MOTION"
        else -> "SAVED CHOICE"
    }
    var confirmOverride by remember { mutableStateOf(false) }

    ConfigCard {
        FieldLabel("DIAL // STEP ${EffectPresets.step(state.design.effectPreset)} OF ${EffectPresets.ALL.size}")
        ChipRow {
            EffectPresets.ALL.forEach { id ->
                PillChip(
                    label = EffectPresets.label(id),
                    selected = state.design.effectPreset == id,
                ) { viewModel.setEffectPreset(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ACTIVE NOW: $effectiveLabel",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                )
                Text(
                    text = "WHY: $activeWhy",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                )
            }
            if (chosenLabel != effectiveLabel) {
                Text(
                    text = "SAVED: $chosenLabel",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.5.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        EffectsPreview(effects = effects)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Solid: flat tint. Frosted: blurred wallpaper. Liquid: glass rims. IDGAF: live motion.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .navClickable(onClickLabel = "Toggle override system limits") {
                    if (state.design.effectForce) {
                        viewModel.setEffectForce(false)
                    } else {
                        confirmOverride = true
                    }
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OVERRIDE BATTERY SAVER & HEAT",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Ignore battery saver and heat limits.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            LynToggleSwitch(
                checked = state.design.effectForce,
                onCheckedChange = { on ->
                    if (on) confirmOverride = true else viewModel.setEffectForce(false)
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .navClickable(onClickLabel = "Toggle super performance mode") { viewModel.setSuperPerformance(!state.design.superPerformance) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SUPER PERFORMANCE MODE",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Force Solid, stop animations and free memory.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            LynToggleSwitch(
                checked = state.design.superPerformance,
                onCheckedChange = viewModel::setSuperPerformance,
            )
        }
        if (effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "SUPER PERFORMANCE ON. SOLID AND NO TRANSITIONS.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.forcedReason != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "AUTO: $effectiveLabel (${effects.forcedReason}). YOUR CHOICE COMES BACK WHEN CLEAR.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
        if (effects.forceOverride && !effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (effects.autoReason != null) {
                    "OVERRIDE ON: $chosenLabel IGNORES ${effects.autoReason}."
                } else {
                    "OVERRIDE ON: $chosenLabel RUNS EVEN WITH BATTERY SAVER OR DEVICE HEAT."
                },
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
        if (effects.reducedMotion) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "REDUCED MOTION IS ON IN ANDROID.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
            )
        }
        if (!effects.visible) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Effects and sensors pause while the launcher is not visible.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
            )
        }
    }

    if (confirmOverride) {
        val reason = effects.autoReason
        ConfirmDialog(
            title = "OVERRIDE SYSTEM LIMITS?",
            body = if (reason != null) {
                "$reason. Run $chosenLabel anyway?"
            } else {
                "Run $chosenLabel even when Android limits effects?"
            },
            confirmLabel = "OVERRIDE",
            onDismiss = { confirmOverride = false },
            onConfirm = {
                confirmOverride = false
                viewModel.setEffectForce(true)
            },
        )
    }
}

/** Page transition effect, speed and quality for dock page changes. */
@Composable
internal fun PageTransitionsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    ConfigCard {
        FieldLabel("EFFECT")
        ChipRow {
            PageTransitions.ALL.forEach { id ->
                PillChip(
                    label = PageTransitions.label(id),
                    selected = state.design.pageTransitionEffect == id,
                ) { viewModel.setPageTransitionEffect(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        ConfigSlider(
            label = "SPEED",
            value = state.design.pageTransitionSpeedMs,
            range = PageTransitions.MIN_SPEED_MS..PageTransitions.MAX_SPEED_MS,
            format = { "${it.roundToInt()} MS" },
            onCommit = viewModel::setPageTransitionSpeed,
        )
        Spacer(Modifier.height(6.dp))
        FieldLabel("QUALITY")
        ChipRow {
            PageTransitions.QUALITY_ALL.forEach { id ->
                PillChip(
                    label = PageTransitions.qualityLabel(id),
                    selected = state.design.pageTransitionQuality == id,
                ) { viewModel.setPageTransitionQuality(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "High: full motion. Balanced: less. Low: fade. None: off.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        if (effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "SUPER PERFORMANCE ON. TRANSITIONS OFF.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.reducedMotion) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "REDUCED MOTION ON. TRANSITIONS OFF.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.performance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "SOLID USES A QUICK FADE.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

/** Release notes at the bottom of the settings list. */
@Composable
internal fun ChangelogSection() {
    val palette = LocalLynPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Changelog.ENTRIES.forEach { entry ->
            ConfigCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "v${entry.version}",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = entry.title,
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                entry.items.forEach { line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ">",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = line,
                            color = palette.textOnDark,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

/** Live sample of the active preset: glass panel, wallpaper blobs, shine/glow and motion. */
@Composable
internal fun EffectsPreview(
    effects: LynEffects,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val pulse: State<Float> = rememberEffectPulse(effects.richAnimations)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.bg,
                        palette.accentCoral.copy(alpha = 0.46f),
                        palette.accentAmber.copy(alpha = 0.30f),
                        palette.bg,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val wave = if (effects.richAnimations) sin(pulse.value * 2f * PI.toFloat()) else 0f
            val radius = size.minDimension * 0.42f
            val blobAlpha = if (effects.cachedBlur) 0.30f else 0.44f
            drawCircle(
                color = palette.accentCoral.copy(alpha = blobAlpha),
                radius = radius,
                center = Offset(size.width * 0.18f, size.height * 0.34f),
            )
            drawCircle(
                color = palette.accentAmber.copy(alpha = 0.36f),
                radius = radius * 0.85f,
                center = Offset(size.width * 0.80f, size.height * 0.56f + wave * 6f),
            )
            drawCircle(
                color = palette.accentRose.copy(alpha = 0.28f),
                radius = radius * 0.75f,
                center = Offset(size.width * 0.55f, size.height * 0.95f - wave * 4f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .height(46.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = EffectPresets.label(effects.effective),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
        if (effects.richAnimations) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        rotationZ = 20f
                        translationX = (pulse.value - 0.5f) * 260.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
internal fun rememberEffectPulse(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "effectPulse")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "effectPulseValue",
    )
}

// ---- controller prompts ----

@Composable
internal fun ControllerPromptsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val prompts = LocalControllerPrompts.current
    val previewFamily = prompts.previewFamily
    val connected = prompts.connectedName ?: "NONE"

    ConfigCard {
        FieldLabel("PROMPT FAMILY")
        ChipRow {
            ControllerPromptFamilies.ALL.forEach { family ->
                PillChip(
                    label = ControllerPromptFamilies.label(family),
                    selected = state.design.promptFamily == family,
                ) { viewModel.setPromptFamily(family) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT STYLE")
        ChipRow {
            ControllerPromptStyles.ALL.forEach { style ->
                PillChip(
                    label = ControllerPromptStyles.label(style),
                    selected = state.design.promptStyle == style,
                ) { viewModel.setPromptStyle(style) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("LIVE STATE")
        Text(
            text = "LAST INPUT: ${ControllerPromptInput.label(prompts.lastInput)} · " +
                "PROMPTS: ${ControllerPromptFamilies.label(prompts.resolvedFamily)} · " +
                "${ControllerPromptStyles.label(prompts.style)}\n" +
                "CONNECTED PAD: $connected",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT PREVIEW")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = controllerPromptHints(previewFamily),
                family = previewFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("LIVE HINTS")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = promptHints(prompts),
                family = prompts.resolvedFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Hints switch between touch and controller by last input. " +
                "Auto matches the connected pad. Glyphs recolor with the theme. " +
                "Source pack: Default, Light, Retro, Alt, Alt 2, Stylized.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

