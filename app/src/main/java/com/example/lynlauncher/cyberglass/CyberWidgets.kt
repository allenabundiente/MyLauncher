package com.example.lynlauncher.cyberglass

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.ui.NextGlyph
import com.example.lynlauncher.ui.controllerDialog
import com.example.lynlauncher.ui.NowPlayingState
import com.example.lynlauncher.ui.PlayPauseGlyph
import com.example.lynlauncher.ui.PrevGlyph
import com.example.lynlauncher.ui.glass
import com.example.lynlauncher.ui.navClickable
import com.example.lynlauncher.ui.navCombinedClickable
import com.example.lynlauncher.ui.navFocus
import com.example.lynlauncher.ui.navSlider
import com.example.lynlauncher.ui.readBatteryReading
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Cyber Glass desktop widgets: the add-on's own HUD cards. Types start with "cg_" so saved
 * data stays apart from the classic LYN widgets. Each type has up to two variants; the variant
 * is stored in the widget's variant field. Alarm time and on state live in the widget's alarm
 * and alarmOn fields. Everything is validated and clamped by the desktop widget codec.
 */
object CyberWidgets {
    const val CG_MUSIC = "cg_music"
    const val CG_NOTES = "cg_notes"
    const val CG_CLOCK = "cg_clock"
    const val CG_ALARM = "cg_alarm"
    const val CG_HUD = "cg_hud"

    val TYPES: List<String> = listOf(CG_MUSIC, CG_NOTES, CG_CLOCK, CG_ALARM, CG_HUD)

    const val VAR_DISC = "disc"
    const val VAR_WAVE = "wave"
    const val VAR_CHECKLIST = "checklist"
    const val VAR_PAD = "pad"
    const val VAR_DIGITAL = "digital"
    const val VAR_HUD = "hud"
    const val VAR_RING = "ring"
    const val VAR_BAR = "bar"
    const val VAR_ARCS = "arcs"
    const val VAR_BARS = "bars"

    const val DEFAULT_ALARM = "07:00"
    private val ALARM = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun isType(type: String?): Boolean = type?.trim()?.lowercase()?.let { it in TYPES } == true

    /** Unique key for a Cyber widget on a HOME page. Keeps its style and alarm apart from desktop widgets. */
    fun homeKey(layoutVariant: String, cardId: String): String = "home:$layoutVariant:$cardId"

    fun label(type: String): String = when (type) {
        CG_MUSIC -> "CYBER MUSIC"
        CG_NOTES -> "CYBER NOTES"
        CG_CLOCK -> "CYBER CLOCK"
        CG_ALARM -> "CYBER ALARM"
        CG_HUD -> "CYBER HUD"
        else -> "CYBER WIDGET"
    }

    fun hint(type: String): String = when (type) {
        CG_MUSIC -> "Spinning disc, title and music controls. Two styles."
        CG_NOTES -> "Checklist note. Tap to edit like HOME notes."
        CG_CLOCK -> "Digital clock with an optional HUD bar. Two styles."
        CG_ALARM -> "In-app alarm time with plus, minus and on or off."
        CG_HUD -> "Battery and storage as segmented arcs or HUD bars."
        else -> "Cyber Glass desktop widget."
    }

    fun variants(type: String): List<String> = when (type) {
        CG_MUSIC -> listOf(VAR_DISC, VAR_WAVE)
        CG_NOTES -> listOf(VAR_CHECKLIST, VAR_PAD)
        CG_CLOCK -> listOf(VAR_DIGITAL, VAR_HUD)
        CG_ALARM -> listOf(VAR_RING, VAR_BAR)
        CG_HUD -> listOf(VAR_ARCS, VAR_BARS)
        else -> emptyList()
    }

    fun defaultVariant(type: String): String? = variants(type).firstOrNull()

    fun cleanVariant(type: String, raw: String?): String {
        val value = raw?.trim()?.lowercase()
        return variants(type).firstOrNull { it == value } ?: defaultVariant(type) ?: "default"
    }

    fun variantLabel(type: String, variant: String?): String = when (cleanVariant(type, variant)) {
        VAR_DISC -> "SPINNING DISC"
        VAR_WAVE -> "SOUND BARS"
        VAR_CHECKLIST -> "CHECKLIST"
        VAR_PAD -> "PAD"
        VAR_DIGITAL -> "DIGITAL"
        VAR_HUD -> "HUD BAR"
        VAR_RING -> "RING"
        VAR_BAR -> "BAR"
        VAR_ARCS -> "SEGMENTED ARCS"
        VAR_BARS -> "HUD BARS"
        else -> "DEFAULT"
    }

