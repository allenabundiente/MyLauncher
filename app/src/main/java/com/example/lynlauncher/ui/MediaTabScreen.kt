package com.example.lynlauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.MediaWaves
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * MEDIA tab: a 3D cover-flow carousel of active sessions plus a glass icon player bar.
 * The center card is full size and shows real album art. Side cards tilt back, get smaller
 * and use a drawn placeholder. Swipe, tap a side card or use PREV/NEXT to move.
 * A customizable sound wave runs behind the carousel. It follows the play state and track data.
 * A music app popup picks the app to open when no session is active. Volume sets media volume.
 */
@Composable
fun MediaTabScreen(
    state: MediaUiState,
    apps: List<AppEntry>,
    launcherState: LauncherUiState,
    launcherViewModel: LauncherViewModel,
    onSelectMusicApp: (String, String) -> Unit,
    onSelectSession: (String) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val geometry = LocalLynGeometry.current
    val effects = LocalLynEffects.current
    val controls by launcherViewModel.controls.collectAsStateWithLifecycle()
    val gap = geometry.gridGapDp.dp
    val sessions = state.sessions
    val selectedIndex = sessions.indexOfFirst { it.key == state.selected?.key }.coerceAtLeast(0)
    var showAppPicker by remember { mutableStateOf(false) }
    var showWaveDialog by remember { mutableStateOf(false) }

    val selected = state.selected
    val albumColor = rememberAlbumGlowColor(selected?.artwork)
    val waveColors = when (controls.mediaWaveColor) {
        MediaWaves.COLOR_ALBUM -> listOf(albumColor ?: palette.accentCoral, palette.accentAmber)
        MediaWaves.COLOR_CORAL -> listOf(palette.accentCoral, palette.accentRose)
        MediaWaves.COLOR_AMBER -> listOf(palette.accentAmber, palette.accentCoral)
        MediaWaves.COLOR_ROSE -> listOf(palette.accentRose, palette.accentCoral)
        else -> listOf(palette.accentCoral, palette.accentAmber, palette.accentRose)
    }
    val trackSeed = remember(selected?.title, selected?.artist) {
        ((selected?.title.orEmpty() + "|" + selected?.artist.orEmpty()).hashCode())
    }
    val energy = 0.65f + ((trackSeed and 0xFF) / 255f) * 0.35f

    Box(modifier = modifier.fillMaxSize()) {
        if (controls.mediaWaveEnabled) {
            SoundWaveBackground(
                playing = selected?.isPlaying == true,
                energy = energy,
                seed = trackSeed,
                style = controls.mediaWaveStyle,
                colors = waveColors,
                speed = controls.mediaWaveSpeed,
                heightScale = controls.mediaWaveHeight,
                animate = !effects.superPerformance && effects.visible && !effects.reducedMotion,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            val showHeader = !clean.hideTitles || !clean.hideSubtitles
            val showCounter = sessions.isNotEmpty() && !clean.hideStatusLabels
            if (showHeader || showCounter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showHeader) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!clean.hideTitles) {
                                Text(
                                    text = "MEDIA // CAROUSEL",
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.2.sp,
                                )
                            }
                            if (!clean.hideSubtitles) {
                                Text(
                                    text = "NOW PLAYING DECK",
                                    color = palette.accentAmber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (showCounter) {
                        Text(
                            text = "${(selectedIndex + 1).toString().padStart(2, '0')} / " +
                                sessions.size.toString().padStart(2, '0'),
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                    MediaPill(
                        label = "WAVE",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                        onClick = { showWaveDialog = true },
                    )
                }
            }

            if (sessions.isEmpty()) {
                EmptyMediaCard(
                    hasAccess = state.hasAccess,
                    musicAppLabel = state.musicAppLabel,
                    onPickMusicApp = { showAppPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.weight(1f))
            } else {
                CoverFlow(
                    sessions = sessions,
                    selectedKey = state.selected?.key,
                    onSelect = onSelectSession,
                    onTogglePlay = onTogglePlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                if (sessions.size in 2..9) {
                    CarouselDots(
                        count = sessions.size,
                        selectedIndex = selectedIndex,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }

            MediaPlayerBar(
                session = selected,
                musicAppLabel = state.musicAppLabel,
                onPickMusicApp = { showAppPicker = true },
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (showAppPicker) {
            MusicAppPickerDialog(
                apps = apps,
                selectedPackage = state.musicAppPackage,
                onDismiss = { showAppPicker = false },
                onPick = { app ->
                    showAppPicker = false
                    onSelectMusicApp(app.packageName, app.label)
                },
            )
        }

        if (showWaveDialog) {
            WaveSettingsDialog(
                controls = controls,
                viewModel = launcherViewModel,
                onDismiss = { showWaveDialog = false },
            )
        }
    }
}

/** Background sound wave. Moves with the play state, the wave speed and the track data. */
@Composable
private fun SoundWaveBackground(
    playing: Boolean,
    energy: Float,
    seed: Int,
    style: String,
    colors: List<Color>,
    speed: Float,
    heightScale: Float,
    animate: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // Super performance stops the frame loop and keeps one still wave shape.
    val phase by produceState(0f, playing, speed, animate) {
        if (!animate) {
            value = 0.35f
            return@produceState
        }
        var last = 0L
        withFrameNanos { now ->
            last = now
            value = 0f
        }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = now
                val rate = if (playing) 2.4f * speed else 0.35f * speed
                value += dt * rate
            }
        }
    }
    Canvas(modifier = modifier) {
        val amp = size.height * heightScale * 0.42f * (if (playing) 1f else 0.16f) * energy
        val midY = size.height * 0.50f
        val w = size.width.coerceAtLeast(1f)
        val primary = colors[0]
        val secondary = colors.getOrElse(1) { primary }
        val tertiary = colors.getOrElse(2) { secondary }
        val seedShift = (seed % 628) / 100f

        when (MediaWaves.cleanStyle(style)) {
            MediaWaves.BARS -> {
                val count = 44
                val barW = (w / count) * 0.55f
                repeat(count) { i ->
                    val xNorm = i / (count - 1f)
                    val edge = sin(xNorm * PI.toFloat()).coerceAtLeast(0f)
                    val wobble = sin(phase * 2.2f + i * 0.55f + seedShift) * 0.5f +
                        sin(phase * 1.3f - i * 0.31f + seedShift * 0.5f) * 0.35f
                    val h = amp * edge * (0.35f + 0.65f * wobble.absoluteValue) * 1.4f
                    if (h < 1f) return@repeat
                    val x = i * (w / count) + (w / count - barW) / 2f
                    val color = when (i % 3) {
                        0 -> primary
                        1 -> secondary
                        else -> tertiary
                    }
                    drawLine(
                        color = color.copy(alpha = 0.45f),
                        start = Offset(x + barW / 2f, midY - h),
                        end = Offset(x + barW / 2f, midY + h),
                        strokeWidth = barW,
                        cap = StrokeCap.Round,
                    )
                }
            }
            MediaWaves.DUAL -> {
                repeat(2) { layer ->
                    val dir = if (layer == 0) 1f else -1f
                    val color = if (layer == 0) primary else secondary
                    val path = Path()
                    val samples = 72
                    val layerAmp = amp * (if (layer == 0) 1f else 0.62f)
                    for (i in 0..samples) {
                        val x = w * i / samples
                        val xNorm = i / samples.toFloat()
                        val edge = sin(xNorm * PI.toFloat()).coerceAtLeast(0f)
                        val y = midY + dir * edge * layerAmp * (
                            0.72f * sin(xNorm * 7.2f + phase * 2.2f * dir + seedShift) +
                                0.28f * sin(xNorm * 13.5f - phase * 3.1f + seedShift * 0.6f)
                            )
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = if (layer == 0) 0.42f else 0.30f),
                        style = Stroke(width = if (layer == 0) 3.2.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            else -> {
                repeat(3) { layer ->
                    val color = when (layer) {
                        0 -> primary
                        1 -> secondary
                        else -> tertiary
                    }
                    val path = Path()
                    val samples = 72
                    val layerAmp = amp * (1f - layer * 0.26f)
                    val yBase = midY + (layer - 1) * amp * 0.34f
                    for (i in 0..samples) {
                        val x = w * i / samples
                        val xNorm = i / samples.toFloat()
                        val edge = sin(xNorm * PI.toFloat()).coerceAtLeast(0f)
                        val y = yBase + edge * layerAmp * (
                            0.70f * sin(xNorm * (6f + layer) + phase * (2f + layer * 0.4f) + seedShift) +
                                0.30f * sin(xNorm * (11f + layer * 2f) - phase * 2.8f + seedShift * 0.5f)
                            )
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = 0.42f - layer * 0.09f),
                        style = Stroke(width = (3.2f - layer * 0.7f).dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveSettingsDialog(
    controls: LauncherControls,
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit,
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
                text = "SOUND WAVE",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(10.dp))
            MediaWaveControls(controls = controls, viewModel = viewModel)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                MediaPill(
                    label = "CLOSE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun EmptyMediaCard(
    hasAccess: Boolean,
    musicAppLabel: String?,
    onPickMusicApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val fill = palette.surfaceContrast
    val text = palette.textOnDark
    Column(
        modifier = modifier
            .glass(fill, RoundedCornerShape(radius))
            .padding(20.dp),
    ) {
        Text(
            text = if (hasAccess) "NO ACTIVE MEDIA SESSION" else "NOTIFICATION ACCESS NEEDED",
            color = text,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasAccess) {
                "Pick a music app. LYN opens it and sends play, pause, next and previous. " +
                    "The active session shows here."
            } else {
                "Allow notification access for Lyn Terminal in CONFIG. Then pick a music app here " +
                    "or open a music app and press play."
            },
            color = text.copy(alpha = 0.65f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaPill(
                label = if (musicAppLabel == null) "SELECT MUSIC APP" else "MUSIC APP: $musicAppLabel",
                bg = palette.accentCoral,
                fg = palette.bg,
                onClick = onPickMusicApp,
            )
        }
    }
}

@Composable
private fun MusicAppPickerDialog(
    apps: List<AppEntry>,
    selectedPackage: String?,
    onDismiss: () -> Unit,
    onPick: (AppEntry) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    val needle = query.trim()
    val shown = remember(apps, needle) {
        if (needle.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(needle, ignoreCase = true) ||
                    it.packageName.contains(needle, ignoreCase = true)
            }
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = "SELECT MUSIC APP",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "LYN OPENS THIS APP WHEN NO MUSIC SESSION IS ACTIVE. " +
                    "PLAY, PAUSE, NEXT AND PREVIOUS GO TO IT.",
                color = palette.mutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (searchActive) {
                            Modifier.clip(RoundedCornerShape(999.dp))
                        } else {
                            Modifier
                                .focusRequester(searchFocus)
                                .navFocus(RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .navClickable(onClickLabel = "Search music apps") { searchActive = true }
                        },
                    )
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (searchActive) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "SEARCH APPS",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { raw -> query = raw.filter { !it.isISOControl() }.take(32) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            cursorBrush = SolidColor(palette.accentAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocus)
                                .semantics { contentDescription = "Search music apps" },
                        )
                    }
                } else {
                    Text(
                        text = query.ifEmpty { "SEARCH APPS" },
                        color = if (query.isEmpty()) palette.mutedText else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (query.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                        fontSize = if (query.isEmpty()) 11.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (shown.isEmpty()) {
                Text(
                    text = if (apps.isEmpty()) "NO INSTALLED APPS FOUND" else "NO APP MATCHES \"$needle\"",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    items(shown, key = { it.packageName + "/" + it.activityName }) { app ->
                        val chosen = app.packageName == selectedPackage
                        val icon = rememberAppIcon(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navFocus(RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .navClickable(onClickLabel = "Use ${app.label} for music") { onPick(app) }
                                .padding(horizontal = 4.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(iconShape)
                                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = palette.textOnDark,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = palette.textOnDark,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    color = palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (chosen) {
                                Text(
                                    text = "SELECTED",
                                    color = palette.accentAmber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                MediaPill(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun CoverFlow(
    sessions: List<MediaSessionUi>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val startPage = sessions.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { sessions.size })
    val scope = rememberCoroutineScope()
    val centerSession = sessions.firstOrNull { it.key == selectedKey } ?: sessions.firstOrNull()
    val artworkColor = rememberAlbumGlowColor(centerSession?.artwork)
    val wave = rememberWavePhase(effects.richAnimations && effects.visible)
    val scrollSpec: AnimationSpec<Float> = if (effects.shortFades) {
        tween(durationMillis = 120)
    } else {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    }

    // Follow an outside selection change, such as a new playing session.
    LaunchedEffect(selectedKey, sessions.size, effects.shortFades) {
        val target = sessions.indexOfFirst { it.key == selectedKey }
        if (target >= 0 && target != pagerState.currentPage && target != pagerState.targetPage) {
            pagerState.animateScrollToPage(target, animationSpec = scrollSpec)
        }
    }
    // Push swipes, taps and button moves back to the shared state.
    LaunchedEffect(pagerState, sessions) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            sessions.getOrNull(page)?.let { onSelect(it.key) }
        }
    }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val maxW = maxWidth
        val maxH = maxHeight
        val cardW = minOf(maxW * 0.60f, maxH * 0.64f)
            .coerceAtLeast(110.dp)
            .coerceAtMost(320.dp)
            .coerceAtMost(maxW)
        val cardH = minOf(maxH, cardW * 1.42f)
        val horizontalPadding = ((maxW - cardW) / 2).coerceAtLeast(0.dp)

        // Soft glow behind the center card. IDGAF uses the album art color and a pulse.
        val glowColors = if (effects.albumGlow) {
            val color = artworkColor ?: palette.accentCoral
            listOf(
                color.copy(alpha = 0.30f),
                palette.accentAmber.copy(alpha = 0.08f),
                Color.Transparent,
            )
        } else {
            val base = if (effects.performance) 0.10f else 0.16f
            listOf(
                palette.accentCoral.copy(alpha = base),
                palette.accentAmber.copy(alpha = base * 0.38f),
                Color.Transparent,
            )
        }
        Box(
            modifier = Modifier
                .size(width = minOf(maxW, cardW * 1.9f), height = cardH * 1.12f)
                .graphicsLayer {
                    if (effects.albumGlow) {
                        val p = wave.value
                        val pulse = 0.5f + 0.5f * sin(p)
                        scaleX = 1f + 0.06f * pulse
                        scaleY = 1f + 0.06f * pulse
                        alpha = 0.78f + 0.22f * pulse
                    }
                }
                .background(
                    Brush.radialGradient(colors = glowColors),
                ),
        )

        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(cardW),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            pageSpacing = 10.dp,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val session = sessions[page]
            val offset = pagerState.currentPage - page + pagerState.currentPageOffsetFraction
            val distance = offset.absoluteValue
            val centered = distance < 0.5f

            CoverCard(
                session = session,
                index = page,
                showArt = centered && session.artwork != null,
                selected = centered,
                onTap = {
                    if (centered) {
                        onTogglePlay()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(page, animationSpec = scrollSpec) }
                    }
                },
                accentOverride = if (effects.albumGlow && centered) artworkColor else null,
                modifier = Modifier
                    .size(width = cardW, height = cardH)
                    .zIndex(2f - distance)
                    .graphicsLayer {
                        cameraDistance = 16f * density
                        // Side cards turn inward toward the center card.
                        rotationY = (offset * 38f).coerceIn(-55f, 55f)
                        val shrink = 1f - 0.16f * distance.coerceAtMost(1f)
                        scaleX = shrink
                        scaleY = shrink
                        alpha = (1f - 0.45f * distance.coerceAtMost(1f)).coerceIn(0.25f, 1f)
                        translationY = 10.dp.toPx() * distance.coerceAtMost(1f)
                        if (effects.richAnimations) {
                            val p = wave.value
                            translationY += if (centered) {
                                sin(p * 2f) * 2.dp.toPx()
                            } else {
                                sin(p + page) * 1.5.dp.toPx() * distance.coerceAtMost(1f)
                            }
                            if (centered) {
                                val bounce = 1f + 0.012f * sin(p * 2f).absoluteValue
                                scaleX *= bounce
                                scaleY *= bounce
                            }
                        }
                    },
            )
        }
    }
}

@Composable
private fun CoverCard(
    session: MediaSessionUi,
    index: Int,
    showArt: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val shape = RoundedCornerShape(radius)
    val fill = if (selected) palette.surfacePrimary else palette.surfaceContrast
    val text = if (selected) palette.textOnLight else palette.textOnDark
    val cardAccent = accentOverride ?: when (index % 3) {
        0 -> palette.accentCoral
        1 -> palette.accentAmber
        else -> palette.accentRose
    }

    Column(
        modifier = modifier
            .glass(fill, shape, elevation = 14.dp)
            .navFocus(shape)
            .semantics { contentDescription = "Media card: ${session.title}" }
            .navClickable(
                onClickLabel = if (showArt) "Play or pause ${session.title}" else "Select ${session.title}",
            ) { onTap() }
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(radius * 0.72f))
                .background(palette.surfaceContrast),
            contentAlignment = Alignment.Center,
        ) {
            val art = session.artwork
            if (showArt && art != null) {
                Image(
                    bitmap = art,
                    contentDescription = "Album art for ${session.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CoverPlaceholder(session = session, accent = cardAccent)
            }
            // Glass gloss sweep over the cover. PERFORMANCE keeps the art flat.
            if (!effects.performance) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                0f to Color.White.copy(alpha = 0.20f),
                                0.30f to Color.White.copy(alpha = 0.05f),
                                0.52f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.18f),
                            ),
                        ),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    color = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = session.artist,
                    color = text.copy(alpha = 0.62f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (session.isPlaying) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.55f)),
            )
        }
    }
}

/** Drawn cover for inactive cards and for sessions without album art. */
@Composable
private fun CoverPlaceholder(session: MediaSessionUi, accent: Color) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.dp.toPx()
            val maxRing = size.minDimension * 0.42f
            val c = Offset(center.x, center.y)
            drawCircle(accent.copy(alpha = 0.45f), maxRing * 0.55f, c, style = Stroke(stroke))
            drawCircle(accent.copy(alpha = 0.20f), maxRing * 0.82f, c, style = Stroke(stroke))
            drawCircle(accent.copy(alpha = 0.09f), maxRing, c, style = Stroke(stroke))
        }
        Text(
            text = session.title.trim().firstOrNull()?.toString()?.uppercase() ?: "#",
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
        )
    }
}

@Composable
private fun CarouselDots(
    count: Int,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val wave = rememberWavePhase(effects.richAnimations && effects.visible)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == selectedIndex
            val width by animateDpAsState(
                targetValue = if (active) 16.dp else 5.dp,
                animationSpec = if (effects.shortFades) {
                    tween(durationMillis = 90)
                } else {
                    spring(
                        dampingRatio = if (effects.richAnimations) {
                            Spring.DampingRatioMediumBouncy
                        } else {
                            Spring.DampingRatioNoBouncy
                        },
                        stiffness = Spring.StiffnessMediumLow,
                    )
                },
                label = "carouselDotWidth",
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        if (effects.richAnimations) {
                            translationY = sin(wave.value + index * 0.8f) * 2.5.dp.toPx()
                            if (active) {
                                scaleY = 1f + 0.25f * sin(wave.value + index).absoluteValue
                            }
                        }
                    }
                    .height(5.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.45f)),
            )
        }
    }
}

/** Continuous wave phase for IDGAF only. Paused (zero) in other presets and when not visible. */
@Composable
private fun rememberWavePhase(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "mediaWave")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mediaWavePhase",
    )
}

@Composable
private fun MediaPlayerBar(
    session: MediaSessionUi?,
    musicAppLabel: String?,
    onPickMusicApp: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val enabled = session != null || musicAppLabel != null
    val playing = session?.isPlaying == true

    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surfacePrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                val art = session?.artwork
                if (art != null) {
                    Image(
                        bitmap = art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.accentAmber),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session?.title ?: "NO ACTIVE SESSION",
                    color = palette.textOnDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = session?.artist ?: "OPEN A MUSIC APP TO START",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!clean.hideStatusLabels) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (playing) "PLAYING" else "STANDBY",
                    color = if (playing) palette.accentCoral else palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaPill(
                label = if (musicAppLabel == null) "MUSIC APP: PICK" else "MUSIC APP: $musicAppLabel",
                bg = palette.surfaceSecondary.copy(alpha = 0.22f),
                fg = palette.textOnDark,
                onClick = onPickMusicApp,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTransport(
                label = "Previous track",
                bg = palette.surfaceSecondary.copy(alpha = 0.22f),
                enabled = enabled,
                onClick = onPrev,
                modifier = Modifier.weight(1f),
            ) { PrevGlyph(tint = palette.textOnDark.copy(alpha = if (enabled) 1f else 0.4f), iconSize = 16.dp) }
            IconTransport(
                label = if (playing) "Pause" else "Play",
                bg = palette.accentCoral.copy(alpha = if (enabled) 1f else 0.35f),
                enabled = enabled,
                onClick = onTogglePlay,
                modifier = Modifier.weight(1.5f),
            ) { PlayPauseGlyph(playing = playing, tint = palette.bg.copy(alpha = if (enabled) 1f else 0.5f), iconSize = 18.dp) }
            IconTransport(
                label = "Next track",
                bg = palette.surfaceSecondary.copy(alpha = 0.22f),
                enabled = enabled,
                onClick = onNext,
                modifier = Modifier.weight(1f),
            ) { NextGlyph(tint = palette.textOnDark.copy(alpha = if (enabled) 1f else 0.4f), iconSize = 16.dp) }
        }

        MediaVolumeSlider(modifier = Modifier.fillMaxWidth())
    }
}

/** Media volume slider for the player bar. Moves the STREAM_MUSIC volume of the device. */
@Composable
private fun MediaVolumeSlider(modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val context = LocalContext.current
    val audio = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audio) {
        ((audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15)).coerceAtLeast(1)
    }
    var current by remember {
        mutableIntStateOf(
            ((audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0)).coerceIn(0, maxVolume),
        )
    }
    var local by remember { mutableFloatStateOf(current / maxVolume.toFloat()) }

    DisposableEffect(audio) {
        val manager = audio ?: return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val now = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(current)
                current = now.coerceIn(0, maxVolume)
                local = current / maxVolume.toFloat()
            }
        }
        // System volume broadcasts. Literal names keep this working on every API level.
        val filter = IntentFilter().apply {
            addAction("android.media.STREAM_VOLUME_CHANGED_ACTION")
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val setVolume: (Float) -> Unit = { raw ->
        local = raw.coerceIn(0f, 1f)
        val step = (local * maxVolume).roundToInt().coerceIn(0, maxVolume)
        if (step != current) {
            current = step
            runCatching {
                audio?.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
            }
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "VOLUME",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
            Text(
                text = "${(local * 100).roundToInt()}%",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
            )
        }
        Slider(
            value = local,
            onValueChange = setVolume,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentCoral,
                activeTrackColor = palette.accentCoral,
                inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(12.dp))
                .navSlider(local, 0f..1f, setVolume)
                .semantics { contentDescription = "Media volume" },
        )
    }
}

@Composable
private fun IconTransport(
    label: String,
    bg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .semantics { contentDescription = label }
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
