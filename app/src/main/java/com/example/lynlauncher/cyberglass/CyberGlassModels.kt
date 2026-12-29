package com.example.lynlauncher.cyberglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/** Accent choices for the Cyber Glass add-on. One accent per theme; the default is lime. */
object CyberAccents {
    const val LIME = "lime"
    const val CYAN = "cyan"
    const val MAGENTA = "magenta"
    const val AMBER = "amber"
    const val VIOLET = "violet"
    const val ICE = "ice"
    /** Takes the accent from the wallpaper color. Resolved where the wallpaper is known. */
    const val AUTO = "auto"

    val ALL: List<String> = listOf(LIME, CYAN, MAGENTA, AMBER, VIOLET, ICE)
    /** Global accent choices, with AUTO. Per-widget styles use [ALL], so they follow the global accent. */
    val GLOBAL: List<String> = ALL + AUTO

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in GLOBAL } ?: LIME

    fun label(id: String): String = if (clean(id) == AUTO) "AUTO" else clean(id).uppercase()

    /** The single accent color of the theme. AUTO resolves elsewhere; its fallback is lime. */
    fun color(id: String): Color = when (clean(id)) {
        CYAN -> Color(0xFF39E6FF)
        MAGENTA -> Color(0xFFFF4CD8)
        AMBER -> Color(0xFFFFC24D)
        VIOLET -> Color(0xFFAE8CFF)
        ICE -> Color(0xFFD4F3FF)
        else -> Color(0xFFB6FF3B)
    }
}

/** Corner shape drawn by the Cyber Glass frame. */
object CyberCorners {
    const val NOTCH = "notch"
    const val ANGLE = "angle"
    const val ROUND = "round"

    val ALL: List<String> = listOf(NOTCH, ANGLE, ROUND)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: NOTCH

    fun label(id: String): String = when (clean(id)) {
        ANGLE -> "ANGLED"
        ROUND -> "ROUND"
        else -> "NOTCHED"
    }
}

/** Border decoration drawn on top of the glass by the Cyber Glass frame. */
object CyberBorders {
    const val NONE = "none"
    const val EDGE = "edge"
    const val HAZARD = "hazard"
    const val BOTH = "both"

    val ALL: List<String> = listOf(NONE, EDGE, HAZARD, BOTH)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: BOTH

    fun label(id: String): String = when (clean(id)) {
        NONE -> "NONE"
        EDGE -> "EDGE"
        HAZARD -> "HAZARD"
        else -> "EDGE + HAZARD"
    }

    fun hasEdge(id: String): Boolean {
        val clean = clean(id)
        return clean == EDGE || clean == BOTH
    }

    fun hasHazard(id: String): Boolean {
        val clean = clean(id)
        return clean == HAZARD || clean == BOTH
    }
}

/** Shape of the Cyber Glass radial menu: its ring and center disc. */
object CyberRadialShapes {
    const val CIRCLE = "circle"
    const val HEXAGON = "hexagon"
    const val OCTAGON = "octagon"

    val ALL: List<String> = listOf(CIRCLE, HEXAGON, OCTAGON)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: CIRCLE

    fun label(id: String): String = when (clean(id)) {
        HEXAGON -> "HEXAGON"
        OCTAGON -> "OCTAGON"
        else -> "CIRCLE"
    }

    /** Number of polygon sides, or 0 for the classic circle ring. */
    fun sides(id: String): Int = when (clean(id)) {
        HEXAGON -> 6
        OCTAGON -> 8
        else -> 0
    }
}

/** Actions that can sit on the Cyber Glass radial SHORTCUTS ring, after the pinned dock apps. */
object CyberRadialSlots {
    const val APPS = "apps"
    const val SEARCH = "search"
    const val WINDOWS = "windows"
    const val ADD_WIDGET = "add_widget"
    const val CONTROLS = "controls"
    const val WIFI = "wifi"
    const val BLUETOOTH = "bluetooth"
    const val TORCH = "torch"
    const val VOLUME = "volume"
    const val BRIGHTNESS = "brightness"

    const val MAX = 10

