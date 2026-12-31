package com.example.lynlauncher.plugin

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Kinds of free-form decoration items. Images and text share one ordered layer list. */
object DecorKinds {
    const val IMAGE = "image"
    const val TEXT = "text"
    val ALL: List<String> = listOf(IMAGE, TEXT)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: TEXT
}

/** Bundled open-license fonts (SIL Open Font License). Dela Gothic One supports Japanese. */
object DecorFonts {
    const val ORBITRON = "orbitron"
    const val RAJDHANI = "rajdhani"
    const val CHAKRA_PETCH = "chakra_petch"
    const val AUDIOWIDE = "audiowide"
    const val SHARE_TECH_MONO = "share_tech_mono"
    const val DELA_GOTHIC_ONE = "dela_gothic_one"

    val ALL: List<String> = listOf(
        ORBITRON,
        RAJDHANI,
        CHAKRA_PETCH,
        AUDIOWIDE,
        SHARE_TECH_MONO,
        DELA_GOTHIC_ONE,
    )

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: ORBITRON

    fun label(id: String): String = when (clean(id)) {
        RAJDHANI -> "RAJDHANI"
        CHAKRA_PETCH -> "CHAKRA PETCH"
        AUDIOWIDE -> "AUDIOWIDE"
        SHARE_TECH_MONO -> "SHARE TECH MONO"
        DELA_GOTHIC_ONE -> "DELA GOTHIC ONE · JP"
        else -> "ORBITRON"
    }
}

/** Color roles for free text. Palette colors follow the active palette; CUSTOM uses a picked hex color. */
object DecorTextColors {
    const val TEXT = "text"
    const val INK = "ink"
    const val ACCENT = "accent"
    const val SECONDARY = "secondary"
    const val FRAME = "frame"
    const val CUSTOM = "custom"

    val ALL: List<String> = listOf(TEXT, INK, ACCENT, SECONDARY, FRAME, CUSTOM)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: TEXT

    fun label(id: String): String = when (clean(id)) {
        INK -> "INK"
        ACCENT -> "ACCENT"
        SECONDARY -> "SECONDARY"
        FRAME -> "FRAME"
        CUSTOM -> "CUSTOM"
        else -> "TEXT"
    }

    fun resolve(role: String, customHex: String, palette: LynPalette): Color = when (clean(role)) {
        INK -> palette.textOnLight
        ACCENT -> palette.accentCoral
        SECONDARY -> palette.accentAmber
        FRAME -> palette.surfaceSecondary
        CUSTOM -> DecorStore.parseColor(customHex) ?: palette.textOnDark
        else -> palette.textOnDark
    }
}

/**
 * One free-floating decoration: a borderless PNG or a line of text.
 * Position and size are screen-relative: x/y is the center in 0..1 of the container,
 * w/h is the size as a fraction of the container width and height. This keeps layouts
 * correct over different screen sizes and orientations.
 */
@Immutable
data class DecorItem(
    val id: String,
    val kind: String = DecorKinds.IMAGE,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val w: Float = 0.35f,
    val h: Float = 0.35f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    /** When true the item cannot be dragged or resized in edit mode; tap still selects it to unlock. */
    val locked: Boolean = false,
    val floating: Boolean = false,
    val glow: Boolean = false,
    /** Image file name inside filesDir/decor. Empty for text. */
    val file: String = "",
    val text: String = "",
    val font: String = DecorFonts.ORBITRON,
    val colorRole: String = DecorTextColors.TEXT,
    val colorCustom: String = "#FFFFFF",
    val outline: Boolean = false,
    val vertical: Boolean = false,
    /** Normalized crop rectangle inside the source PNG, from 0 to 1. Full image is 0, 0, 1, 1. */
    val cropX: Float = 0f,
    val cropY: Float = 0f,
    val cropW: Float = 1f,
    val cropH: Float = 1f,
)

