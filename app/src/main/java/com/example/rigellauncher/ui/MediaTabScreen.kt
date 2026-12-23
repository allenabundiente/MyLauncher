package com.example.rigellauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette
import kotlin.math.absoluteValue

/**
 * MEDIA tab: cover-flow carousel of active sessions plus a floating pill player bar.
 * Real album art shows only on the active (center) card. Other cards use a drawn placeholder.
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
    val palette = LocalRigelPalette.current
    val geometry = LocalRigelGeometry.current
    val gap = geometry.gridGapDp.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Column {
            Text(
                text = "MEDIA // CAROUSEL",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = "NOW PLAYING DECK",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }

        if (state.sessions.isEmpty()) {
            EmptyMediaCard(
                hasAccess = state.hasAccess,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.weight(1f))
        } else {
            CoverFlow(
                sessions = state.sessions,
                selectedKey = state.selected?.key,
                onSelect = onSelectSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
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
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    Column(
        modifier = modifier
            .glass(palette.surfacePrimary, RoundedCornerShape(radius))
            .padding(20.dp),
    ) {
        Text(
            text = if (hasAccess) "NO ACTIVE MEDIA SESSION" else "NOTIFICATION ACCESS NEEDED",
            color = palette.textOnLight,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasAccess) {
                "Open a music app and press play. The active session shows here."
            } else {
                "Allow notification access for Rigel Terminal in CONFIG. Then open a music app and press play."
            },
            color = palette.textOnLight.copy(alpha = 0.65f),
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
    modifier: Modifier = Modifier,
) {
    val startPage = sessions.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { sessions.size })

    // Follow an outside selection change, such as a new playing session.
    LaunchedEffect(selectedKey, sessions.size) {
        val target = sessions.indexOfFirst { it.key == selectedKey }
        if (target >= 0 && target != pagerState.currentPage) {
            pagerState.animateScrollToPage(target)
        }
    }
    // Push swipes back to the shared state.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            sessions.getOrNull(page)?.let { onSelect(it.key) }
        }
    }

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 36.dp),
        pageSpacing = 6.dp,
        modifier = modifier,
    ) { page ->
        val session = sessions[page]
        val isActive = page == pagerState.currentPage
        val offset = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
            .absoluteValue
            .coerceIn(0f, 1.4f)
        CoverCard(
            session = session,
            showArt = isActive && session.artwork != null,
            index = page,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - 0.14f * offset.coerceAtMost(1f)
                    scaleX = scale
                    scaleY = scale
                    alpha = (1f - 0.4f * offset).coerceIn(0.3f, 1f)
                    translationY = 14.dp.toPx() * offset
                },
        )
    }
}

@Composable
private fun CoverCard(
    session: MediaSessionUi,
    showArt: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    val accent = when (index % 3) {
        0 -> palette.accentCoral
        1 -> palette.accentAmber
        else -> palette.accentRose
    }

    Column(
        modifier = modifier
            .glass(palette.surfacePrimary, RoundedCornerShape(radius))
            .padding(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(radius * 0.7f))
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
                CoverPlaceholder(session = session, accent = accent)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = session.title,
            color = palette.textOnLight,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = session.artist,
            color = palette.textOnLight.copy(alpha = 0.6f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            drawCircle(accent.copy(alpha = 0.4f), maxRing * 0.55f, c, style = Stroke(stroke))
            drawCircle(accent.copy(alpha = 0.18f), maxRing * 0.82f, c, style = Stroke(stroke))
            drawCircle(accent.copy(alpha = 0.08f), maxRing, c, style = Stroke(stroke))
        }
        Text(
            text = session.title.trim().firstOrNull()?.toString()?.uppercase() ?: "#",
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
        )
    }
}

@Composable
private fun MediaPlayerBar(
    session: MediaSessionUi?,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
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
                    .background(palette.surfacePrimary.copy(alpha = 0.12f)),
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
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = session?.artist ?: "OPEN A MUSIC APP TO START",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarPill(
                label = "PREV",
                bg = palette.surfaceSecondary,
                fg = palette.textOnLight,
                enabled = enabled,
                onClick = onPrev,
                modifier = Modifier.weight(1f),
            )
            BarPill(
                label = if (playing) "PAUSE" else "PLAY",
                bg = palette.accentCoral,
                fg = palette.bg,
                enabled = enabled,
                onClick = onTogglePlay,
                modifier = Modifier.weight(1.4f),
            )
            BarPill(
                label = "NEXT",
                bg = palette.surfaceSecondary,
                fg = palette.textOnLight,
                enabled = enabled,
                onClick = onNext,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BarPill(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg.copy(alpha = if (enabled) 1f else 0.35f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg.copy(alpha = if (enabled) 1f else 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
    }
}