    val ALL: List<String> = listOf(
        APPS,
        SEARCH,
        WINDOWS,
        ADD_WIDGET,
        CONTROLS,
        WIFI,
        BLUETOOTH,
        TORCH,
        VOLUME,
        BRIGHTNESS,
    )
    /** The default shortcuts ring actions: the same as before radial slots were configurable. */
    val DEFAULT: List<String> = listOf(APPS, SEARCH, WINDOWS, ADD_WIDGET)

    fun label(id: String): String = when (id) {
        APPS -> "APPS"
        SEARCH -> "SEARCH"
        WINDOWS -> "WINDOWS"
        ADD_WIDGET -> "ADD WIDGET"
        CONTROLS -> "CONTROLS"
        WIFI -> "WI-FI"
        BLUETOOTH -> "BLUETOOTH"
        TORCH -> "TORCH"
        VOLUME -> "VOLUME"
        BRIGHTNESS -> "BRIGHTNESS"
        else -> id.uppercase()
    }

    fun code(id: String): String = when (id) {
        APPS -> "AP"
        SEARCH -> "SE"
        WINDOWS -> "WN"
        ADD_WIDGET -> "WG"
        CONTROLS -> "CT"
        WIFI -> "WF"
        BLUETOOTH -> "BT"
        TORCH -> "TL"
        VOLUME -> "VL"
        BRIGHTNESS -> "BR"
        else -> "??"
    }

    fun hint(id: String): String = when (id) {
        APPS -> "Opens the full-screen app grid."
        SEARCH -> "Opens the center search for apps and settings."
        WINDOWS -> "Opens the window overview."
        ADD_WIDGET -> "Opens the Add Widget dialog."
        CONTROLS -> "Opens the quick-controls panel above the dock."
        WIFI -> "Shows the Wi-Fi state and opens the Android Wi-Fi panel."
        BLUETOOTH -> "Shows the Bluetooth state and opens Bluetooth settings."
        TORCH -> "Toggles the camera flashlight directly and stays on the ring."
        VOLUME -> "Raises media volume one step; wraps to zero at max."
        BRIGHTNESS -> "Raises screen brightness one step with write access; otherwise opens display settings."
        else -> ""
    }

    /** Drops unknown ids and duplicates and keeps at most [MAX] slots in order. */
    fun cleanList(raw: List<String>): List<String> {
        val out = ArrayList<String>()
        raw.forEach { part ->
            val id = part.trim().lowercase()
            if (id in ALL && id !in out && out.size < MAX) out.add(id)
        }
        return out
    }
}

/**
 * One per-widget Cyber Glass style override. "default" or a negative value follows the global
 * settings. Bad values fall back to the global settings.
 */
@Immutable
data class CyberWidgetStyle(
    val accent: String = DEFAULT,
    val corner: String = DEFAULT,
    val border: String = DEFAULT,
    val blur: Float = FOLLOW,
    val opacity: Float = FOLLOW,
) {
    val isEmpty: Boolean
        get() = accent == DEFAULT && corner == DEFAULT && border == DEFAULT &&
            blur < 0f && opacity < 0f

    companion object {
        const val DEFAULT = "default"
        const val FOLLOW = -1f
        val NONE = CyberWidgetStyle()

        fun clean(raw: CyberWidgetStyle): CyberWidgetStyle = CyberWidgetStyle(
            accent = raw.accent.trim().lowercase()
                .takeIf { it == DEFAULT || it in CyberAccents.ALL } ?: DEFAULT,
            corner = raw.corner.trim().lowercase()
                .takeIf { it == DEFAULT || it in CyberCorners.ALL } ?: DEFAULT,
            border = raw.border.trim().lowercase()
                .takeIf { it == DEFAULT || it in CyberBorders.ALL } ?: DEFAULT,
            blur = raw.blur.takeIf { it.isFinite() && it >= 0f }?.coerceIn(0f, 1f) ?: FOLLOW,
            opacity = raw.opacity.takeIf { it.isFinite() && it >= 0f }?.coerceIn(0.3f, 1f) ?: FOLLOW,
        )
    }
}

