package com.example.lynlauncher.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.cyberglass.CyberWidgets
import com.example.lynlauncher.cyberglass.LocalCyberAutoAccent
import com.example.lynlauncher.cyberglass.LocalCyberWallpaperAccents
import com.example.lynlauncher.cyberglass.LocalCyberDesktopScope
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.cyberglass.cyberPalette
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.plugin.WidgetTints
import com.example.lynlauncher.theme.LocalLynCardOverrides
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the music card shows. Filled from the active media session. */
@Immutable
data class NowPlayingState(
    val title: String = "NO ACTIVE SESSION",
    val artist: String = "OPEN A MUSIC APP",
    val isPlaying: Boolean = false,
    val hasSession: Boolean = false,
    val artwork: ImageBitmap? = null,
    /** Track position and length in ms. Zero when the app gives no length. */
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/** Glass fill for a card, honoring the pack card overrides. */
@Composable
fun bentoCardFill(card: BentoCard): Color {
    val palette = LocalLynPalette.current
    val overrides = LocalLynCardOverrides.current
    // On HOME, a Cyber widget keeps the Cyber panel fill when only the desktop add-on is on.
    val cyber = LocalCyberGlass.current
    if (!LocalCyberDesktopScope.current && cyber.desktopOn && !cyber.themeOn && CyberWidgets.isType(card.type)) {
        val homeCyber = cyberPalette(
            palette,
            cyber.accent,
            desktop = false,
            accentOverride = LocalCyberAutoAccent.current,
            glassId = cyber.glassColor,
            wallpaperBrightness = LocalCyberWallpaperAccents.current?.brightness,
        )
        return homeCyber.surfaceContrast
    }
    return when (card.type) {
        BentoCardTypes.HERO -> overrides["art_widget"]?.bg ?: palette.surfacePrimary
        BentoCardTypes.MUSIC -> overrides["music_widget"]?.bg ?: palette.surfaceContrast
        BentoCardTypes.FOLDER -> card.folderId?.let { overrides[it]?.bg } ?: palette.surfaceContrast
        else -> palette.surfaceContrast
    }
}

/** Text color that stays readable on the card fill. */
@Composable
fun bentoCardText(card: BentoCard, fill: Color): Color {
    val palette = LocalLynPalette.current
    val overrides = LocalLynCardOverrides.current
    val override = when (card.type) {
        BentoCardTypes.HERO -> overrides["art_widget"]?.text
        BentoCardTypes.MUSIC -> overrides["music_widget"]?.text
        BentoCardTypes.FOLDER -> card.folderId?.let { overrides[it]?.text }
        else -> null
    }
    return override ?: if (fill.luminance() > 0.5f) palette.textOnLight else palette.textOnDark
}

/** Base card opacity of a HOME card: saved value, else clear for widgets and solid for APP and FOLDER cards. */
fun bentoCardBackgroundOpacity(card: BentoCard): Float {
    if (card.backgroundOpacity.isFinite() && card.backgroundOpacity >= 0f) {
        return card.backgroundOpacity.coerceIn(0f, 1f)
    }
    return if (card.type == BentoCardTypes.APP || card.type == BentoCardTypes.FOLDER) 1f else 0f
}

/** Color of a widget base-card tint, or null for OFF. Content and borders never use this color. */
fun widgetTintColor(tint: String, palette: LynPalette): Color? =
    WidgetTints.color(tint, palette.accentCoral)

/** Card id and focus reporter provided by the grid, so the shell can target the focused card. */
val LocalBentoCardId = staticCompositionLocalOf<String?> { null }
val LocalBentoCardFocus = staticCompositionLocalOf<(String, Boolean) -> Unit> { { _, _ -> } }

/** Tap and long press for view mode. Edit mode leaves gestures to the grid frame. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.bentoCardClicks(
    editMode: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
): Modifier {
    if (editMode) return this
    val cardId = LocalBentoCardId.current
    val reportFocus = LocalBentoCardFocus.current
    val focused = navFocus(RoundedCornerShape(bentoCardRadius()))
        .onFocusChanged { state ->
            if (cardId != null) {
                val active = state.isFocused || state.hasFocus
                if (active || !state.hasFocus) reportFocus(cardId, active)
            }
        }
    return if (onLongClick != null) {
        focused.navCombinedClickable(
            onClick = { onClick?.invoke() },
            onLongClickLabel = "Edit layout",
            onLongClick = onLongClick,
        )
    } else if (onClick != null) {
        focused.navClickable(onClick = onClick)
    } else {
        focused.focusable()
    }
}

/**
 * Long press handler for classic desktop widgets. DesktopWidgetLayer provides it to open widget
 * options. On HOME it stays null so inner controls keep their own behavior.
 */
internal val LocalBentoDesktopLongPress = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Control clickable for classic Bento cards. A tap runs the control. On a desktop widget a long
 * press opens the widget options; on HOME it stays a plain clickable so nothing changes there.
 */
@Composable
internal fun Modifier.bentoControlClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val desktopLongPress = LocalBentoDesktopLongPress.current
    return if (desktopLongPress != null) {
        this.navCombinedClickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            onLongClickLabel = "Widget options",
            onLongClick = { desktopLongPress() },
            onClick = onClick,
        )
    } else {
        this.navClickable(enabled = enabled, onClickLabel = onClickLabel, onClick = onClick)
    }
}

