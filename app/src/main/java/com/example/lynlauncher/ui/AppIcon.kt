package com.example.lynlauncher.ui

import android.content.ComponentName
import android.content.Context
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.PackIconRules
import com.example.lynlauncher.plugin.PackIcons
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
private const val MAX_FILTER_BYTES = 512 * 1024
private const val MAX_FILTER_ENTRIES = 6000

/** Drops cached icon bitmaps to free memory. Icons reload when they are shown again. */
internal fun clearAppIconCaches() {
    iconCache.evictAll()
    arcadeIconCache.evictAll()
    synchronized(filterLock) { filterCache = null }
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
    val packIcons by PackIconRules.icons.collectAsStateWithLifecycle()
    val packKey = packIcons.packPackage + "|" + (packIcons.icons[app.packageName] ?: "")
    val cacheKey = appKey + "|" + packKey + "|" + (spec?.cacheKey ?: "plain") + "|" + app.webIconRev
    val state = produceState<ImageBitmap?>(
        initialValue = iconCache.get(cacheKey),
        key1 = cacheKey,
    ) {
        val cached = iconCache.get(cacheKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { loadIcon(context, app, spec, ICON_PX, packIcons) }
        if (loaded != null) iconCache.put(cacheKey, loaded)
        value = loaded
    }
    return state.value
}

/** Large plain app icon for the GAME arcade deck carousel. */
@Composable
fun rememberArcadeIcon(app: AppEntry): ImageBitmap? {
    val context = LocalContext.current
    val packIcons by PackIconRules.icons.collectAsStateWithLifecycle()
    val appKey = app.packageName + "/" + app.activityName
    val cacheKey = appKey + "|" + packIcons.packPackage + "|" + (packIcons.icons[app.packageName] ?: "") + "|" + app.webIconRev
    val state = produceState<ImageBitmap?>(
        initialValue = arcadeIconCache.get(cacheKey),
        key1 = cacheKey,
    ) {
        val cached = arcadeIconCache.get(cacheKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            loadIcon(context, app, null, ARCADE_ICON_PX, packIcons)
        }
        if (loaded != null) arcadeIconCache.put(cacheKey, loaded)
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
    packIcons: PackIcons = PackIcons(),
): ImageBitmap? = runCatching {
    // A pack icon wins when the theme pack points to an icon pack or a custom icon file.
    // A missing icon pack, missing drawable or bad file falls back to the app's own icon.
    val drawable = resolvePackIcon(context, app, packIcons) ?: loadAppDrawable(context, app)
    val bitmap = if (glass == null) {
        drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    } else {
        compositeGlassIcon(drawable, glass)
    }
    bitmap.asImageBitmap()
}.getOrNull()

private fun loadAppDrawable(context: Context, app: AppEntry): Drawable {
    val pm = context.packageManager
    if (app.isWebApp) return loadWebAppDrawable(context, app)
    return runCatching {
        @Suppress("DEPRECATION")
        val info = pm.getActivityInfo(ComponentName(app.packageName, app.activityName), 0)
        info.loadIcon(pm)
    }.recoverCatching {
        pm.getApplicationIcon(app.packageName)
    }.getOrElse {
        pm.defaultActivityIcon
    }
}

/** Web app icon: saved or live browser shortcut icon, else a letter tile. */
private fun loadWebAppDrawable(context: Context, app: AppEntry): Drawable {
    val web = WebApps.idFromPackage(app.packageName)?.let { id -> WebApps.find(context, id) }
    if (web != null) return WebApps.iconDrawable(context, web, ICON_PX)
    return WebApps.monogramDrawable(context, app.label, app.packageName, ICON_PX)
}

/** Icon pack appfilter cache: one mapping per icon pack package. */
private val filterLock = Any()
private var filterCache: Pair<String, Map<String, String>>? = null

/**
 * Resolves a pack icon for [app]. Order:
 * 1. An imported icon file from the theme pack zip (`filesDir/pack_icons`).
 * 2. The drawable named in `iconPack.icons` inside the icon pack package.
 * 3. The icon pack's `appfilter.xml` mapping for the app package or activity.
 * Returns null when the pack has no usable icon, so the app's own icon shows.
 */
private fun resolvePackIcon(context: Context, app: AppEntry, icons: PackIcons): Drawable? {
    if (icons.isEmpty) return null
    val named = icons.icons[app.packageName]
    if (named != null) {
        importedIconFile(context, named)?.let { file ->
            val bitmap = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (bitmap != null) return BitmapDrawable(context.resources, bitmap)
        }
    }
    val pack = icons.packPackage
    if (pack.isEmpty()) return null
    val name = named ?: iconPackMapping(context, pack, app) ?: return null
    return iconPackDrawable(context, pack, name)
}

/** Finds an imported custom icon file by name, with or without the extension. */
private fun importedIconFile(context: Context, name: String): java.io.File? {
    val dir = java.io.File(context.filesDir, "pack_icons")
    val candidates = listOf(name, "$name.png", "$name.webp")
    for (candidate in candidates) {
        val file = java.io.File(dir, candidate)
        if (file.isFile && file.length() in 1..PackIcons.MAX_ICON_FILE_BYTES) return file
    }
    return null
}

/** Reads the appfilter.xml mapping of an installed icon pack. Returns an empty map on failure. */
private fun iconPackMapping(context: Context, pack: String, app: AppEntry): String? {
    val mapping = appFilter(context, pack)
    if (mapping.isEmpty()) return null
    val activity = app.activityName
    val full = (app.packageName + "/" + activity).lowercase()
    val short = (app.packageName + "/" + activity.substringAfterLast('.')).lowercase()
    return mapping[full] ?: mapping[short] ?: mapping[app.packageName.lowercase()]
}

private fun appFilter(context: Context, pack: String): Map<String, String> {
    synchronized(filterLock) {
        filterCache?.let { (cachedPack, map) -> if (cachedPack == pack) return map }
        val parsed = loadAppFilter(context, pack)
        filterCache = pack to parsed
        return parsed
    }
}

private fun loadAppFilter(context: Context, pack: String): Map<String, String> {
    val res = runCatching { context.packageManager.getResourcesForApplication(pack) }.getOrNull()
        ?: return emptyMap()
    // Most icon packs keep appfilter.xml in assets. Some keep it in res/xml.
    val text = readAssetText(res, "appfilter.xml")
    if (text != null) return parseAppFilter(text)
    return runCatching {
        val id = res.getIdentifier("appfilter", "xml", pack)
        if (id == 0) return emptyMap()
        res.getXml(id).use { parser -> parseAppFilterXml(parser) }
    }.getOrDefault(emptyMap())
}

private fun readAssetText(res: Resources, name: String): String? = runCatching {
    res.assets.open(name).use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_FILTER_BYTES) return@use null
            out.write(buffer, 0, read)
        }
        String(out.toByteArray(), Charsets.UTF_8)
    }
}.getOrNull()