/** Resolved style for one surface: accent, corner, border, blur and opacity after overrides. */
@Immutable
data class CyberSurfaceStyle(
    val accent: Color,
    val corner: String,
    val border: String,
    val blur: Float,
    val opacity: Float,
    val performance: Boolean,
)

/**
 * Settings for the optional Cyber Glass add-on. Both toggles are off by default, so the
 * launcher and desktop mode look and work as before.
 */
@Immutable
data class CyberGlassSettings(
    val themeOn: Boolean = false,
    val desktopOn: Boolean = false,
    val accent: String = CyberAccents.LIME,
    val blur: Float = 0.7f,
    val opacity: Float = 1f,
    val corner: String = CyberCorners.NOTCH,
    val border: String = CyberBorders.BOTH,
    val performance: Boolean = false,
    /** Turns performance mode on while the battery is low and not charging. */
    val autoPerformance: Boolean = false,
    val widgetStyles: Map<String, CyberWidgetStyle> = emptyMap(),
    /** Actions on the radial SHORTCUTS ring after the pinned dock apps, in order. */
    val radialSlots: List<String> = CyberRadialSlots.DEFAULT,
    /** Ring shape of the radial menu: CIRCLE, HEXAGON or OCTAGON. */
    val radialShape: String = CyberRadialShapes.CIRCLE,
    /** Opacity of the radial menu chrome and backdrop, from 0.35 to 1. */
    val radialOpacity: Float = 1f,
    /** Overall size scale of the radial menu, from 0.75 to 1.35. */
    val radialSize: Float = 1f,
) {
    /** Resolves the style for a widget: its own overrides first, then the global values. */
    fun surfaceFor(widgetId: String? = null, autoAccent: Color? = null): CyberSurfaceStyle {
        val own = widgetId?.let { widgetStyles[it] } ?: CyberWidgetStyle.NONE
        val accentId = own.accent.takeIf { it != CyberWidgetStyle.DEFAULT } ?: accent
        val cornerId = own.corner.takeIf { it != CyberWidgetStyle.DEFAULT } ?: corner
        val borderId = own.border.takeIf { it != CyberWidgetStyle.DEFAULT } ?: border
        val rawAccent = if (accentId == CyberAccents.AUTO) {
            autoAccent ?: CyberAccents.color(CyberAccents.LIME)
        } else {
            CyberAccents.color(accentId)
        }
        return CyberSurfaceStyle(
            accent = cyberEnsureContrast(rawAccent, Color(0xFF0D141C), 3.6f),
            corner = CyberCorners.clean(cornerId),
            border = CyberBorders.clean(borderId),
            blur = if (own.blur >= 0f) own.blur else blur,
            opacity = if (own.opacity >= 0f) own.opacity else opacity,
            performance = performance,
        )
    }

    companion object {
        const val MAX_OVERRIDES = 24
        private const val MAX_ID = 64
        val DEFAULT = CyberGlassSettings()

        fun clean(raw: CyberGlassSettings): CyberGlassSettings {
            val cleanStyles = LinkedHashMap<String, CyberWidgetStyle>()
            raw.widgetStyles.forEach { (key, value) ->
                if (cleanStyles.size >= MAX_OVERRIDES) return@forEach
                val id = key.trim().takeIf { it.isNotEmpty() && it.length <= MAX_ID } ?: return@forEach
                val style = CyberWidgetStyle.clean(value)
                if (!style.isEmpty) cleanStyles[id] = style
            }
            return CyberGlassSettings(
                themeOn = raw.themeOn,
                desktopOn = raw.desktopOn,
                accent = CyberAccents.clean(raw.accent),
                blur = raw.blur.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: DEFAULT.blur,
                opacity = raw.opacity.takeIf { it.isFinite() }?.coerceIn(0.4f, 1f) ?: 1f,
                corner = CyberCorners.clean(raw.corner),
                border = CyberBorders.clean(raw.border),
                performance = raw.performance,
                autoPerformance = raw.autoPerformance,
                widgetStyles = cleanStyles,
                radialSlots = CyberRadialSlots.cleanList(raw.radialSlots),
                radialShape = CyberRadialShapes.clean(raw.radialShape),
                radialOpacity = raw.radialOpacity.takeIf { it.isFinite() }?.coerceIn(0.35f, 1f) ?: 1f,
                radialSize = raw.radialSize.takeIf { it.isFinite() }?.coerceIn(0.75f, 1.35f) ?: 1f,
            )
        }

        /** Encodes the settings as JSON text. Bad values are cleaned first. */
        fun encode(settings: CyberGlassSettings): String {
            val clean = clean(settings)
            val obj = JSONObject()
            obj.put("themeOn", clean.themeOn)
            obj.put("desktopOn", clean.desktopOn)
            obj.put("accent", clean.accent)
            obj.put("blur", clean.blur.toDouble())
            obj.put("opacity", clean.opacity.toDouble())
            obj.put("corner", clean.corner)
            obj.put("border", clean.border)
            obj.put("performance", clean.performance)
            obj.put("autoPerformance", clean.autoPerformance)
            if (clean.widgetStyles.isNotEmpty()) {
                val styles = JSONObject()
                clean.widgetStyles.forEach { (id, style) ->
                    val row = JSONObject()
                    row.put("accent", style.accent)
                    row.put("corner", style.corner)
                    row.put("border", style.border)
                    row.put("blur", style.blur.toDouble())
                    row.put("opacity", style.opacity.toDouble())
                    styles.put(id, row)
                }
                obj.put("widgetStyles", styles)
            }
            val slots = JSONArray()
            clean.radialSlots.forEach { slots.put(it) }
            obj.put("radialSlots", slots)
            obj.put("radialShape", clean.radialShape)
            obj.put("radialOpacity", clean.radialOpacity.toDouble())
            obj.put("radialSize", clean.radialSize.toDouble())
            return obj.toString()
        }

        /** Decodes saved settings. Broken or missing data falls back to both toggles off. */
        fun decode(raw: String?): CyberGlassSettings {
            if (raw.isNullOrBlank()) return DEFAULT
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return DEFAULT
            val styles = LinkedHashMap<String, CyberWidgetStyle>()
            obj.optJSONObject("widgetStyles")?.let { map ->
                map.keys().forEach { key ->
                    val row = map.optJSONObject(key) ?: return@forEach
                    styles[key] = CyberWidgetStyle(
                        accent = row.optString("accent", CyberWidgetStyle.DEFAULT),
                        corner = row.optString("corner", CyberWidgetStyle.DEFAULT),
                        border = row.optString("border", CyberWidgetStyle.DEFAULT),
                        blur = row.optDouble("blur", CyberWidgetStyle.FOLLOW.toDouble()).toFloat(),
                        opacity = row.optDouble("opacity", CyberWidgetStyle.FOLLOW.toDouble()).toFloat(),
                    )
                }
            }
            val slots = ArrayList<String>()
            obj.optJSONArray("radialSlots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) slots.add(id)
                }
            }
            return clean(
                CyberGlassSettings(
                    themeOn = obj.optBoolean("themeOn", false),
                    desktopOn = obj.optBoolean("desktopOn", false),
                    accent = obj.optString("accent", CyberAccents.LIME),
                    blur = obj.optDouble("blur", DEFAULT.blur.toDouble()).toFloat(),
                    opacity = obj.optDouble("opacity", 1.0).toFloat(),
                    corner = obj.optString("corner", CyberCorners.NOTCH),
                    border = obj.optString("border", CyberBorders.BOTH),
                    performance = obj.optBoolean("performance", false),
                    autoPerformance = obj.optBoolean("autoPerformance", false),
                    widgetStyles = styles,
                    radialSlots = if (obj.has("radialSlots")) slots else CyberRadialSlots.DEFAULT,
                    radialShape = obj.optString("radialShape", CyberRadialShapes.CIRCLE),
                    radialOpacity = obj.optDouble("radialOpacity", 1.0).toFloat(),
                    radialSize = obj.optDouble("radialSize", 1.0).toFloat(),
                ),
            )
        }
    }
}