// ---- MUSIC ----

/**
 * Endless phase for widget motion. Returns a State so draw blocks read it directly without
 * recomposing the whole card, and no animation runs while inactive.
 */
@Composable
internal fun rememberWidgetPhase(active: Boolean, periodMs: Int = 2000): State<Float> {
    val zero = remember { mutableStateOf(0f) }
    if (!active) return zero
    val transition = rememberInfiniteTransition(label = "bentoWidgetPhase")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = periodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bentoWidgetPhaseValue",
    )
}

@Composable
fun BentoMusicCard(
    state: NowPlayingState,
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val effects = LocalLynEffects.current
    val override = LocalLynCardOverrides.current["music_widget"]
    val accent = override?.accent ?: palette.accentAmber
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val variant = BentoCardTypes.cleanVariant(card.type, card.variant)
    val vinyl = variant == BentoCardTypes.MUSIC_VINYL
    val waveStyle = when (variant) {
        BentoCardTypes.MUSIC_BLOCKY -> 1
        BentoCardTypes.MUSIC_WAVY -> 2
        else -> 0
    }
    // The record and bars keep moving in every effect step; Android reduced motion stops them.
    val animate = state.isPlaying && !effects.reducedMotion
    val spinPhase = rememberWidgetPhase(animate && vinyl, periodMs = 6000)
    val wavePhase = rememberWidgetPhase(animate && waveStyle != 0, periodMs = 1800)

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 190.dp || maxH < 120.dp
        val pad = if (compact) 10.dp else 14.dp
        val artSize = if (vinyl) {
            if (compact) 40.dp else 56.dp
        } else {
            if (compact) 32.dp else 46.dp
        }
        val titleSize = when {
            maxW >= 280.dp -> 20.sp
            compact -> 14.sp
            else -> 17.sp
        }
        val buttonHeight = if (compact) 28.dp else 36.dp
        val title = state.title
        val artist = state.artist

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(
                            horizontal = if (compact) 7.dp else 10.dp,
                            vertical = if (compact) 3.dp else 5.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 6.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (state.isPlaying) palette.accentCoral else accent),
                    )
                    if ((!compact || maxW >= 132.dp) && !clean.hideStatusLabels) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isPlaying) "PLAYING" else "STANDBY",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                    }
                }
                if (!compact && !clean.hideStatusLabels) {
                    Text(
                        text = "LYN // AUDIO",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val art = state.artwork
                if (state.hasSession && vinyl) {
                    // SPINNING RECORD: album cover on a round disc that turns while playing.
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .navFocus(CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFF0E0C0B))
                            .semantics { contentDescription = "Record: $title" }
                            .bentoControlClickable(enabled = !editMode, onClickLabel = if (state.isPlaying) "Pause" else "Play") {
                                onTogglePlay()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            drawCircle(color = Color(0xFF17130F), radius = r)
                            for (i in 1..4) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = r * (0.62f + i * 0.09f),
                                    style = Stroke(1.dp.toPx()),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = if (animate) Math.toDegrees(spinPhase.value.toDouble()).toFloat() else 0f
                                }
                                .padding(artSize * 0.22f)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (art != null) {
                                Image(
                                    bitmap = art,
                                    contentDescription = "Album art for $title",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(if (compact) 5.dp else 7.dp)
                                .clip(CircleShape)
                                .background(palette.bg.copy(alpha = 0.85f)),
                        )
                    }
                    Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
                } else if (state.hasSession) {
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (art != null) {
                            Image(
                                bitmap = art,
                                contentDescription = "Album art for $title",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            )
                        }
                    }
                    Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleSize,
                        lineHeight = titleSize * 1.15f,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!compact) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = artist,
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (waveStyle != 0 && maxW >= 120.dp) {
                    Spacer(Modifier.width(6.dp))
                    MusicWave(
                        blocky = waveStyle == 1,
                        phase = wavePhase,
                        active = animate,
                        accent = if (waveStyle == 2) palette.accentAmber else accent,
                        modifier = Modifier
                            .width(if (compact) 32.dp else 52.dp)
                            .height(if (compact) 20.dp else 28.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButton(
                    label = "Previous track",
                    bg = palette.surfaceSecondary.copy(alpha = 0.22f),
                    tint = text,
                    enabled = !editMode,
                    onClick = onPrev,
                    height = buttonHeight,
                    modifier = Modifier.weight(1f),
                ) { PrevGlyph(tint = text, iconSize = if (compact) 13.dp else 16.dp) }
                TransportButton(
                    label = if (state.isPlaying) "Pause" else "Play",
                    bg = palette.accentCoral,
                    tint = palette.bg,
                    enabled = !editMode,
                    onClick = onTogglePlay,
                    height = buttonHeight,
                    modifier = Modifier.weight(1.3f),
                ) {
                    PlayPauseGlyph(
                        playing = state.isPlaying,
                        tint = palette.bg,
                        iconSize = if (compact) 14.dp else 17.dp,
                    )
                }
                TransportButton(
                    label = "Next track",
                    bg = palette.surfaceSecondary.copy(alpha = 0.22f),
                    tint = text,
                    enabled = !editMode,
                    onClick = onNext,
                    height = buttonHeight,
                    modifier = Modifier.weight(1f),
                ) { NextGlyph(tint = text, iconSize = if (compact) 13.dp else 16.dp) }
            }
        }
    }
}

