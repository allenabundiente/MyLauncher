package com.example.lynlauncher.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.LynDesign
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.WallpaperStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * In-app wallpaper backdrop.
 * It is drawn once at a low resolution, then scaled up with smooth filtering.
 * The result reads as a soft blur and costs one small bitmap, with no per-frame blur work.
 * Styles: aurora (glows), grid (retro horizon), orbit (rings), waves (layers) and solid.
 */
object LynWallpaper {
    private var cacheKey: String? = null
    private var cached: ImageBitmap? = null
    private var blurSource: ImageBitmap? = null
    private var blurStrength: Float = 1f
    private var blurResult: ImageBitmap? = null
    private var satSource: ImageBitmap? = null
    private var satAmount: Int = 0
    private var satResult: ImageBitmap? = null

    fun cachedOrNull(): ImageBitmap? = cached

    fun blurredOrNull(source: ImageBitmap?, strength: Float = 1f): ImageBitmap? {
        if (source == null) return null
        val clean = strength.coerceIn(0f, 1f)
        return if (source === blurSource && blurStrength == clean) blurResult else null
    }

    /** Drops the cached blurred wallpaper to free memory. The next blur request builds it again. */
    @Synchronized
    fun clearBlurCache() {
        blurSource = null
        blurResult = null
        blurStrength = 1f
        satSource = null
        satResult = null
        satAmount = 0
    }

    fun saturatedOrNull(source: ImageBitmap?, saturation: Float = GLASS_SATURATION): ImageBitmap? {
        if (source == null) return null
        val amount = (saturation.coerceIn(1f, 2f) * 100f).roundToInt()
        return if (source === satSource && satAmount == amount) satResult else null
    }

    /**
     * Color boost for the glass slice. Uses the already cache-blurred bitmap and keeps a small
     * saturated copy, so panels share one image and no work runs on the main thread.
     */
    @Synchronized
    fun saturated(source: ImageBitmap, saturation: Float = GLASS_SATURATION): ImageBitmap? {
        val clean = saturation.coerceIn(1f, 2f)
        val amount = (clean * 100f).roundToInt()
        if (source === satSource && satAmount == amount && satResult != null) return satResult
        val made = makeSaturated(source, clean)
        if (made != null) {
            satSource = source
            satAmount = amount
            satResult = made
        }
        return made
    }

