package com.example.lynlauncher.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.sin

/**
 * MEDIA tab: a 3D cover-flow carousel of active sessions plus a glass icon player bar.
 * The center card is full size and shows real album art. Side cards tilt back, get smaller
 * and use a drawn placeholder. Swipe, tap a side card or use PREV/NEXT to move.
 */
@Composable
fun MediaTabScreen(
    state: MediaUiState,
    onSelectSession: (String) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val geometry = LocalLynGeometry.current
    val gap = geometry.gridGapDp.dp
    val sessions = state.sessions
    val selectedIndex = sessions.indexOfFirst { it.key == state.selected?.key }.coerceAtLeast(0)

    Column(
        modifier = modifier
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
            }
        }

        if (sessions.isEmpty()) {
            EmptyMediaCard(
                hasAccess = state.hasAccess,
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
            session = state.selected,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EmptyMediaCard(hasAccess: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val fill = palette.surfacePrimary
    val text = if (fill.luminance() > 0.5f) palette.textOnLight else palette.textOnDark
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
                "Open a music app and press play. The active session shows here."
            } else {
                "Allow notification access for Lyn Terminal in CONFIG. Then open a music app and press play."
            },
            color = text.copy(alpha = 0.65f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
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
    val wave = rememberWavePhase(effects.richAnimations)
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
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val shape = RoundedCornerShape(radius)
    val fill = palette.surfacePrimary
    val text = if (fill.luminance() > 0.5f) palette.textOnLight else palette.textOnDark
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
            .clickable(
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
    val wave = rememberWavePhase(effects.richAnimations)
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
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val enabled = session != null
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
                    color = palette.surfaceSecondary,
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
            .clickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
