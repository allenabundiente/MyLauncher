package com.example.lynlauncher.ui

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.theme.LocalLynDesign
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Small in-memory icon cache, so folder cards, the app grid and the game deck do not reload icons.
private val iconCache = LruCache<String, ImageBitmap>(192)
private val arcadeIconCache = LruCache<String, ImageBitmap>(96)
private const val ICON_PX = 168
private const val ARCADE_ICON_PX = 384

/** Drops cached icon bitmaps to free memory. Icons reload when they are shown again. */
internal fun clearAppIconCaches() {
    iconCache.evictAll()
    arcadeIconCache.evictAll()
}

/** What to draw on a glass tile. Null means show the plain app icon. */
private data class GlassSpec(
    val mono: Boolean,
    val tintLayer: Boolean,
    val accentColor: Int,
    val neutralColor: Int,
    val tileTop: Int,
    val tileBottom: Int,
    val frosted: Boolean,
    val shine: Boolean,
    val cacheKey: String,
)

/**
 * Loads the app icon off the main thread. Returns null until it is ready.
 * Compatibility: adaptive icons (API 26+), legacy icons, round icons and missing icons all work.
 * The fallback chain is activity icon -> application icon -> system default icon.
 * When GLASS ICONS is on (global or per app), the icon is drawn on a frosted glass tile.
 */
