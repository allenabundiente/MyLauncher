package com.example.rigellauncher.ui

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.plugin.BentoCard
import com.example.rigellauncher.plugin.BentoCardTypes
import com.example.rigellauncher.plugin.FolderSpec
import com.example.rigellauncher.theme.LocalRigelCardOverrides
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the music card shows. Filled from the active media session. */
@Immutable
data class NowPlayingState(
    val title: String = "NO ACTIVE SESSION",
    val artist: String = "OPEN A MUSIC APP TO START",
    val isPlaying: Boolean = false,
    val hasSession: Boolean = false,
    val artwork: ImageBitmap? = null,
)

/** Glass fill for a card, honoring the pack card overrides. */
@Composable
fun bentoCardFill(card: BentoCard): Color {
    val palette = LocalRigelPalette.current
    val overrides = LocalRigelCardOverrides.current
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
    val palette = LocalRigelPalette.current
    val overrides = LocalRigelCardOverrides.current
    val override = when (card.type) {
        BentoCardTypes.HERO -> overrides["art_widget"]?.text
        BentoCardTypes.MUSIC -> overrides["music_widget"]?.text
        BentoCardTypes.FOLDER -> card.folderId?.let { overrides[it]?.text }
        else -> null
    }
    return override ?: if (fill.luminance() > 0.5f) palette.textOnLight else palette.textOnDark
}

/** Tap and long press for view mode. Edit mode leaves gestures to the grid frame. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.bentoCardClicks(
    editMode: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
): Modifier {
    if (editMode) return this
    return if (onLongClick != null) {
        combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClickLabel = "Edit layout",
            onLongClick = onLongClick,
        )
    } else if (onClick != null) {
        clickable(onClick = onClick)
    } else {
        this
    }
}

// ---- MUSIC ----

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
    val palette = LocalRigelPalette.current
    val override = LocalRigelCardOverrides.current["music_widget"]
    val accent = override?.accent ?: palette.accentAmber
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 190.dp || maxH < 120.dp
        val pad = if (compact) 10.dp else 14.dp
        val artSize = if (compact) 32.dp else 46.dp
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
                    if (!compact || maxW >= 132.dp) {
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
                if (!compact) {
                    Text(
                        text = "RIGEL // AUDIO",
                        color = palette.surfaceSecondary,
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
                if (state.hasSession) {
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val art = state.artwork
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
                            color = palette.surfaceSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, onClickLabel = label) { onClick() },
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
    val palette = LocalRigelPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val accent = LocalRigelCardOverrides.current["art_widget"]?.accent ?: palette.accentAmber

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
            if (!compact) {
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
                    Text(
                        text = "ARTIFACT_04",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        text = "TAP TO CHANGE",
                        color = Color.White.copy(alpha = 0.78f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ArtifactPlaceholder(accent = accent, dot = palette.accentCoral)
                if (!compact) {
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
        if (editMode && selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.92f))
                    .clickable(onClickLabel = "Change hero image") { onPickArt() }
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
    val palette = LocalRigelPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)

    BoxWithConstraints(modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress)) {
        val maxW = maxWidth
        val maxH = maxHeight
        val showSeconds = maxW >= 170.dp && maxH >= 120.dp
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showLabel) {
                Text(
                    text = "LOCAL TIME",
                    color = palette.surfaceSecondary,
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
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            Text(
                text = dateText,
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = if (maxW < 150.dp) 9.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
    val palette = LocalRigelPalette.current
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
                    BatteryGlyph(
                        percent = reading.percent,
                        tint = text,
                        levelColor = levelColor,
                        width = 22.dp,
                        height = 12.dp,
                    )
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
                    Text(
                        text = "BATTERY",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                    )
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
                Text(
                    text = if (reading.charging) "CHARGING" else "ON BATTERY",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp,
                )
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
    val palette = LocalRigelPalette.current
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
                    Text(
                        text = "STORAGE",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
            } else {
                Text(
                    text = "STORAGE",
                    color = palette.accentCoral,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${reading.usedPercent}%",
                        color = text,
                        fontWeight = FontWeight.Bold,
                        fontSize = (maxH.value * 0.30f).coerceIn(24f, 42f).sp,
                        lineHeight = (maxH.value * 0.30f).coerceIn(24f, 42f).sp * 1.05f,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${reading.usedText} / ${reading.totalText} USED",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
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
    val palette = LocalRigelPalette.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val override = card.folderId?.let { LocalRigelCardOverrides.current[it] }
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
                        color = palette.surfaceSecondary,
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
                    if (maxW >= 130.dp) {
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
                if (roomy) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (installed.isEmpty()) {
                            Text(
                                text = "NO APPS INSTALLED",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        } else {
                            installed.take(5).forEach { app -> FolderMiniApp(app) }
                            if (installed.size > 5) {
                                Text(
                                    text = "+${installed.size - 5}",
                                    color = palette.surfaceSecondary,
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
private fun FolderMiniApp(app: AppEntry) {
    val palette = LocalRigelPalette.current
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(iconShape)
            .background(palette.surfacePrimary),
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
                color = palette.textOnLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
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
    val palette = LocalRigelPalette.current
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
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                )
                if (maxW >= 110.dp && maxH >= 70.dp) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = card.packageName?.take(22) ?: "NOT INSTALLED",
                        color = palette.surfaceSecondary,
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
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconShape)
                        .background(palette.surfacePrimary),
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
                            color = palette.textOnLight,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = (iconSize.value * 0.4f).sp,
                        )
                    }
                }
                if (showLabel) {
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

/** Card radius in dp, shared by grid and cards. */
@Composable
fun bentoCardRadius(): Dp = LocalRigelGeometry.current.cardRadiusDp.coerceIn(0f, 40f).dp
