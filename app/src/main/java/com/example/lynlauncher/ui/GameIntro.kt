package com.example.lynlauncher.ui

import android.media.MediaMetadataRetriever
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.lynlauncher.R
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.LynGameIntro
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Built-in intro length in ms. Speed 1 is 2.4 s. */
fun gameIntroDurationMs(speed: Float): Int =
    (2400f / speed.coerceIn(0.5f, 2f)).toInt().coerceIn(900, 4800)

/**
 * Full GAME mode startup animation.
 * A custom video plays when one is set. Otherwise the logo animation plays with the chosen
 * pattern, color, speed and angle. Any key or tap skips it. [onDone] fires after the fade out.
 */
@Composable
fun GameModeIntro(
    intro: LynGameIntro,
    palette: LynPalette,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val finish by rememberUpdatedState(onDone)
    var finished by remember { mutableStateOf(false) }
    fun done() {
        if (!finished) {
            finished = true
            finish()
        }
    }
    LaunchedEffect(intro.enabled) {
        if (!intro.enabled) done()
    }
    if (!intro.enabled) return
    val videoPath = intro.videoPath?.takeIf { File(it).isFile }
    if (videoPath != null) {
        VideoIntro(path = videoPath, onDone = { done() }, modifier = modifier)
        return
    }
    val progress = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(intro.effect, intro.color, intro.speed, intro.angleDeg) {
        progress.snapTo(0f)
        fade.snapTo(1f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = gameIntroDurationMs(intro.speed),
                easing = FastOutSlowInEasing,
            ),
        )
        fade.animateTo(0f, tween(durationMillis = 240, easing = LinearEasing))
        done()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .navFocus()
            .graphicsLayer { alpha = fade.value }
            .navClickable(onClickLabel = "Skip intro") { done() },
    ) {
        GameIntroArt(
            intro = intro,
            palette = palette,
            progress = progress.value,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Live preview of the built-in intro for the CONFIG screen. It loops. */
@Composable
fun GameIntroPreview(
    intro: LynGameIntro,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(intro.effect, intro.color, intro.speed, intro.angleDeg, effects.reducedMotion) {
        progress.snapTo(0f)
        if (effects.reducedMotion) {
            // Reduced motion: show the finished frame and do not loop.
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = gameIntroDurationMs(intro.speed),
                    easing = FastOutSlowInEasing,
                ),
            )
            delay(450)
            progress.snapTo(0f)
        }
    }
    val video = intro.videoPath?.takeIf { File(it).isFile }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(palette.bg),
        contentAlignment = Alignment.Center,
    ) {
        if (video != null) {
            Text(
                text = "CUSTOM VIDEO IS SET. IT PLAYS WHEN GAME MODE OPENS.",
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
            )
        } else {
            GameIntroArt(
                intro = intro,
                palette = palette,
                progress = progress.value,
                modifier = Modifier.matchParentSize(),
                compact = true,
            )
        }
    }
}

/** Pattern backdrop plus the LYN logo. [progress] runs from 0 to 1. */
@Composable
fun GameIntroArt(
    intro: LynGameIntro,
    palette: LynPalette,
    progress: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val effects = LocalLynEffects.current
    BoxWithConstraints(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawIntroPattern(
                intro = intro,
                palette = palette,
                progress = progress,
                rich = effects.richAnimations,
            )
        }
        val logoSize: Dp = if (compact) {
            56.dp
        } else {
            minOf(maxWidth.value * 0.34f, maxHeight.value * 0.30f).coerceIn(92f, 210f).dp
        }
        val logoIn = (progress / 0.45f).coerceIn(0f, 1f)
        val eased = 1f - (1f - logoIn) * (1f - logoIn) * (1f - logoIn)
        val pop = 1f + 0.05f * sin(PI.toFloat() * logoIn)
        val scale = 0.70f + 0.30f * eased * pop
        val wordIn = ((progress - 0.30f) / 0.35f).coerceIn(0f, 1f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = logoIn.coerceAtLeast(0.001f)
                    }
                    .clip(RoundedCornerShape(percent = 28))
                    .background(palette.surfaceContrast)
                    .border(
                        width = 1.5.dp,
                        color = intro.color.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(percent = 28),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "LYN Launcher logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(logoSize * 0.04f),
                )
            }
            Spacer(Modifier.height(if (compact) 6.dp else 14.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = wordIn },
            ) {
                Text(
                    text = "LYN LAUNCHER",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 10.sp else 16.sp,
                    letterSpacing = if (compact) 1.6.sp else 3.sp,
                )
                Text(
                    text = "GAME MODE",
                    color = intro.color,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 7.sp else 9.sp,
                    letterSpacing = if (compact) 1.2.sp else 2.sp,
                )
            }
        }
    }
}