/** Saves, loads and clamps decoration items. Layout keys are page/orientation based. */
object DecorStore {
    const val MAX_ITEMS_PER_LAYOUT = 120
    const val MAX_TEXT = 80
    private const val MAX_KEY = 90
    private val ID_SAFE = Regex("^[A-Za-z0-9_-]{1,48}$")
    private val FILE_SAFE = Regex("^[A-Za-z0-9._-]{1,90}$")

    fun newId(): String = "d" + UUID.randomUUID().toString().replace("-", "").take(20)

    fun newFileId(): String = "decor_" + UUID.randomUUID().toString().replace("-", "").take(16) + ".png"

    fun cleanKey(raw: String?): String = raw?.trim()?.take(MAX_KEY) ?: ""

    fun clampRotation(deg: Float): Float {
        if (!deg.isFinite()) return 0f
        var r = deg % 360f
        if (r >= 180f) r -= 360f
        if (r < -180f) r += 360f
        return r
    }

    fun cleanItem(item: DecorItem): DecorItem {
        val kind = DecorKinds.clean(item.kind)
        val safeId = item.id.takeIf { ID_SAFE.matches(it) } ?: newId()
        val file = cleanFileName(item.file)
        val cropW = (if (item.cropW.isFinite()) item.cropW else 1f).coerceIn(0.05f, 1f)
        val cropH = (if (item.cropH.isFinite()) item.cropH else 1f).coerceIn(0.05f, 1f)
        val rawCropX = if (item.cropX.isFinite()) item.cropX else 0f
        val rawCropY = if (item.cropY.isFinite()) item.cropY else 0f
        return item.copy(
            id = safeId,
            kind = kind,
            x = if (item.x.isFinite()) item.x.coerceIn(0f, 1f) else 0.5f,
            y = if (item.y.isFinite()) item.y.coerceIn(0f, 1f) else 0.5f,
            w = if (item.w.isFinite()) item.w.coerceIn(0.03f, 2.2f) else 0.35f,
            h = if (item.h.isFinite()) item.h.coerceIn(0.03f, 2.2f) else 0.35f,
            rotation = clampRotation(item.rotation),
            opacity = if (item.opacity.isFinite()) item.opacity.coerceIn(0.05f, 1f) else 1f,
            file = if (kind == DecorKinds.IMAGE) file else "",
            text = if (kind == DecorKinds.TEXT) {
                item.text.replace('\n', ' ').trim().take(MAX_TEXT).ifEmpty { "TEXT" }
            } else "",
            font = DecorFonts.clean(item.font),
            colorRole = DecorTextColors.clean(item.colorRole),
            colorCustom = formatColor(parseColor(item.colorCustom) ?: Color.White),
            cropX = if (kind == DecorKinds.IMAGE) rawCropX.coerceIn(0f, 1f - cropW) else 0f,
            cropY = if (kind == DecorKinds.IMAGE) rawCropY.coerceIn(0f, 1f - cropH) else 0f,
            cropW = if (kind == DecorKinds.IMAGE) cropW else 1f,
            cropH = if (kind == DecorKinds.IMAGE) cropH else 1f,
        )
    }

    fun cleanFileName(raw: String?): String {
        val name = raw?.trim()?.substringAfterLast('/')?.substringAfterLast('\\') ?: return ""
        if (name.contains("..") || !FILE_SAFE.matches(name)) return ""
        return name
    }

    fun parseColor(raw: String?): Color? {
        val s = raw?.trim()?.removePrefix("#") ?: return null
        if (s.length != 6 && s.length != 8) return null
        if (s.any { it !in "0123456789abcdefABCDEF" }) return null
        val value = s.toLongOrNull(16) ?: return null
        return if (s.length == 6) Color(0xFF000000L or value) else Color(value)
    }

    fun formatColor(color: Color): String = "#%06X".format(color.toArgb() and 0xFFFFFF)