    fun variantHint(type: String, variant: String?): String = when (cleanVariant(type, variant)) {
        VAR_DISC -> "A SPINNING RECORD WITH THE ALBUM ART AND CONTROLS"
        VAR_WAVE -> "ANIMATED SOUND BARS WITH THE TITLE AND CONTROLS"
        VAR_CHECKLIST -> "TICK BOXES FROM THE RICH NOTE CHECKLIST"
        VAR_PAD -> "A SHORT TEXT PREVIEW OF THE NOTE"
        VAR_DIGITAL -> "BIG MONO TIME AND DATE"
        VAR_HUD -> "TIME PLUS SEGMENTED HOUR AND MINUTE BARS"
        VAR_RING -> "A DIAL RING AROUND THE ALARM TIME"
        VAR_BAR -> "A HUD BAR ABOVE THE ALARM TIME"
        VAR_ARCS -> "TWO SEGMENTED ARCS FOR BATTERY AND STORAGE"
        VAR_BARS -> "TWO HUD SEGMENT BARS FOR BATTERY AND STORAGE"
        else -> "STANDARD STYLE"
    }

    /** Default size in desktop fractions for a new Cyber widget. */
    fun defaultSize(type: String): Pair<Float, Float> = when (type) {
        CG_MUSIC -> 0.34f to 0.26f
        CG_NOTES -> 0.28f to 0.28f
        CG_CLOCK -> 0.28f to 0.22f
        CG_ALARM -> 0.26f to 0.26f
        CG_HUD -> 0.34f to 0.28f
        else -> 0.26f to 0.24f
    }

    fun cleanAlarm(raw: String?): String {
        val value = raw?.trim().orEmpty()
        return if (ALARM.matches(value)) value else DEFAULT_ALARM
    }