    private fun makeSaturated(source: ImageBitmap, saturation: Float): ImageBitmap? = runCatching {
        val src = source.asAndroidBitmap()
        val width = src.width.coerceAtLeast(1)
        val height = src.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(saturation) })
        Canvas(out).drawBitmap(src, 0f, 0f, paint)
        out.asImageBitmap()
    }.getOrNull()

    /**
     * One cached blurred wallpaper shared by all panels in QUALITY.
     * Downscales to 160 px wide, runs a small box blur, and keeps the small result.
     * [strength] 0 returns the sharp source, 1 is the full blur.
     */
    @Synchronized
    fun blurred(source: ImageBitmap, strength: Float = 1f): ImageBitmap? {
        val clean = strength.coerceIn(0f, 1f)
        if (clean <= 0.01f) return source
        if (source === blurSource && blurStrength == clean && blurResult != null) return blurResult
        val made = makeBlurred(source, clean)
        if (made != null) {
            blurSource = source
            blurStrength = clean
            blurResult = made
        }
        return made
    }

    private fun makeBlurred(source: ImageBitmap, strength: Float): ImageBitmap? = runCatching {
        val src = source.asAndroidBitmap()
        val width = (160 + 480 * (1f - strength)).roundToInt().coerceIn(160, 640)
        val height = (src.height * width / src.width.coerceAtLeast(1)).coerceIn(1, 1400)
        val small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(small).drawBitmap(
            src,
            null,
            Rect(0, 0, width, height),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        val radius = (5 * strength).roundToInt().coerceAtLeast(1)
        boxBlur(pixels, width, height, radius)
        if (strength >= 0.5f) boxBlur(pixels, width, height, radius)
        small.setPixels(pixels, 0, width, 0, 0, width, height)
        small.asImageBitmap()
    }.getOrNull()

    private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val temp = IntArray(width * height)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dx in -radius..radius) {
                    val xx = (x + dx).coerceIn(0, width - 1)
                    val p = pixels[row + xx]
                    a += (p ushr 24) and 0xFF
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                    count++
                }
                temp[row + x] = ((a / count) shl 24) or
                    ((r / count) shl 16) or
                    ((g / count) shl 8) or
                    (b / count)
            }
        }
        for (x in 0 until width) {
            for (y in 0 until height) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in -radius..radius) {
                    val yy = (y + dy).coerceIn(0, height - 1)
                    val p = temp[yy * width + x]
                    a += (p ushr 24) and 0xFF
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                    count++
                }
                pixels[y * width + x] = ((a / count) shl 24) or
                    ((r / count) shl 16) or
                    ((g / count) shl 8) or
                    (b / count)
            }
        }
    }

    fun backdrop(
        palette: LynPalette,
        style: String,
        strength: Float,
        widthPx: Int,
        heightPx: Int,
    ): ImageBitmap? {
        val key = listOf(
            palette.bg,
            palette.surfacePrimary,
            palette.surfaceSecondary,
            palette.surfaceContrast,
            palette.textOnDark,
            palette.accentCoral,
            palette.accentAmber,
            palette.accentRose,
            style,
            (strength * 100f).roundToInt(),
            widthPx,
            heightPx,
        ).joinToString(":")
        val hit = cached
        if (key == cacheKey && hit != null) return hit
        val made = runCatching { render(palette, style, strength, widthPx, heightPx) }.getOrNull() ?: return null
        cacheKey = key
        cached = made
        return made
    }

    private fun render(
        palette: LynPalette,
        style: String,
        strength: Float,
        widthPx: Int,
        heightPx: Int,
    ): ImageBitmap {
        val w = 180
        val h = (w * heightPx / widthPx.coerceAtLeast(1)).coerceIn(140, 420)
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(small)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.drawColor(palette.bg.toArgb())

        val gain = (strength / 0.75f).coerceIn(0.2f, 1.4f)
        fun scaledAlpha(base: Int): Int = (base * gain).toInt().coerceIn(0, 255)
        fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

        fun glow(color: Int, cx: Float, cy: Float, radius: Float, baseAlpha: Int) {
            paint.shader = RadialGradient(
                cx * w,
                cy * h,
                radius * w,
                withAlpha(color, scaledAlpha(baseAlpha)),
                withAlpha(color, 0),
                Shader.TileMode.CLAMP,
            )
            paint.style = Paint.Style.FILL
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }

        val coral = palette.accentCoral.toArgb()
        val amber = palette.accentAmber.toArgb()
        val rose = palette.accentRose.toArgb()
        val taupe = palette.surfaceSecondary.toArgb()

        when (style) {
            WallpaperStyles.GRID -> {
                glow(coral, 0.5f, 0.64f, 0.95f, 0x50)
                glow(amber, 0.5f, 0.56f, 0.55f, 0x60)
                // Retro sun.
                paint.shader = null
                paint.style = Paint.Style.FILL
                paint.color = withAlpha(amber, scaledAlpha(0x55))
                canvas.drawCircle(w * 0.5f, h * 0.56f, w * 0.17f, paint)
                // Stars above the horizon.
                paint.color = withAlpha(palette.textOnDark.toArgb(), scaledAlpha(0x70))
                for (i in 0 until 34) {
                    val sx = ((i * 47 + 13) % 100) / 100f
                    val sy = ((i * 29 + 7) % 100) / 100f * 0.46f
                    canvas.drawCircle(sx * w, sy * h, if (i % 5 == 0) 1.1f else 0.7f, paint)
                }
                // Perspective floor grid.
                val horizon = h * 0.64f
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                    color = withAlpha(coral, scaledAlpha(0x66))
                }
                var t = 0.08f
                var step = 0.05f
                while (t < 1f) {
                    val y = horizon + (h - horizon) * t * t
                    canvas.drawLine(0f, y, w.toFloat(), y, linePaint)
                    t += step
                    step *= 1.32f
                }
                val vanishX = w * 0.5f
                for (k in -8..8) {
                    canvas.drawLine(vanishX, horizon, vanishX + k * w * 0.16f, h.toFloat(), linePaint)
                }
            }

            WallpaperStyles.ORBIT -> {
                glow(taupe, 0.5f, 0.5f, 0.75f, 0x30)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val colors = listOf(coral, amber, rose)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                for (i in 0..4) {
                    paint.strokeWidth = if (i == 0) 1.6f else 0.8f
                    val col = if (i == 0) palette.textOnDark.toArgb() else colors[i % 3]
                    paint.color = withAlpha(col, scaledAlpha(if (i == 0) 0x77 else 0x50))
                    canvas.drawCircle(cx, cy, w * (0.08f + i * 0.09f), paint)
                }
                paint.style = Paint.Style.FILL
                for (i in 0..2) {
                    val r = w * (0.17f + i * 0.09f)
                    val ang = -0.6f + i * 2.1f
                    paint.color = withAlpha(colors[i], scaledAlpha(0xC0))
                    canvas.drawCircle(
                        cx + cos(ang) * r,
                        cy + sin(ang) * r,
                        w * 0.016f,
                        paint,
                    )
                }
            }

            WallpaperStyles.WAVES -> {
                glow(amber, 0.2f, 0.15f, 0.8f, 0x40)
                glow(rose, 0.85f, 0.25f, 0.75f, 0x35)
                val layers = listOf(
                    (coral to 0x55),
                    (rose to 0x48),
                    (amber to 0x3A),
                    (palette.bg.toArgb() to 0xAA),
                )
                layers.forEachIndexed { idx, (color, baseAlpha) ->
                    val path = Path()
                    val baseY = h * (0.50f + idx * 0.07f)
                    val amp = h * (0.035f + idx * 0.008f)
                    val freq = 1.2f + idx * 0.55f
                    val phase = idx * 1.3f
                    path.moveTo(0f, h.toFloat())
                    var x = 0
                    while (x <= w) {
                        val y = baseY + sin(x.toFloat() / w * 2f * PI.toFloat() * freq + phase) * amp
                        path.lineTo(x.toFloat(), y)
                        x += 4
                    }
                    path.lineTo(w.toFloat(), h.toFloat())
                    path.close()
                    paint.style = Paint.Style.FILL
                    paint.shader = null
                    paint.color = withAlpha(color, scaledAlpha(baseAlpha))
                    canvas.drawPath(path, paint)
                }
            }

            WallpaperStyles.SOLID -> {
                glow(coral, 0.2f, -0.1f, 0.9f, 0x28)
                glow(taupe, 0.9f, 1.05f, 0.7f, 0x18)
            }

            else -> {
                // AURORA: soft glows and scanner rings.
                glow(coral, 0.12f, 0.16f, 0.80f, 0x70)
                glow(amber, 0.90f, 0.32f, 0.72f, 0x60)
                glow(rose, 0.38f, 0.90f, 0.90f, 0x60)
                glow(taupe, 0.85f, 0.82f, 0.60f, 0x38)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.7f
                paint.color = withAlpha(amber, scaledAlpha(0x38))
                val cx = w * 0.64f
                val cy = h * 0.38f
                listOf(0.14f, 0.24f, 0.36f, 0.50f).forEach { canvas.drawCircle(cx, cy, w * it, paint) }
            }
        }

        val scaled = Bitmap.createScaledBitmap(small, widthPx, heightPx, true)
        small.recycle()
        return scaled.asImageBitmap()
    }
}