@Composable
fun rememberAppIcon(app: AppEntry): ImageBitmap? {
    val context = LocalContext.current
    val design = LocalLynDesign.current
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val appKey = app.packageName + "/" + app.activityName
    val override = GlassIconOverrides.clean(design.glassIconOverrides[appKey])
    val glassOn = when (override) {
        GlassIconOverrides.OFF -> false
        GlassIconOverrides.MONO, GlassIconOverrides.FOREGROUND -> true
        else -> design.glassIcons
    }
    val mono = when (override) {
        GlassIconOverrides.MONO -> true
        GlassIconOverrides.FOREGROUND -> false
        else -> GlassIconLayers.clean(design.glassIconLayer) == GlassIconLayers.MONO
    }
    val tintLayer = GlassIconColors.clean(design.glassIconColor) == GlassIconColors.TINT
    val accent = palette.accentCoral.toArgb()
    val neutral = palette.textOnDark.toArgb()
    val tileTop = palette.surfacePrimary.toArgb()
    val tileBottom = palette.surfaceSecondary.toArgb()
    val frosted = !effects.performance
    val shine = effects.idgaf && effects.visible
    val spec = remember(appKey, glassOn, mono, tintLayer, accent, neutral, tileTop, tileBottom, frosted, shine) {
        if (!glassOn) {
            null
        } else {
            GlassSpec(
                mono = mono,
                tintLayer = tintLayer,
                accentColor = accent,
                neutralColor = neutral,
                tileTop = tileTop,
                tileBottom = tileBottom,
                frosted = frosted,
                shine = shine,
                cacheKey = listOf(
                    if (mono) "mono" else "fg",
                    if (tintLayer) "tint" else "orig",
                    accent, neutral, tileTop, tileBottom,
                    if (frosted) "frost" else "flat",
                    if (shine) "shine" else "noshine",
                ).joinToString(":"),
            )
        }
    }
    val cacheKey = appKey + "|" + (spec?.cacheKey ?: "plain")
    val state = produceState<ImageBitmap?>(
        initialValue = iconCache.get(cacheKey),
        key1 = cacheKey,
    ) {
        val cached = iconCache.get(cacheKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { loadIcon(context, app, spec) }
        if (loaded != null) iconCache.put(cacheKey, loaded)
        value = loaded
    }
    return state.value
}

/** Large plain app icon for the GAME arcade deck carousel. */
@Composable
fun rememberArcadeIcon(app: AppEntry): ImageBitmap? {
    val context = LocalContext.current
    val appKey = app.packageName + "/" + app.activityName
    val state = produceState<ImageBitmap?>(
        initialValue = arcadeIconCache.get(appKey),
        key1 = appKey,
    ) {
        val cached = arcadeIconCache.get(appKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { loadIcon(context, app, null, ARCADE_ICON_PX) }
        if (loaded != null) arcadeIconCache.put(appKey, loaded)
        value = loaded
    }
    return state.value
}

/** Mask shape for app icons, chosen in CONFIG. */
@Composable
fun rememberIconShape(): Shape {
    val design = LocalLynDesign.current
    return remember(design.iconShape) {
        when (design.iconShape) {
            IconShapes.CIRCLE -> CircleShape
            IconShapes.SQUARE -> RoundedCornerShape(percent = 12)
            else -> RoundedCornerShape(percent = 30)
        }
    }
}

private fun loadIcon(
    context: Context,
    app: AppEntry,
    glass: GlassSpec?,
    sizePx: Int = ICON_PX,
): ImageBitmap? = runCatching {
    val pm = context.packageManager
    val drawable = runCatching {
        @Suppress("DEPRECATION")
        val info = pm.getActivityInfo(ComponentName(app.packageName, app.activityName), 0)
        info.loadIcon(pm)
    }.recoverCatching {
        pm.getApplicationIcon(app.packageName)
    }.getOrElse {
        pm.defaultActivityIcon
    }
    val bitmap = if (glass == null) {
        drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    } else {
        compositeGlassIcon(drawable, glass)
    }
    bitmap.asImageBitmap()
}.getOrNull()

/**
 * Draws a frosted glass tile and puts the adaptive layer on it.
 * MONO uses the monochrome layer (API 33+), then the foreground layer, then the original icon.
 * FOREGROUND uses the adaptive foreground layer.
 * An app without an adaptive icon shows its original icon inside the glass tile.
 * PERFORMANCE mode uses a flat tile without the frost gradient and shine.
 */
private fun compositeGlassIcon(drawable: Drawable, spec: GlassSpec): Bitmap {
    val size = ICON_PX
    val s = size.toFloat()
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val top = withAlpha(spec.tileTop, if (spec.frosted) 0.66f else 0.5f)
    val bottom = withAlpha(spec.tileBottom, if (spec.frosted) 0.42f else 0.5f)
    paint.shader = if (spec.frosted) {
        LinearGradient(0f, 0f, s, s, top, bottom, Shader.TileMode.CLAMP)
    } else {
        null
    }
    paint.color = top
    canvas.drawRect(0f, 0f, s, s, paint)

    if (spec.frosted) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, s * 0.6f,
            withAlpha(0xFFFFFFFF.toInt(), 0.3f),
            withAlpha(0xFFFFFFFF.toInt(), 0f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, s, s * 0.6f, paint)
    }
    if (spec.shine) {
        paint.shader = RadialGradient(
            s * 0.28f, s * 0.18f, s * 0.55f,
            withAlpha(0xFFFFFFFF.toInt(), 0.35f),
            withAlpha(0xFFFFFFFF.toInt(), 0f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, s, s, paint)
    }
    paint.shader = null

    val adaptive = drawable as? AdaptiveIconDrawable
    val monoLayer: Drawable? = if (Build.VERSION.SDK_INT >= 33) adaptive?.monochrome else null
    val layer: Drawable? = when {
        adaptive == null -> null
        spec.mono -> monoLayer ?: adaptive.foreground
        else -> adaptive.foreground
    }

    val layerColor: Int? = when {
        layer == null -> null
        spec.mono -> if (spec.tintLayer) spec.accentColor else spec.neutralColor
        spec.tintLayer -> spec.accentColor
        else -> null
    }

    if (layer != null) {
        val drawLayer = layer.mutate()
        if (layerColor != null) {
            drawLayer.colorFilter = PorterDuffColorFilter(layerColor, PorterDuff.Mode.SRC_IN)
        }
        drawLayer.setBounds(0, 0, size, size)
        drawLayer.draw(canvas)
    } else {
        // Fallback: the original icon inside the glass tile.
        val inset = (size * 0.16f).toInt()
        val original = drawable.mutate()
        original.colorFilter = null
        original.setBounds(inset, inset, size - inset, size - inset)
        original.draw(canvas)
    }
    return out
}

private fun withAlpha(color: Int, alpha: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
    return (a shl 24) or (color and 0x00FFFFFF)
}