/** Blocky bars or a smooth wave drawn from the playing state. */
@Composable
private fun MusicWave(
    blocky: Boolean,
    phase: State<Float>,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.semantics { contentDescription = if (blocky) "Blocky sound wave" else "Wavy sound wave" }) {
        val w = size.width
        val h = size.height
        val mid = h / 2f
        val p = if (active) phase.value else 0f
        if (blocky) {
            val bars = 7
            val gap = w / bars * 0.32f
            val barW = ((w - gap * (bars - 1)) / bars).coerceAtLeast(1f)
            for (i in 0 until bars) {
                val base = if (active) {
                    val s = 0.5f + 0.5f * sin(p * 2f + i * 0.9f)
                    0.18f + 0.82f * s * s
                } else {
                    0.20f + 0.12f * ((i * 3) % 4)
                }
                val bh = (h * base.coerceIn(0.12f, 1f))
                val x = i * (barW + gap)
                drawRoundRect(
                    color = if (i % 2 == 0) accent else accent.copy(alpha = 0.62f),
                    topLeft = Offset(x, mid - bh / 2f),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW * 0.28f, barW * 0.28f),
                )
            }
        } else {
            val steps = 26
            val path = Path()
            val amp = if (active) h * 0.38f else h * 0.12f
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val envelope = 0.5f + 0.5f * sin(t * PI.toFloat())
                val wave = sin(t * 2f * PI.toFloat() * 1.6f + p * 2f)
                val y = mid + wave * amp * envelope
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun TransportButton(
    label: String,
    bg: Color,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .height(height)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .semantics { contentDescription = label }
            .bentoControlClickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

// ---- HERO IMAGE ----

@Composable
fun BentoHeroCard(
    image: ImageBitmap?,
    card: BentoCard,
    editMode: Boolean,
    selected: Boolean = false,
    onLongPress: () -> Unit,
    onPickArt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalLynCardOverrides.current["art_widget"]?.accent ?: palette.accentAmber
    val clean = LocalLynClean.current

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(editMode, onClick = onPickArt, onLongClick = onLongPress),
    ) {
        val compact = maxWidth < 140.dp || maxHeight < 110.dp
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Chosen art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (!compact && (!clean.hideStatusLabels || !clean.hideControllerHelp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.55f),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "ARTIFACT_04",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                        )
                    }
                    if (!clean.hideControllerHelp) {
                        Text(
                            text = "TAP TO CHANGE",
                            color = Color.White.copy(alpha = 0.78f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ArtifactPlaceholder(accent = accent, dot = palette.accentCoral)
                if (!compact) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "ARTIFACT_04",
                            color = text.copy(alpha = 0.8f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    }
                    if (!clean.hideControllerHelp) {
                        Text(
                            text = "TAP TO PICK ART",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp),
                        )
                    }
                }
            }
        }
        if (editMode && selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .navFocus(RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.92f))
                    .navClickable(onClickLabel = "Change hero image") { onPickArt() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "CHANGE ART",
                    color = palette.bg,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Retro scanner rings shown until a real image is picked. */
@Composable
private fun ArtifactPlaceholder(
    accent: Color,
    dot: Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        val c = Offset(center.x, center.y - 6.dp.toPx())
        val maxRing = size.minDimension * 0.34f

        drawCircle(color = accent.copy(alpha = 0.45f), radius = maxRing * 0.55f, center = c, style = Stroke(stroke))
        drawCircle(color = accent.copy(alpha = 0.2f), radius = maxRing * 0.85f, center = c, style = Stroke(stroke))
        drawCircle(color = accent.copy(alpha = 0.1f), radius = maxRing, center = c, style = Stroke(stroke))
        drawLine(
            color = accent.copy(alpha = 0.22f),
            start = Offset(c.x - maxRing * 1.5f, c.y),
            end = Offset(c.x + maxRing * 1.5f, c.y),
            strokeWidth = stroke,
        )
        drawLine(
            color = accent.copy(alpha = 0.22f),
            start = Offset(c.x, c.y - maxRing * 1.5f),
            end = Offset(c.x, c.y + maxRing * 1.5f),
            strokeWidth = stroke,
        )
        drawCircle(
            color = dot,
            radius = 3.dp.toPx(),
            center = Offset(c.x + maxRing * 0.55f * 0.707f, c.y - maxRing * 0.55f * 0.707f),
        )
    }
}

// ---- CLOCK ----

@Composable
fun BentoClockCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)

    val analog = BentoCardTypes.cleanVariant(card.type, card.variant) == BentoCardTypes.CLOCK_ANALOG

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val showSeconds = analog || (maxW >= 170.dp && maxH >= 120.dp)
        val showLabel = maxH >= 105.dp
        val timeSize = minOf(maxW.value * 0.24f, maxH.value * 0.40f).coerceIn(20f, 54f).sp
        var now by remember { mutableStateOf(LocalDateTime.now()) }
        LaunchedEffect(showSeconds) {
            while (isActive) {
                now = LocalDateTime.now()
                delay(
                    if (showSeconds) {
                        1000L - (System.currentTimeMillis() % 1000L)
                    } else {
                        60_000L - (System.currentTimeMillis() % 60_000L)
                    },
                )
            }
        }
        val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        val secText = now.format(DateTimeFormatter.ofPattern("ss", Locale.getDefault()))
        val datePattern = if (maxW >= 190.dp) "EEE, d MMM" else "EEE d MMM"
        val dateText = now.format(DateTimeFormatter.ofPattern(datePattern, Locale.getDefault())).uppercase(Locale.getDefault())
        val pad = if (maxW < 150.dp) 10.dp else 14.dp

        if (analog) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showLabel && !clean.hideStatusLabels) {
                    Text(
                        text = "LOCAL TIME",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        modifier = Modifier.align(Alignment.Start),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    AnalogDial(
                        now = now,
                        palette = palette,
                        text = text,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(
                    text = dateText,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (maxW < 150.dp) 9.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (showLabel && !clean.hideStatusLabels) {
                    Text(
                        text = "LOCAL TIME",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = timeSize,
                        lineHeight = timeSize * 1.05f,
                        maxLines = 1,
                    )
                    if (showSeconds) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = secText,
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                Text(
                    text = dateText,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (maxW < 150.dp) 9.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Classic round clock face used by the ANALOG DIAL clock style. */
@Composable
private fun AnalogDial(
    now: LocalDateTime,
    palette: LynPalette,
    text: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.semantics { contentDescription = "Analog clock" }) {
        val radius = size.minDimension * 0.46f
        if (radius <= 0f) return@Canvas
        val c = Offset(center.x, center.y)
        val stroke = 1.dp.toPx()
        drawCircle(color = text.copy(alpha = 0.10f), radius = radius, center = c)
        drawCircle(color = text.copy(alpha = 0.32f), radius = radius, center = c, style = Stroke(stroke))
        for (i in 0 until 12) {
            val a = Math.toRadians((i * 30 - 90).toDouble())
            val major = i % 3 == 0
            val inner = radius * if (major) 0.78f else 0.86f
            val start = Offset(c.x + cos(a).toFloat() * inner, c.y + sin(a).toFloat() * inner)
            val end = Offset(c.x + cos(a).toFloat() * radius * 0.94f, c.y + sin(a).toFloat() * radius * 0.94f)
            drawLine(
                color = text.copy(alpha = if (major) 0.72f else 0.32f),
                start = start,
                end = end,
                strokeWidth = stroke * if (major) 1.8f else 1f,
                cap = StrokeCap.Round,
            )
        }
        fun hand(angleDeg: Float, length: Float, color: Color, width: Float) {
            val a = Math.toRadians(angleDeg.toDouble())
            val end = Offset(c.x + cos(a).toFloat() * radius * length, c.y + sin(a).toFloat() * radius * length)
            drawLine(color = color, start = c, end = end, strokeWidth = width, cap = StrokeCap.Round)
        }
        val hourAngle = ((now.hour % 12) + now.minute / 60f) * 30f - 90f
        val minuteAngle = (now.minute + now.second / 60f) * 6f - 90f
        val secondAngle = now.second * 6f - 90f
        hand(hourAngle, 0.48f, text, stroke * 2.6f)
        hand(minuteAngle, 0.70f, text, stroke * 1.8f)
        hand(secondAngle, 0.80f, palette.accentCoral, stroke * 1.1f)
        drawCircle(color = palette.accentCoral, radius = radius * 0.06f, center = c)
    }
}

// ---- BATTERY ----

@Composable
fun BentoBatteryCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val context = LocalContext.current
    var reading by remember { mutableStateOf(readBatteryReading(context)) }
    LaunchedEffect(Unit) {
        while (isActive) {
            reading = readBatteryReading(context)
            delay(30_000L)
        }
    }
    val levelColor = if (reading.charging) palette.accentAmber else palette.accentCoral

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxH < 100.dp || maxW < 160.dp
        val pad = if (compact) 10.dp else 14.dp
        val percentText = reading.percent?.let { "$it%" } ?: "--"
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "BATTERY",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = percentText,
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "BATTERY",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                        )
                    }
                    BatteryGlyph(
                        percent = reading.percent,
                        tint = text,
                        levelColor = levelColor,
                        width = 24.dp,
                        height = 13.dp,
                    )
                }
                Text(
                    text = percentText,
                    color = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = (maxH.value * 0.30f).coerceIn(24f, 42f).sp,
                    lineHeight = (maxH.value * 0.30f).coerceIn(24f, 42f).sp * 1.05f,
                    maxLines = 1,
                )
                if (!clean.hideStatusLabels && reading.charging) {
                    Text(
                        text = "CHARGING",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp,
                    )
                }
            }
            Column {
                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
                LevelBar(
                    fraction = (reading.percent ?: 0) / 100f,
                    track = text.copy(alpha = 0.14f),
                    fill = levelColor,
                )
            }
        }
    }
}