/** Decodes a user-picked wallpaper image, sampled down so it stays light in memory. */
private fun decodeCustomWallpaper(path: String, maxDim: Int = 1080): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim && bounds.outHeight / (sample * 2) >= maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}.getOrNull()

/** Wallpaper for the shell. customMissing is true in CUSTOM mode when no usable image is loaded. */
data class LynWallpaperState(
    val bitmap: ImageBitmap? = null,
    val blurredBitmap: ImageBitmap? = null,
    /** Saturated copy of the cached blur. Panels draw slices from it on Android 13+. */
    val glassBitmap: ImageBitmap? = null,
    val customMissing: Boolean = false,
)

private const val GLASS_SATURATION = 1.6f

private sealed interface CustomWallpaper {
    object Loading : CustomWallpaper
    object Missing : CustomWallpaper
    data class Ready(val bitmap: ImageBitmap) : CustomWallpaper
}

/**
 * Returns the wallpaper for the shell. CUSTOM uses only the picked image and reports it missing
 * when there is no image or it cannot be read, so the shell can show a pick prompt.
 * Built-in styles build off the main thread.
 */
@Composable
fun rememberLynWallpaper(
    palette: LynPalette,
    design: LynDesign,
    customPath: String?,
    customVersion: Int,
    blur: Boolean = false,
    blurStrength: Float = 1f,
): LynWallpaperState {
    val cleanBlur = blurStrength.coerceIn(0f, 1f)
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val widthPx = with(density) { (config.screenWidthDp.dp.toPx() / 2f).roundToInt() }.coerceIn(180, 720)
    val heightPx = with(density) { (config.screenHeightDp.dp.toPx() / 2f).roundToInt() }.coerceIn(240, 1400)
    val isCustom = design.wallpaperStyle == WallpaperStyles.CUSTOM

    val customState = produceState<CustomWallpaper>(
        initialValue = CustomWallpaper.Loading,
        key1 = if (isCustom) customPath else null,
        key2 = customVersion,
    ) {
        value = when {
            !isCustom -> CustomWallpaper.Loading
            customPath == null -> CustomWallpaper.Missing
            else -> {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeCustomWallpaper(File(customPath).absolutePath)
                }
                if (bitmap != null) CustomWallpaper.Ready(bitmap) else CustomWallpaper.Missing
            }
        }
    }
    val generated = produceState<ImageBitmap?>(
        initialValue = LynWallpaper.cachedOrNull(),
        key1 = palette,
        key2 = design.wallpaperStyle,
        key3 = "${(design.wallpaperStrength * 100f).roundToInt()}:${widthPx}x${heightPx}",
    ) {
        if (!isCustom) {
            value = withContext(Dispatchers.Default) {
                LynWallpaper.backdrop(palette, design.wallpaperStyle, design.wallpaperStrength, widthPx, heightPx)
            }
        }
    }
    // Never fall back to a drawn style in CUSTOM mode. Missing images show a pick prompt instead.
    val baseBitmap: ImageBitmap? = if (!isCustom) {
        generated.value
    } else {
        (customState.value as? CustomWallpaper.Ready)?.bitmap
    }
    val missing = isCustom && customState.value is CustomWallpaper.Missing
    val blurredState = produceState<ImageBitmap?>(
        initialValue = if (blur) LynWallpaper.blurredOrNull(baseBitmap, cleanBlur) else null,
        key1 = baseBitmap,
        key2 = blur,
        key3 = cleanBlur,
    ) {
        value = if (blur && baseBitmap != null) {
            withContext(Dispatchers.Default) { LynWallpaper.blurred(baseBitmap, cleanBlur) }
        } else {
            null
        }
    }
    val glassSource = if (blur) blurredState.value else null
    val glassState = produceState<ImageBitmap?>(
        initialValue = LynWallpaper.saturatedOrNull(glassSource, GLASS_SATURATION),
        key1 = glassSource,
    ) {
        value = if (glassSource != null) {
            withContext(Dispatchers.Default) { LynWallpaper.saturated(glassSource, GLASS_SATURATION) }
        } else {
            null
        }
    }
    return LynWallpaperState(
        bitmap = baseBitmap,
        blurredBitmap = if (blur) blurredState.value else null,
        glassBitmap = glassState.value,
        customMissing = missing,
    )
}