    fun decode(raw: String?): Map<String, List<DecorItem>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decodeObject(obj)
    }

    fun decodeObject(obj: JSONObject?): Map<String, List<DecorItem>> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, List<DecorItem>>()
        val names = obj.keys().asSequence().toList()
        for (rawKey in names) {
            val key = cleanKey(rawKey)
            if (key.isEmpty()) continue
            val array = obj.optJSONArray(rawKey) ?: continue
            val items = ArrayList<DecorItem>()
            val seen = HashSet<String>()
            for (i in 0 until array.length()) {
                if (items.size >= MAX_ITEMS_PER_LAYOUT) break
                val o = array.optJSONObject(i) ?: continue
                val item = decodeItem(o) ?: continue
                if (!seen.add(item.id)) continue
                items.add(item)
            }
            if (items.isNotEmpty()) out[key] = items
        }
        return out
    }

    fun encode(layouts: Map<String, List<DecorItem>>): JSONObject {
        val root = JSONObject()
        for ((rawKey, items) in layouts) {
            val key = cleanKey(rawKey)
            if (key.isEmpty() || items.isEmpty()) continue
            val array = JSONArray()
            for (item in items.take(MAX_ITEMS_PER_LAYOUT)) {
                array.put(encodeItem(cleanItem(item)))
            }
            root.put(key, array)
        }
        return root
    }

    private fun encodeItem(item: DecorItem): JSONObject = JSONObject()
        .put("id", item.id)
        .put("kind", item.kind)
        .put("x", item.x.toDouble())
        .put("y", item.y.toDouble())
        .put("w", item.w.toDouble())
        .put("h", item.h.toDouble())
        .put("rotation", item.rotation.toDouble())
        .put("opacity", item.opacity.toDouble())
        .put("locked", item.locked)
        .put("floating", item.floating)
        .put("glow", item.glow)
        .put("file", item.file)
        .put("text", item.text)
        .put("font", item.font)
        .put("colorRole", item.colorRole)
        .put("colorCustom", item.colorCustom)
        .put("outline", item.outline)
        .put("vertical", item.vertical)
        .put("cropX", item.cropX.toDouble())
        .put("cropY", item.cropY.toDouble())
        .put("cropW", item.cropW.toDouble())
        .put("cropH", item.cropH.toDouble())

    private fun decodeItem(o: JSONObject): DecorItem? {
        val kind = DecorKinds.clean(o.optString("kind", DecorKinds.IMAGE))
        val file = cleanFileName(o.optString("file", ""))
        if (kind == DecorKinds.IMAGE && file.isEmpty()) return null
        val raw = DecorItem(
            id = o.optString("id", ""),
            kind = kind,
            x = o.floatOr("x", 0.5f),
            y = o.floatOr("y", 0.5f),
            w = o.floatOr("w", 0.35f),
            h = o.floatOr("h", 0.35f),
            rotation = o.floatOr("rotation", 0f),
            opacity = o.floatOr("opacity", 1f),
            locked = o.optBoolean("locked", false),
            floating = o.optBoolean("floating", false),
            glow = o.optBoolean("glow", false),
            file = file,
            text = o.optString("text", "TEXT"),
            font = DecorFonts.clean(o.optString("font", DecorFonts.ORBITRON)),
            colorRole = DecorTextColors.clean(o.optString("colorRole", DecorTextColors.TEXT)),
            colorCustom = o.optString("colorCustom", "#FFFFFF"),
            outline = o.optBoolean("outline", false),
            vertical = o.optBoolean("vertical", false),
            cropX = o.floatOr("cropX", 0f),
            cropY = o.floatOr("cropY", 0f),
            cropW = o.floatOr("cropW", 1f),
            cropH = o.floatOr("cropH", 1f),
        )
        return cleanItem(raw)
    }

    private fun JSONObject.floatOr(key: String, fallback: Float): Float {
        val d = optDouble(key, Double.NaN)
        return if (d.isFinite()) d.toFloat() else fallback
    }
}