// ---- STORAGE ----

private data class StorageReading(
    val usedPercent: Int = 0,
    val usedText: String = "--",
    val totalText: String = "--",
)

private fun readStorageReading(context: Context): StorageReading = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes.coerceAtLeast(1L)
    val free = stat.availableBytes.coerceAtLeast(0L)
    val used = (total - free).coerceAtLeast(0L)
    val percent = ((used * 100) / total).toInt().coerceIn(0, 100)
    StorageReading(
        usedPercent = percent,
        usedText = Formatter.formatShortFileSize(context, used).uppercase(Locale.getDefault()),
        totalText = Formatter.formatShortFileSize(context, total).uppercase(Locale.getDefault()),
    )
}.getOrDefault(StorageReading())

@Composable
fun BentoStorageCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val context = LocalContext.current
    var reading by remember { mutableStateOf(readStorageReading(context)) }
    LaunchedEffect(Unit) {
        while (isActive) {
            reading = readStorageReading(context)
            delay(60_000L)
        }
    }

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxH < 100.dp || maxW < 230.dp
        val pad = if (compact) 10.dp else 14.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "STORAGE USED",
                            color = palette.accentCoral,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
            } else {
                if (!clean.hideStatusLabels) {
                    Text(
                        text = "STORAGE USED",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = (maxH.value * 0.30f).coerceIn(24f, 42f).sp,
                        lineHeight = (maxH.value * 0.30f).coerceIn(24f, 42f).sp * 1.05f,
                    )
                    if (!clean.hideStatusLabels) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${reading.usedText} / ${reading.totalText} USED",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }
            Column {
                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
                LevelBar(
                    fraction = reading.usedPercent / 100f,
                    track = text.copy(alpha = 0.14f),
                    fill = palette.accentCoral,
                )
            }
        }
    }
}