private fun DrawScope.drawIntroPattern(
    intro: LynGameIntro,
    palette: LynPalette,
    progress: Float,
    rich: Boolean,
) {
    val accent = intro.color
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.30f),
                accent.copy(alpha = 0.08f),
                palette.bg,
            ),
            center = center,
            radius = size.maxDimension * 0.80f,
        ),
        size = size,
    )
    val unit = size.minDimension / 6.5f
    val halfX = ((size.width * 0.62f) / unit).toInt().coerceIn(2, 34)
    val halfY = ((size.height * 0.62f) / unit).toInt().coerceIn(2, 34)
    val wave = sin(progress * 2f * PI.toFloat())
    rotate(degrees = intro.angleDeg, pivot = center) {
        val drift = progress * unit * 2.2f
        when (GameIntroEffects.clean(intro.effect)) {
            GameIntroEffects.HONEYCOMB -> {
                val r = unit * 0.46f
                val colStep = r * 1.5f
                val rowStep = r * sqrt(3f)
                val cols = ((halfX * unit) / colStep).toInt().coerceIn(1, 30)
                val rows = ((halfY * unit) / rowStep).toInt().coerceIn(1, 30)
                val stroke = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
                for (row in -rows..rows) {
                    for (col in -cols..cols) {
                        val cx = center.x + col * colStep +
                            (if (row % 2 != 0) colStep / 2f else 0f) + drift - colStep
                        val cy = center.y + row * rowStep
                        val hex = Path()
                        for (i in 0 until 6) {
                            val a = (PI / 3.0 * i).toFloat()
                            val px = cx + r * cos(a)
                            val py = cy + r * sin(a)
                            if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                        }
                        hex.close()
                        val shimmer = (sin(progress * 2f * PI.toFloat() + col * 0.6f + row * 0.4f) + 1f) / 2f
                        drawPath(
                            path = hex,
                            color = accent.copy(alpha = 0.16f + 0.34f * shimmer),
                            style = stroke,
                        )
                    }
                }
            }
            GameIntroEffects.RINGS -> {
                val count = 9
                for (i in 0 until count) {
                    val t = ((i + progress * 2f) % count) / count
                    val radius = unit * (0.35f + t * 6.4f)
                    val alpha = (1f - t).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = unit * 0.07f),
                    )
                }
            }
            GameIntroEffects.STRIPES -> {
                val gap = unit * 0.55f
                val count = (size.maxDimension / gap).toInt().coerceIn(4, 60)
                val reach = size.maxDimension
                for (i in -count..count) {
                    val x = center.x + i * gap + drift
                    val pulse = (sin(i * 0.7f + progress * 6f) + 1f) / 2f
                    drawLine(
                        color = accent.copy(alpha = 0.12f + 0.24f * pulse),
                        start = Offset(x, center.y - reach),
                        end = Offset(x, center.y + reach),
                        strokeWidth = gap * 0.22f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            else -> {
                val gap = unit
                val base = gap * 0.11f
                for (iy in -halfY..halfY) {
                    for (ix in -halfX..halfX) {
                        val pulse = (
                            sin(progress * 2f * PI.toFloat() + (ix + iy) * 0.5f) + 1f
                            ) / 2f
                        val px = center.x + ix * gap + drift - gap
                        val py = center.y + iy * gap
                        val radius = base * (0.7f + 0.8f * pulse)
                        if (rich && pulse > 0.82f) {
                            drawCircle(
                                color = accent.copy(alpha = 0.16f),
                                radius = radius * 2.4f,
                                center = Offset(px, py),
                            )
                        }
                        drawCircle(
                            color = accent.copy(alpha = 0.22f + 0.42f * pulse),
                            radius = radius,
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }
    }
    // Edge vignette keeps the logo and wordmark in focus.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, palette.bg.copy(alpha = 0.88f)),
            center = center,
            radius = size.maxDimension * 0.72f,
        ),
        size = size,
    )
    // Small motion accent that follows the chosen angle and speed.
    if (rich) {
        val a = Math.toRadians(intro.angleDeg.toDouble())
        val travel = size.minDimension * 0.35f * (progress - 0.5f) * 2f
        drawCircle(
            color = accent.copy(alpha = 0.10f + 0.05f * wave),
            radius = size.minDimension * 0.26f,
            center = Offset(
                center.x + (cos(a) * travel).toFloat(),
                center.y + (sin(a) * travel).toFloat(),
            ),
        )
    }
}

/** Plays the picked intro video, cropped to fill the window. Tapping skips it. */
@Composable
private fun VideoIntro(
    path: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    var done by remember { mutableStateOf(false) }
    fun finish() {
        if (!done) {
            done = true
            currentOnDone()
        }
    }
    val aspect by produceState(0f, path) {
        value = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toFloatOrNull() ?: 0f
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toFloatOrNull() ?: 0f
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
                val aw = if (rot == 90 || rot == 270) h else w
                val ah = if (rot == 90 || rot == 270) w else h
                if (aw > 0f && ah > 0f) aw / ah else 16f / 9f
            } catch (e: Exception) {
                16f / 9f
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    DisposableEffect(path) {
        onDispose { runCatching { videoView?.stopPlayback() } }
    }
    LaunchedEffect(path) {
        // Safety stop. The saved video is capped at 4 s, so the intro never runs longer.
        delay(4400)
        finish()
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .navFocus()
            .semantics { contentDescription = "Game mode intro video" }
            .navClickable(onClickLabel = "Skip intro") { finish() },
        contentAlignment = Alignment.Center,
    ) {
        val ratio = if (aspect > 0f) aspect else 16f / 9f
        val viewRatio = if (maxHeight > 0.dp) maxWidth.value / maxHeight.value else 16f / 9f
        val coverWidth: Dp
        val coverHeight: Dp
        if (ratio > viewRatio) {
            coverWidth = maxWidth
            coverHeight = maxWidth / ratio
        } else {
            coverHeight = maxHeight
            coverWidth = maxHeight * ratio
        }
        AndroidView(
            modifier = Modifier
                .size(coverWidth, coverHeight)
                .clipToBounds(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoPath(path)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        mp.setVolume(0f, 0f)
                        start()
                    }
                    setOnCompletionListener { finish() }
                    setOnErrorListener { _, _, _ ->
                        finish()
                        true
                    }
                    setOnTouchListener { _, _ ->
                        finish()
                        true
                    }
                    videoView = this
                }
            },
        )
    }
}