private fun parseAppFilter(text: String): Map<String, String> {
    val out = HashMap<String, String>()
    for (match in ITEM_TAG.findAll(text)) {
        if (out.size >= MAX_FILTER_ENTRIES) break
        val raw = match.value
        val component = ATTR_COMPONENT.find(raw)?.groupValues?.getOrNull(1) ?: continue
        val drawable = ATTR_DRAWABLE.find(raw)?.groupValues?.getOrNull(1)
            ?.trim()?.lowercase() ?: continue
        addFilterEntry(out, component, drawable)
    }
    return out
}

private fun parseAppFilterXml(parser: XmlResourceParser): Map<String, String> {
    val out = HashMap<String, String>()
    var event = parser.eventType
    while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
        if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "item") {
            if (out.size >= MAX_FILTER_ENTRIES) break
            val component = parser.getAttributeValue(null, "component")
            val drawable = parser.getAttributeValue(null, "drawable")?.trim()?.lowercase()
            if (component != null && drawable != null) addFilterEntry(out, component, drawable)
        }
        event = parser.next()
    }
    parser.close()
    return out
}

/** Adds ComponentInfo{pkg/activity} as a component key and its package key to [out]. */
private fun addFilterEntry(out: MutableMap<String, String>, component: String, drawable: String) {
    if (!PackIcons.ICON_NAME.matches(drawable)) return
    val inner = component.substringAfter('{', "").substringBefore('}', "").trim().lowercase()
    if (inner.isEmpty() || inner.length > 256) return
    out.putIfAbsent(inner, drawable)
    if ('/' in inner) {
        val pkg = inner.substringBefore('/')
        if (pkg.isNotEmpty()) out.putIfAbsent(pkg, drawable)
    }
}

/** Loads one drawable resource from the icon pack package by name. */
private fun iconPackDrawable(context: Context, pack: String, name: String): Drawable? = runCatching {
    if (!PackIcons.ICON_NAME.matches(name)) return null
    val res = context.packageManager.getResourcesForApplication(pack)
    val id = res.getIdentifier(name, "drawable", pack)
    if (id == 0) return null
    res.getDrawable(id, null)
}.getOrNull()

private val ITEM_TAG = Regex("<item\\b[^>]*>")
private val ATTR_COMPONENT = Regex("component\\s*=\\s*\"([^\"]+)\"")
private val ATTR_DRAWABLE = Regex("drawable\\s*=\\s*\"([^\"]+)\"")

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