@Composable
private fun LevelBar(
    fraction: Float,
    track: Color,
    fill: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(fill),
        )
    }
}

// ---- FOLDER ----

@Composable
fun BentoFolderCard(
    folder: FolderSpec?,
    apps: List<AppEntry>,
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onOpen: (FolderSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val override = card.folderId?.let { LocalLynCardOverrides.current[it] }
    val accent = override?.accent ?: palette.accentFor(folder?.accentKey ?: "coral")
    val installed = remember(folder?.packages, apps) {
        folder?.packages?.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }.orEmpty()
    }

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(
            editMode,
            onClick = folder?.let { f -> { onOpen(f) } },
            onLongClick = onLongPress,
        ),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 150.dp || maxH < 84.dp
        val roomy = maxH >= 112.dp && maxW >= 190.dp
        val pad = if (compact) 10.dp else 14.dp
        // Compact folder cards (MEDIA and DEV on phones) still show 3-4 mini icons.
        val miniCount = when {
            maxW >= 190.dp -> 4
            maxW >= 120.dp -> 3
            else -> 0
        }
        val miniSize = if (roomy) 28.dp else 20.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = if (roomy) Arrangement.SpaceBetween else Arrangement.Center,
        ) {
            if (folder == null) {
                Text(
                    text = "FOLDER UNAVAILABLE",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (maxH >= 84.dp) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "RESTORE IT IN CONFIG OR REMOVE THIS CARD",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        lineHeight = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = folder.title,
                        color = text,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (maxW >= 130.dp && !clean.hideStatusLabels) {
                        Text(
                            text = "${installed.size.toString().padStart(2, '0')} APPS",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                        )
                    }
                }
                if (roomy || (miniCount > 0 && maxH >= 60.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (roomy) 7.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (installed.isEmpty()) {
                            Text(
                                text = "NO APPS INSTALLED",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        } else {
                            installed.take(miniCount).forEach { app -> FolderMiniApp(app, miniSize) }
                            if (installed.size > miniCount) {
                                Text(
                                    text = "+${installed.size - miniCount}",
                                    color = palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderMiniApp(app: AppEntry, size: Dp = 28.dp) {
    val palette = LocalLynPalette.current
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    Box(
        modifier = Modifier
            .size(size)
            .clip(iconShape)
            .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(iconShape),
            )
        } else {
            Text(
                text = app.label.take(1).uppercase(),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
            )
        }
    }
}

// ---- APP SHORTCUT ----

@Composable
fun BentoAppCard(
    card: BentoCard,
    apps: List<AppEntry>,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val app = remember(card.packageName, card.activityName, apps) {
        val pkg = card.packageName ?: return@remember null
        apps.firstOrNull { it.packageName == pkg && (card.activityName == null || it.activityName == card.activityName) }
            ?: apps.firstOrNull { it.packageName == pkg }
    }
    val iconShape = rememberIconShape()

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(
            editMode,
            onClick = app?.let { target -> { onLaunch(target) } },
            onLongClick = onLongPress,
        ),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        if (app == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "APP",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                )
                if (maxW >= 110.dp && maxH >= 70.dp) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = card.packageName?.take(22) ?: "NOT INSTALLED",
                        color = palette.mutedText,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            val icon = rememberAppIcon(app)
            val showLabel = maxW >= 96.dp && maxH >= 78.dp
            val iconSize = (minOf(maxW, maxH) * if (showLabel) 0.46f else 0.56f).coerceIn(26.dp, 72.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showLabel) 10.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(iconShape)
                            .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (icon != null) {
                            Image(
                                bitmap = icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(iconShape),
                            )
                        } else {
                            Text(
                                text = app.label.take(1).uppercase(),
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = (iconSize.value * 0.4f).sp,
                            )
                        }
                    }
                    AppNotificationDot(
                        packageName = app.packageName,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
                if (showLabel && !clean.hideAppNames) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = text,
                        fontSize = if (maxW >= 180.dp) 12.sp else 10.sp,
                        fontWeight = if (maxW >= 180.dp) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

// ---- CALENDAR ----

@Composable
fun BentoCalendarCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalLynCardOverrides.current["calendar_widget"]?.accent ?: palette.accentCoral
    val today = LocalDate.now()
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val locale = Locale.getDefault()
    val weekFields = remember(locale) { WeekFields.of(locale) }
    val firstDayOfWeek = weekFields.firstDayOfWeek
    val leading = ((month.atDay(1).dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val rowCount = (leading + daysInMonth + 6) / 7
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMM yyyy", locale)).uppercase(locale)
    val weekdays = remember(locale) {
        (0 until 7).map { i -> firstDayOfWeek.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale).uppercase(locale) }
    }

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 150.dp || maxH < 110.dp
        val pad = if (compact) 8.dp else 12.dp
        val cellH = ((maxH - pad * 2 - 34.dp) / rowCount).coerceIn(12.dp, 22.dp)
        val dayFont = if (compact) 8.sp else 9.sp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = monthLabel,
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!editMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonthArrow("<", "Previous month") { monthOffset -= 1 }
                        MonthArrow(">", "Next month") { monthOffset += 1 }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { label ->
                    Text(
                        text = label,
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until rowCount) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val dayNum = r * 7 + c - leading + 1
                            val inMonth = dayNum in 1..daysInMonth
                            val isToday = inMonth && monthOffset == 0 && dayNum == today.dayOfMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(cellH),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (inMonth) {
                                    Box(
                                        modifier = Modifier
                                            .size(cellH)
                                            .clip(CircleShape)
                                            .background(if (isToday) accent else Color.Transparent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            color = if (isToday) palette.bg else text.copy(alpha = 0.86f),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = dayFont,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(glyph: String, label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(18.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(palette.surfaceSecondary.copy(alpha = 0.20f))
            .semantics { contentDescription = label }
            .bentoControlClickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

// ---- TEXT NOTE (expandable text box) ----

@Composable
fun BentoNotesCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalLynCardOverrides.current["notes_widget"]?.accent ?: palette.accentAmber
    val clean = LocalLynClean.current
    val doc = remember(card.text, card.note) { NoteDocs.fromCard(card.text, card.note) }

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(editMode, onClick = onOpen, onLongClick = onLongPress),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 150.dp || maxH < 100.dp
        val pad = if (compact) 10.dp else 14.dp
        val lineCount = ((maxH - pad * 2 - 18.dp).value / 15f).toInt().coerceIn(1, 24)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
        ) {
            if (!clean.hideStatusLabels) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(11.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "NOTE",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                    )
                }
            }
            if (doc.isEmpty) {
                if (!clean.hideControllerHelp) {
                    Text(
                        text = "TAP TO WRITE A NOTE",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        maxLines = lineCount,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                NotePreview(
                    doc = doc,
                    fallbackColor = text,
                    accent = accent,
                    lineBudget = lineCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                )
            }
        }
    }
}

// ---- MEMORY ----

private data class MemoryReading(
    val usedPercent: Int = 0,
    val usedText: String = "--",
    val totalText: String = "--",
)

private fun readMemoryReading(context: Context): MemoryReading = runCatching {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        ?: return@runCatching MemoryReading()
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    val total = info.totalMem.coerceAtLeast(1L)
    val avail = info.availMem.coerceAtLeast(0L)
    val used = (total - avail).coerceAtLeast(0L)
    val percent = ((used * 100) / total).toInt().coerceIn(0, 100)
    MemoryReading(
        usedPercent = percent,
        usedText = Formatter.formatShortFileSize(context, used).uppercase(Locale.getDefault()),
        totalText = Formatter.formatShortFileSize(context, total).uppercase(Locale.getDefault()),
    )
}.getOrDefault(MemoryReading())

@Composable
fun BentoMemoryCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalLynCardOverrides.current["memory_widget"]?.accent ?: palette.accentAmber
    val clean = LocalLynClean.current
    val context = LocalContext.current
    var reading by remember { mutableStateOf(readMemoryReading(context)) }
    LaunchedEffect(Unit) {
        while (isActive) {
            reading = readMemoryReading(context)
            delay(30_000L)
        }
    }

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxH < 100.dp || maxW < 170.dp
        val pad = if (compact) 10.dp else 14.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!clean.hideStatusLabels) {
                        Text(
                            text = "MEMORY USED",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        maxLines = 1,
                    )
                }
            } else {
                if (!clean.hideStatusLabels) {
                    Text(
                        text = "MEMORY USED",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = (maxH.value * 0.30f).coerceIn(24f, 42f).sp,
                        lineHeight = (maxH.value * 0.30f).coerceIn(24f, 42f).sp * 1.05f,
                        maxLines = 1,
                    )
                    if (!clean.hideStatusLabels) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${reading.usedText} / ${reading.totalText} USED",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }
            Column {
                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
                LevelBar(
                    fraction = reading.usedPercent / 100f,
                    track = text.copy(alpha = 0.14f),
                    fill = accent,
                )
            }
        }
    }
}

// ---- UPTIME ----

private fun formatUptime(ms: Long): String {
    val totalSec = ms.coerceAtLeast(0L) / 1000L
    val days = totalSec / 86400
    val hours = (totalSec % 86400) / 3600
    val minutes = (totalSec % 3600) / 60
    return if (days > 0) {
        "${days}D ${hours.toString().padStart(2, '0')}H ${minutes.toString().padStart(2, '0')}M"
    } else {
        "${hours.toString().padStart(2, '0')}H ${minutes.toString().padStart(2, '0')}M"
    }
}

@Composable
fun BentoUptimeCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalLynCardOverrides.current["uptime_widget"]?.accent ?: palette.accentCoral
    val clean = LocalLynClean.current
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (isActive) {
            tick = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val uptime = remember(tick) { formatUptime(SystemClock.elapsedRealtime()) }
    val today = remember(tick) { LocalDate.now() }
    val locale = Locale.getDefault()
    val week = remember(tick) { today.get(WeekFields.of(locale).weekOfWeekBasedYear()) }
    val detail = remember(tick) {
        "WEEK ${week.toString().padStart(2, '0')} · DAY ${today.dayOfYear.toString().padStart(3, '0')}"
    }

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxH < 90.dp || maxW < 150.dp
        val pad = if (compact) 10.dp else 14.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!clean.hideStatusLabels) {
                Text(
                    text = "UPTIME",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                )
            }
            Text(
                text = uptime,
                color = text,
                fontWeight = FontWeight.Bold,
                fontSize = (maxH.value * 0.27f).coerceIn(15f, 34f).sp,
                lineHeight = (maxH.value * 0.27f).coerceIn(15f, 34f).sp * 1.06f,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!clean.hideStatusLabels) {
                Text(
                    text = detail,
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compact) 8.sp else 9.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Card radius in dp, shared by grid and cards. */
@Composable
fun bentoCardRadius(): Dp = LocalLynGeometry.current.cardRadiusDp.coerceIn(0f, 40f).dp