    /** Shifts an HH:MM alarm time by [minutes], wrapping around midnight. */
    fun shiftAlarm(time: String, minutes: Int): String {
        val clean = cleanAlarm(time)
        val hour = clean.substring(0, 2).toIntOrNull() ?: 7
        val minute = clean.substring(3, 5).toIntOrNull() ?: 0
        val total = ((hour * 60 + minute + minutes) % 1440 + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    /** Flips the checked state of checklist item [index] in an encoded note. Null when it cannot. */
    fun toggleNoteItem(note: String?, index: Int): String? {
        val doc = NoteDocs.decode(note) ?: return null
        if (index !in doc.items.indices) return null
        val items = doc.items.toMutableList()
        val item = items[index]
        items[index] = item.copy(checked = !item.checked)
        return NoteDocs.encode(doc.copy(items = items))
    }

    /** Title for a desktop widget, both classic and Cyber types. */
    fun displayName(type: String): String = if (isType(type)) {
        label(type)
    } else {
        com.example.lynlauncher.plugin.BentoCardTypes.label(type)
    }
}

// ---- cards ----

/**
 * Draws one Cyber Glass desktop widget card inside the glass wrapper of the desktop widget
 * layer. Long press always opens the widget options. Notes also open the note editor on tap.
 */
@Composable
fun CyberWidgetCard(
    widget: DesktopWidget,
    musicState: NowPlayingState,
    onLongPress: () -> Unit,
    onNote: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onAlarm: (String, Boolean) -> Unit,
    onSeek: (Float) -> Unit = {},
    onToggleNoteItem: (Int) -> Unit = {},
    editMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val variant = CyberWidgets.cleanVariant(widget.type, widget.variant)
    // Controls inside the widget read this handler. Tap runs the control, long press opens options.
    // In HOME edit mode the gestures turn off so the grid can drag and resize the card.
    CompositionLocalProvider(
        LocalCyberWidgetLongPress provides onLongPress,
        LocalCyberWidgetEditing provides editMode,
    ) {
        when (widget.type) {
            CyberWidgets.CG_MUSIC -> CyberMusicCard(
                state = musicState,
                variant = variant,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeek = onSeek,
                onLongPress = onLongPress,
                modifier = modifier,
            )
            CyberWidgets.CG_NOTES -> CyberNotesCard(
                widget = widget,
                variant = variant,
                onNote = onNote,
                onToggleItem = onToggleNoteItem,
                onLongPress = onLongPress,
                modifier = modifier,
            )
            CyberWidgets.CG_CLOCK -> {
                val now = rememberClockTick(1000L)
                CyberClockCard(
                    variant = variant,
                    now = now,
                    onLongPress = onLongPress,
                    modifier = modifier,
                )
            }
            CyberWidgets.CG_ALARM -> {
                val now = rememberClockTick(1000L)
                CyberAlarmCard(
                    widget = widget,
                    variant = variant,
                    now = now,
                    onAlarm = onAlarm,
                    onLongPress = onLongPress,
                    modifier = modifier,
                )
            }
            CyberWidgets.CG_HUD -> CyberHudCard(
                variant = variant,
                onLongPress = onLongPress,
                modifier = modifier,
            )
            else -> Box(modifier.fillMaxSize())
        }
    }
}

/** Long press handler of the Cyber widget that hosts a control. Opens the widget options. */
private val LocalCyberWidgetLongPress = staticCompositionLocalOf<() -> Unit> { {} }

/** True while the card sits in a HOME edit grid, where controls must not take touches. */
private val LocalCyberWidgetEditing = staticCompositionLocalOf { false }

/** Tap runs the control; long press opens the widget options. */
@Composable
private fun Modifier.cyberControlClickable(
    onClickLabel: String?,
    onClick: () -> Unit,
): Modifier {
    if (LocalCyberWidgetEditing.current) return this
    val longPress = LocalCyberWidgetLongPress.current
    return this.navCombinedClickable(
        onClickLabel = onClickLabel,
        onLongClickLabel = "Widget options",
        onLongClick = { longPress() },
        onClick = onClick,
    )
}

/** Card root tap and long press. Off in HOME edit mode so the grid owns the gestures. */
@Composable
private fun Modifier.cyberCardClicks(
    onClickLabel: String,
    onLongPress: () -> Unit,
    onClick: (() -> Unit)? = null,
): Modifier {
    if (LocalCyberWidgetEditing.current) return this
    return if (onClick != null) {
        this.navCombinedClickable(
            onClickLabel = onClickLabel,
            onLongClickLabel = "Widget options",
            onLongClick = onLongPress,
            onClick = onClick,
        )
    } else {
        this.navCombinedClickable(
            onClickLabel = onClickLabel,
            onLongClickLabel = "Widget options",
            onLongClick = onLongPress,
        ) {}
    }
}

@Composable
private fun rememberClockTick(periodMs: Long): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            delay(periodMs)
        }
    }
    return now
}

@Composable
private fun CyberControlButton(
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .size(30.dp)
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .cyberControlClickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun rememberPlayPosition(state: NowPlayingState): Long {
    var nowMs by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(state.isPlaying) {
        while (isActive) {
            nowMs = SystemClock.elapsedRealtime()
            delay(500L)
        }
    }
    val baseAt = remember(state.positionMs, state.isPlaying, state.title) { SystemClock.elapsedRealtime() }
    val elapsed = if (state.isPlaying) (nowMs - baseAt).coerceAtLeast(0L) else 0L
    val raw = state.positionMs + elapsed
    return if (state.durationMs > 0L) raw.coerceIn(0L, state.durationMs) else raw
}

private fun formatMs(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return (total / 60L).toString() + ":" + (total % 60L).toString().padStart(2, '0')
}

/** Compact seek bar. Tap or drag to move the track. Draws nothing when the app gives no length. */
@Composable
private fun CyberSeekRow(state: NowPlayingState, onSeek: (Float) -> Unit) {
    if (state.durationMs <= 0L) return
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val position = rememberPlayPosition(state)
    val currentLongPress by rememberUpdatedState(LocalCyberWidgetLongPress.current)
    val editing = LocalCyberWidgetEditing.current
    var dragging by remember { mutableStateOf<Float?>(null) }
    val fraction = dragging ?: (position.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    val shownMs = if (dragging != null) (state.durationMs * fraction).toLong() else position
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = formatMs(shownMs),
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 7.sp,
            maxLines = 1,
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .pointerInput(state.durationMs, onSeek, editing) {
                    if (editing) return@pointerInput
                    detectTapGestures(
                        onLongPress = { currentLongPress() },
                        onTap = { offset ->
                            val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek(f)
                        },
                    )
                }
                .pointerInput(state.durationMs, onSeek, editing) {
                    if (editing) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragging = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dragging = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            dragging?.let { onSeek(it) }
                            dragging = null
                        },
                        onDragCancel = { dragging = null },
                    )
                },
        ) {
            val cy = size.height / 2f
            val track = 3.dp.toPx()
            drawRoundRect(
                color = palette.surfaceSecondary.copy(alpha = 0.35f),
                topLeft = Offset(0f, cy - track / 2f),
                size = Size(size.width, track),
                cornerRadius = CornerRadius(track / 2f, track / 2f),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, cy - track / 2f),
                size = Size(size.width * fraction, track),
                cornerRadius = CornerRadius(track / 2f, track / 2f),
            )
            drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(size.width * fraction, cy))
        }
        Text(
            text = formatMs(state.durationMs),
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 7.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CyberMusicCard(
    state: NowPlayingState,
    variant: String,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val effects = LocalLynEffects.current
    val calm = effects.reducedMotion || effects.performance
    val loop = rememberInfiniteTransition(label = "cyberDisc")
    val angle by loop.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "cyberDiscAngle",
    )
    val wavePhase by loop.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "cyberWavePhase",
    )
    val rotation = if (state.isPlaying && !calm) angle else 0f
    val phase = if (state.isPlaying && !calm) wavePhase else 0f
    val root = modifier
        .fillMaxSize()
        .cyberCardClicks(onClickLabel = "Music widget", onLongPress = onLongPress)
        .padding(10.dp)
    if (variant == CyberWidgets.VAR_WAVE) {
        Column(modifier = root, verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "NO ACTIVE SESSION" },
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.artist.ifBlank { "OPEN A MUSIC APP TO START" },
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CyberControlButton("Previous track", onPrev) { PrevGlyph(palette.textOnDark, iconSize = 13.dp) }
                CyberControlButton("Play or pause", onTogglePlay) {
                    PlayPauseGlyph(state.isPlaying, palette.textOnDark, iconSize = 14.dp)
                }
                CyberControlButton("Next track", onNext) { NextGlyph(palette.textOnDark, iconSize = 13.dp) }
            }
            CyberSeekRow(state = state, onSeek = onSeek)
            Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val bars = 22
                val gap = 3.dp.toPx()
                val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(1f)
                val rad = (phase * PI / 180.0)
                for (i in 0 until bars) {
                    val t = rad + i * 0.62
                    val amp = if (state.isPlaying) 0.35f + 0.65f * ((sin(t) + 1f) / 2f).toFloat() else 0.25f
                    val h = (size.height * amp).coerceAtLeast(2f)
                    val x = i * (bw + gap)
                    drawRoundRect(
                        color = accent.copy(alpha = 0.45f + 0.55f * amp),
                        topLeft = Offset(x, size.height - h),
                        size = Size(bw, h),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    )
                }
            }
        }
    } else {
        Row(
            modifier = root,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val discSize = 56.dp
            Box(
                modifier = Modifier.size(discSize),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(color = palette.surfaceSecondary.copy(alpha = 0.22f), radius = r)
                    if (state.artwork == null) {
                        drawCircle(color = accent.copy(alpha = 0.25f), radius = r * 0.62f)
                        drawCircle(color = accent, radius = r * 0.16f)
                        if (state.isPlaying) {
                            drawArc(
                                color = accent,
                                startAngle = -90f + rotation,
                                sweepAngle = 70f,
                                useCenter = false,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    drawCircle(color = accent.copy(alpha = 0.9f), radius = r, style = Stroke(width = 1.6.dp.toPx()))
                }
                if (state.artwork != null) {
                    Image(
                        bitmap = state.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(CircleShape)
                            .graphicsLayer { rotationZ = rotation },
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceContrast),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "NO ACTIVE SESSION" },
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.artist.ifBlank { "OPEN A MUSIC APP TO START" },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                CyberSeekRow(state = state, onSeek = onSeek)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    CyberControlButton("Previous track", onPrev) { PrevGlyph(palette.textOnDark, iconSize = 12.dp) }
                    CyberControlButton("Play or pause", onTogglePlay) {
                        PlayPauseGlyph(state.isPlaying, palette.textOnDark, iconSize = 13.dp)
                    }
                    CyberControlButton("Next track", onNext) { NextGlyph(palette.textOnDark, iconSize = 12.dp) }
                }
            }
        }
    }
}

@Composable
private fun CyberNotesCard(
    widget: DesktopWidget,
    variant: String,
    onNote: () -> Unit,
    onToggleItem: (Int) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val doc = remember(widget.note, widget.text) { NoteDocs.decode(widget.note) }
    val plainText = remember(widget.text) {
        widget.text?.filterNot { it.isISOControl() && it != '\n' }?.trim().orEmpty()
    }
    val body = remember(doc, plainText) {
        doc?.spans?.joinToString(" ") { it.text }?.trim().orEmpty().ifEmpty { plainText }
    }
    val header = doc?.headerText?.trim().orEmpty().ifEmpty { "NOTE" }
    val items = doc?.items.orEmpty()
    Column(
        modifier = modifier
            .fillMaxSize()
            .cyberCardClicks(onClickLabel = "Edit note", onLongPress = onLongPress, onClick = onNote)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = header.uppercase().take(22),
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (variant == CyberWidgets.VAR_PAD) {
            Text(
                text = body.ifEmpty { "TAP TO EDIT NOTE" },
                color = if (body.isEmpty()) palette.mutedText else palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            if (body.isNotEmpty()) {
                Text(
                    text = body.take(90),
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (items.isEmpty() && body.isEmpty()) {
                Text(
                    text = "NO CHECKLIST ITEMS. TAP TO EDIT NOTE.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
            items.take(5).forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .cyberControlClickable(onClickLabel = "Toggle ${item.text}") { onToggleItem(index) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Canvas(modifier = Modifier.size(11.dp)) {
                        val s = size.minDimension
                        drawRoundRect(
                            color = if (item.checked) accent.copy(alpha = 0.35f) else palette.surfaceSecondary.copy(alpha = 0.20f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        )
                        drawRoundRect(
                            color = accent.copy(alpha = 0.8f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        if (item.checked) {
                            val check = Path().apply {
                                moveTo(s * 0.20f, s * 0.52f)
                                lineTo(s * 0.42f, s * 0.74f)
                                lineTo(s * 0.82f, s * 0.26f)
                            }
                            drawPath(check, color = accent, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    Text(
                        text = item.text.take(34),
                        color = if (item.checked) palette.mutedText else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CyberClockCard(
    variant: String,
    now: LocalDateTime,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val time = remember(now) { now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())) }
    val seconds = remember(now) { now.format(DateTimeFormatter.ofPattern("ss", Locale.getDefault())) }
    val date = remember(now) { now.format(DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())).uppercase() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .cyberCardClicks(onClickLabel = "Clock widget", onLongPress = onLongPress)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = time,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = seconds,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        Text(
            text = date,
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (variant == CyberWidgets.VAR_HUD) {
            Spacer(Modifier.height(8.dp))
            CyberSegmentedBar(
                fraction = (now.hour * 60 + now.minute) / 1440f,
                segments = 24,
                accent = accent,
                height = 8.dp,
            )
            Spacer(Modifier.height(4.dp))
            CyberSegmentedBar(
                fraction = now.minute / 60f,
                segments = 30,
                accent = accent,
                height = 5.dp,
            )
        }
    }
}

@Composable
private fun CyberAlarmCard(
    widget: DesktopWidget,
    variant: String,
    now: LocalDateTime,
    onAlarm: (String, Boolean) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val feedback = LocalLynFeedback.current
    val context = LocalContext.current
    val systemAlarm = remember { CyberAlarmScheduler.canPostNotifications(context) }
    val time = CyberWidgets.cleanAlarm(widget.alarm)
    // ASCII digits for the compare, so the alarm also fires in locales with other digit shapes.
    val minuteKey = remember(now) { now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)) }
    val currentTime = remember(now) { now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US)) }
    val fires = widget.alarmOn && currentTime == time
    var silencedKey by remember(widget.id) { mutableStateOf("") }
    val ringing = fires && silencedKey != minuteKey
    LaunchedEffect(ringing) {
        // With notification permission the system alarm note rings. Without it the widget rings.
        if (ringing && !systemAlarm) feedback?.toggle()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .cyberCardClicks(onClickLabel = "Alarm widget", onLongPress = onLongPress)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ALARM",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (widget.alarmOn) "ON" else "OFF",
                color = if (widget.alarmOn) accent else palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (variant == CyberWidgets.VAR_RING) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    val stroke = 3.dp.toPx()
                    drawCircle(
                        color = accent.copy(alpha = 0.18f),
                        style = Stroke(width = stroke),
                    )
                    drawArc(
                        color = if (widget.alarmOn) accent else accent.copy(alpha = 0.35f),
                        startAngle = -90f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (ringing) {
                        drawCircle(color = accent.copy(alpha = 0.45f), radius = size.minDimension * 0.18f)
                    }
                }
            }
            Text(
                text = time,
                color = if (widget.alarmOn) palette.textOnDark else palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
        if (variant == CyberWidgets.VAR_BAR) {
            CyberSegmentedBar(
                fraction = if (widget.alarmOn) 1f else 0.25f,
                segments = 16,
                accent = accent,
                height = 5.dp,
            )
            Spacer(Modifier.height(4.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                CyberMiniChip("-15") { onAlarm(CyberWidgets.shiftAlarm(time, -15), widget.alarmOn) }
                CyberMiniChip("+15") { onAlarm(CyberWidgets.shiftAlarm(time, 15), widget.alarmOn) }
                CyberMiniChip(if (widget.alarmOn) "TURN OFF" else "TURN ON") {
                    onAlarm(time, !widget.alarmOn)
                }
            }
            if (ringing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ALARM RINGING",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.weight(1f),
                    )
                    CyberMiniChip("STOP") {
                        silencedKey = minuteKey
                        CyberAlarmScheduler.dismiss(context, widget.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberMiniChip(label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 26.dp)
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .cyberControlClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CyberHudCard(
    variant: String,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val context = LocalContext.current
    var battery by remember { mutableStateOf(readBatteryReading(context)) }
    var storage by remember { mutableStateOf(readStoragePercent()) }
    var memory by remember { mutableStateOf(readMemoryPercent(context)) }
    var network by remember { mutableStateOf(readNetworkLabel(context)) }
    var uptime by remember { mutableStateOf(readUptimeLabel()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            battery = readBatteryReading(context)
            storage = readStoragePercent()
            memory = readMemoryPercent(context)
            network = readNetworkLabel(context)
            uptime = readUptimeLabel()
            delay(10_000L)
        }
    }
    val batPercent = battery.percent
    val batText = batPercent?.let { "$it%" } ?: "--"
    val batFraction = if (batPercent != null) batPercent / 100f else 0f
    val storeFraction = (storage / 100f).coerceIn(0f, 1f)
    val openBattery = { openCyberSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS) }
    val openStorage = { openCyberSettings(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }
    val root = modifier
        .fillMaxSize()
        .cyberCardClicks(onClickLabel = "Battery and storage widget", onLongPress = onLongPress)
    if (variant == CyberWidgets.VAR_BARS) {
        Column(
            modifier = root.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
        ) {
            HudBarRow(
                label = "BATTERY",
                value = if (battery.charging) "$batText CHARGING" else batText,
                fraction = batFraction,
                accent = accent,
                modifier = Modifier.cyberControlClickable(onClickLabel = "Battery settings") { openBattery() },
            )
            HudBarRow(
                label = "STORAGE",
                value = "$storage%",
                fraction = storeFraction,
                accent = palette.accentAmber,
                modifier = Modifier.cyberControlClickable(onClickLabel = "Storage settings") { openStorage() },
            )
            HudExtraRow(memory = memory, network = network, uptime = uptime)
        }
    } else {
        Column(
            modifier = root.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudArc(
                    label = "BATTERY",
                    value = batText,
                    fraction = batFraction,
                    accent = accent,
                    onClick = { openBattery() },
                    modifier = Modifier.weight(1f),
                )
                HudArc(
                    label = "STORAGE",
                    value = "$storage%",
                    fraction = storeFraction,
                    accent = palette.accentAmber,
                    onClick = { openStorage() },
                    modifier = Modifier.weight(1f),
                )
            }
            HudExtraRow(memory = memory, network = network, uptime = uptime)
        }
    }
}

@Composable
private fun HudBarRow(
    label: String,
    value: String,
    fraction: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        CyberSegmentedBar(fraction = fraction, segments = 20, accent = accent, height = 10.dp)
    }
}

@Composable
private fun HudArc(
    label: String,
    value: String,
    fraction: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Box(
        modifier = modifier
            .height(80.dp)
            .cyberControlClickable(onClickLabel = "$label settings") { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = min(size.width, size.height)
            val stroke = (diameter * 0.13f).coerceAtLeast(3.dp.toPx())
            val radius = (diameter - stroke) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val segments = 20
            val start = 135f
            val sweep = 270f
            val active = (fraction.coerceIn(0f, 1f) * segments)
            for (i in 0 until segments) {
                val a0 = start + sweep * (i + 0.12f) / segments
                val a1 = start + sweep * (i + 0.88f) / segments
                drawArc(
                    color = if (i < active) accent else palette.surfaceSecondary.copy(alpha = 0.22f),
                    startAngle = a0,
                    sweepAngle = a1 - a0,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
            )
            Text(
                text = label,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 6.sp,
                letterSpacing = 0.7.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HudExtraRow(memory: Int, network: String, uptime: String) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "MEM $memory%",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
        Text(
            text = network,
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
        Text(
            text = "UP $uptime",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

private fun readMemoryPercent(context: Context): Int = runCatching {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    if (info.totalMem <= 0L) return 0
    (((info.totalMem - info.availMem) * 100L) / info.totalMem).toInt().coerceIn(0, 100)
}.getOrDefault(0)

private fun readNetworkLabel(context: Context): String = runCatching {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return "OFF"
    val network = manager.activeNetwork ?: return "OFF"
    val caps = manager.getNetworkCapabilities(network) ?: return "OFF"
    when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "LAN"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "MOBILE"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> "NET"
        else -> "OFF"
    }
}.getOrDefault("OFF")

private fun readUptimeLabel(): String {
    val totalMinutes = SystemClock.elapsedRealtime() / 60_000L
    val days = totalMinutes / 1440L
    val hours = (totalMinutes % 1440L) / 60L
    val minutes = totalMinutes % 60L
    return if (days > 0L) "${days}D ${hours}H" else String.format(Locale.US, "%d:%02d", hours, minutes)
}

private fun openCyberSettings(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Segmented HUD bar: [segments] rounded blocks, filled up to [fraction]. */
@Composable
fun CyberSegmentedBar(
    fraction: Float,
    segments: Int,
    accent: Color,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val count = segments.coerceAtLeast(1)
        val gap = 2.dp.toPx()
        val width = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
        val radius = CornerRadius(size.height * 0.3f, size.height * 0.3f)
        val active = fraction.coerceIn(0f, 1f) * count
        for (i in 0 until count) {
            val lit = i < active
            drawRoundRect(
                color = if (lit) accent else palette.surfaceSecondary.copy(alpha = 0.20f),
                topLeft = Offset(i * (width + gap), 0f),
                size = Size(width, size.height),
                cornerRadius = radius,
            )
        }
    }
}

private fun readStoragePercent(): Int {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val free = stat.availableBytes.coerceIn(0L, total)
        (((total - free) * 100L) / total).toInt().coerceIn(0, 100)
    }.getOrDefault(0)
}

// ---- dialogs ----

/** Style picker for the variants of a Cyber Glass desktop widget. */
@Composable
internal fun CyberWidgetVariantDialog(
    widgetType: String,
    variant: String?,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val current = CyberWidgets.cleanVariant(widgetType, variant)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "STYLE · ${CyberWidgets.label(widgetType)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                CyberDialogChip("CLOSE", onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            CyberWidgets.variants(widgetType).forEach { style ->
                val active = style == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp)
                        .navFocus(RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .navClickable(onClickLabel = CyberWidgets.variantLabel(widgetType, style)) {
                            onPick(style)
                        }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accentCoral else palette.accentAmber),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = CyberWidgets.variantLabel(widgetType, style) + if (active) " · ACTIVE" else "",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = CyberWidgets.variantHint(widgetType, style),
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = ">",
                        color = if (active) palette.accentCoral else palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

/**
 * Per-widget Cyber Glass style. Each control offers GLOBAL to follow the add-on settings,
 * or its own accent, corner style, border decoration, blur and opacity.
 */
@Composable
internal fun CyberWidgetStyleDialog(
    widgetType: String,
    style: CyberWidgetStyle,
    global: CyberGlassSettings,
    onSave: (CyberWidgetStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    var draft by remember(style) { mutableStateOf(CyberWidgetStyle.clean(style)) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CYBER STYLE · ${CyberWidgets.displayName(widgetType)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                CyberDialogChip("CLOSE", onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {
                CyberDialogChips(
                    label = "ACCENT",
                    options = listOf("GLOBAL" to (draft.accent == CyberWidgetStyle.DEFAULT)) +
                        CyberAccents.ALL.map { CyberAccents.label(it) to (draft.accent == it) },
                ) { index ->
                    draft = draft.copy(
                        accent = if (index == 0) CyberWidgetStyle.DEFAULT else CyberAccents.ALL[index - 1],
                    )
                }
                CyberDialogChips(
                    label = "CORNER STYLE",
                    options = listOf("GLOBAL" to (draft.corner == CyberWidgetStyle.DEFAULT)) +
                        CyberCorners.ALL.map { CyberCorners.label(it) to (draft.corner == it) },
                ) { index ->
                    draft = draft.copy(
                        corner = if (index == 0) CyberWidgetStyle.DEFAULT else CyberCorners.ALL[index - 1],
                    )
                }
                CyberDialogChips(
                    label = "BORDER DECORATION",
                    options = listOf("GLOBAL" to (draft.border == CyberWidgetStyle.DEFAULT)) +
                        CyberBorders.ALL.map { CyberBorders.label(it) to (draft.border == it) },
                ) { index ->
                    draft = draft.copy(
                        border = if (index == 0) CyberWidgetStyle.DEFAULT else CyberBorders.ALL[index - 1],
                    )
                }
                CyberDialogSlider(
                    label = "BLUR STRENGTH",
                    value = draft.blur,
                    globalValue = global.blur,
                    follows = draft.blur < 0f,
                    range = 0f..1f,
                    format = { (it * 100).toInt().toString() + "%" },
                    onFollow = { draft = draft.copy(blur = CyberWidgetStyle.FOLLOW) },
                    onValue = { next -> draft = draft.copy(blur = next) },
                )
                CyberDialogSlider(
                    label = "GLASS OPACITY",
                    value = draft.opacity,
                    globalValue = global.opacity,
                    follows = draft.opacity < 0f,
                    range = 0.4f..1f,
                    format = { (it * 100).toInt().toString() + "%" },
                    onFollow = { draft = draft.copy(opacity = CyberWidgetStyle.FOLLOW) },
                    onValue = { next -> draft = draft.copy(opacity = next) },
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CyberDialogChip("USE GLOBAL FOR ALL", onClick = {
                    draft = CyberWidgetStyle.NONE
                })
                CyberDialogChip("SAVE", accent = true, onClick = { onSave(CyberWidgetStyle.clean(draft)) })
            }
        }
    }
}

@Composable
private fun CyberDialogChips(
    label: String,
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    Text(
        text = label,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (text, chosen) ->
            val shape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (chosen) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
                    .then(if (chosen) Modifier.border(1.5.dp, palette.accentAmber, shape) else Modifier)
                    .semantics {
                        contentDescription = text
                        selected = chosen
                    }
                    .navClickable(onClickLabel = text) { onPick(index) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text,
                    color = if (chosen) palette.bg else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                )
            }
        }
    }
}

@Composable
private fun CyberDialogSlider(
    label: String,
    value: Float,
    globalValue: Float,
    follows: Boolean,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onFollow: () -> Unit,
    onValue: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    val shown = if (follows) globalValue else value
    var local by remember(shown, follows) { mutableStateOf(shown) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.9.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CyberDialogChip(
                label = if (follows) "GLOBAL · " + format(local) else "CUSTOM",
                accent = follows,
                onClick = { if (!follows) onFollow() },
            )
        }
    }
    Slider(
        value = local,
        onValueChange = { local = it.coerceIn(range.start, range.endInclusive) },
        onValueChangeFinished = { onValue(local) },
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
                onValue(next)
            }
            .semantics { contentDescription = label },
    )
}

@Composable
private fun CyberDialogChip(
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .navFocus(shape)
            .clip(shape)
            .background(
                if (accent) palette.accentCoral.copy(alpha = 0.85f) else palette.surfaceSecondary.copy(alpha = 0.22f),
            )
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (accent) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}
