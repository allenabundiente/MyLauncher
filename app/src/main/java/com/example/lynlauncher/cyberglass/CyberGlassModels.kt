package com.example.lynlauncher.cyberglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.lynlauncher.plugin.ThemeProfiles
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Accent choices for the Cyber Glass add-on. One accent per theme; the default is lime. */
object CyberAccents {
    const val LIME = "lime"
    const val CYAN = "cyan"
    const val MAGENTA = "magenta"
    const val AMBER = "amber"
    const val VIOLET = "violet"
    const val ICE = "ice"
    const val RED = "red"
    const val ORANGE = "orange"
    const val YELLOW = "yellow"
    const val GREEN = "green"
    const val BLUE = "blue"
    const val PINK = "pink"
    const val WHITE = "white"
    /** Takes the hue opposite the wallpaper color, so widgets stand out from the wallpaper. */
    const val CONTRAST = "contrast"
    /** Takes the accent from the wallpaper color. Resolved where the wallpaper is known. */
    const val AUTO = "auto"
    const val CUSTOM_PREFIX = "custom:"
    const val DEFAULT_CUSTOM = "#FF3D8B"
    const val MAX_LENGTH = 16
    private val CUSTOM_HEX = Regex("^#[0-9A-Fa-f]{6}$")

    val ALL: List<String> = listOf(
        LIME, CYAN, MAGENTA, AMBER, VIOLET, ICE,
        RED, ORANGE, YELLOW, GREEN, BLUE, PINK, WHITE,
    )
    /** Global accent choices, with CONTRAST, AUTO and custom colors. Per-widget styles use [ALL]. */
    val GLOBAL: List<String> = ALL + listOf(CONTRAST, AUTO)

    /** Uppercase #RRGGBB hex for a custom accent id, or null when it is not a custom accent. */
    fun customHex(id: String?): String? {
        val value = id?.trim().orEmpty()
        if (!value.lowercase().startsWith(CUSTOM_PREFIX)) return null
        val hex = value.substring(CUSTOM_PREFIX.length)
        if (!CUSTOM_HEX.matches(hex)) return null
        return hex.uppercase()
    }

    /** True when [id] is a custom accent color. */
    fun isCustom(id: String?): Boolean = customHex(id) != null

    /** Saved id for a custom accent color. Bad input falls back to [DEFAULT_CUSTOM]. */
    fun custom(rawHex: String?): String {
        val hex = rawHex?.trim().orEmpty()
        val clean = if (CUSTOM_HEX.matches(hex)) hex.uppercase() else DEFAULT_CUSTOM
        return CUSTOM_PREFIX + clean
    }

    /** Saved custom accent id from red, green and blue channels, each clamped to 0-255. */
    fun customFromChannels(red: Int, green: Int, blue: Int): String =
        custom(
            ThemeProfiles.hex(
                Color(red.coerceIn(0, 255), green.coerceIn(0, 255), blue.coerceIn(0, 255)),
            ),
        )

    /** Red, green and blue channels (0-255) of a custom accent id, or null for a preset. */
    fun customChannels(id: String?): Triple<Int, Int, Int>? {
        val color = customHex(id)?.let { ThemeProfiles.parseColor(it) } ?: return null
        return Triple(
            (color.red * 255f).roundToInt().coerceIn(0, 255),
            (color.green * 255f).roundToInt().coerceIn(0, 255),
            (color.blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        if (value in GLOBAL) return value
        if (value.length <= MAX_LENGTH) {
            customHex(value)?.let { return CUSTOM_PREFIX + it }
        }
        return LIME
    }

    fun label(id: String): String {
        val clean = clean(id)
        return when {
            clean == AUTO -> "AUTO"
            clean == CONTRAST -> "CONTRAST"
            isCustom(clean) -> "CUSTOM"
            else -> clean.uppercase()
        }
    }

    /** The single accent color of the theme. AUTO and CONTRAST resolve elsewhere; fallback is lime. */
    fun color(id: String): Color {
        val clean = clean(id)
        if (isCustom(clean)) {
            return ThemeProfiles.parseColor(customHex(clean)) ?: Color(0xFFB6FF3B)
        }
        return when (clean) {
            CYAN -> Color(0xFF39E6FF)
            MAGENTA -> Color(0xFFFF4CD8)
            AMBER -> Color(0xFFFFC24D)
            VIOLET -> Color(0xFFAE8CFF)
            ICE -> Color(0xFFD4F3FF)
            RED -> Color(0xFFFF5252)
            ORANGE -> Color(0xFFFF8A3D)
            YELLOW -> Color(0xFFFFE45C)
            GREEN -> Color(0xFF4DF08A)
            BLUE -> Color(0xFF4D8DFF)
            PINK -> Color(0xFFFF6FB5)
            WHITE -> Color(0xFFFFFFFF)
            else -> Color(0xFFB6FF3B)
        }
    }

    /** Accent color for [id], with wallpaper-based colors for AUTO and CONTRAST. */
    fun resolvedColor(id: String, override: Color? = null, contrast: Color? = null): Color {
        return when (val clean = clean(id)) {
            AUTO -> override ?: color(LIME)
            CONTRAST -> contrast ?: override ?: color(LIME)
            else -> color(clean)
        }
    }
}

/** Glass base color choices for the Cyber Glass add-on. Presets range from deep ink to bright frost. */
object CyberGlassColors {
    const val DEFAULT = "default"
    /** Picks a dark panel for a bright wallpaper and a light panel for a dark wallpaper. */
    const val CONTRAST = "contrast"
    /** Wallpaper luminance where the dark and light panels give the same contrast. */
    const val CONTRAST_LUMINANCE = 0.179f
    const val INK = "ink"
    const val NAVY = "navy"
    const val PLUM = "plum"
    const val FOREST = "forest"
    const val EMBER = "ember"
    const val SLATE = "slate"
    const val FROST = "frost"
    const val CUSTOM_PREFIX = "custom:"
    const val DEFAULT_CUSTOM = "#1C2A3A"
    const val MAX_LENGTH = 16
    private val CUSTOM_HEX = Regex("^#[0-9A-Fa-f]{6}$")

    val ALL: List<String> = listOf(DEFAULT, CONTRAST, INK, NAVY, PLUM, FOREST, EMBER, SLATE, FROST)

    /** Uppercase #RRGGBB hex for a custom glass id, or null when it is not a custom glass color. */
    fun customHex(id: String?): String? {
        val value = id?.trim().orEmpty()
        if (!value.lowercase().startsWith(CUSTOM_PREFIX)) return null
        val hex = value.substring(CUSTOM_PREFIX.length)
        if (!CUSTOM_HEX.matches(hex)) return null
        return hex.uppercase()
    }

    /** True when [id] is a custom glass color. */
    fun isCustom(id: String?): Boolean = customHex(id) != null

    /** Saved id for a custom glass color. Bad input falls back to [DEFAULT_CUSTOM]. */
    fun custom(rawHex: String?): String {
        val hex = rawHex?.trim().orEmpty()
        val clean = if (CUSTOM_HEX.matches(hex)) hex.uppercase() else DEFAULT_CUSTOM
        return CUSTOM_PREFIX + clean
    }

    /** Saved custom glass id from red, green and blue channels, each clamped to 0-255. */
    fun customFromChannels(red: Int, green: Int, blue: Int): String =
        custom(
            ThemeProfiles.hex(
                Color(red.coerceIn(0, 255), green.coerceIn(0, 255), blue.coerceIn(0, 255)),
            ),
        )

    /** Red, green and blue channels (0-255) of a custom glass id, or null for a preset. */
    fun customChannels(id: String?): Triple<Int, Int, Int>? {
        val color = customHex(id)?.let { ThemeProfiles.parseColor(it) } ?: return null
        return Triple(
            (color.red * 255f).roundToInt().coerceIn(0, 255),
            (color.green * 255f).roundToInt().coerceIn(0, 255),
            (color.blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        if (value in ALL) return value
        if (value.length <= MAX_LENGTH) {
            customHex(value)?.let { return CUSTOM_PREFIX + it }
        }
        return DEFAULT
    }

    fun label(id: String): String = when (clean(id)) {
        DEFAULT -> "DEEP"
        CONTRAST -> "CONTRAST"
        INK -> "INK"
        NAVY -> "NAVY"
        PLUM -> "PLUM"
        FOREST -> "FOREST"
        EMBER -> "EMBER"
        SLATE -> "SLATE"
        FROST -> "FROST"
        else -> "CUSTOM"
    }

    /**
     * Panel color for the glass choice. DEFAULT keeps the original deep ink panels.
     * CONTRAST picks a dark panel for a bright wallpaper and a light panel for a dark one.
     */
    fun panel(id: String, desktop: Boolean = false, wallpaperBrightness: Float? = null): Color {
        val clean = clean(id)
        if (clean == CONTRAST) {
            val brightWallpaper = wallpaperBrightness == null || wallpaperBrightness > CONTRAST_LUMINANCE
            return if (brightWallpaper) {
                if (desktop) Color(0xFF0D141C) else Color(0xFF101922)
            } else {
                Color(0xFFDCE8F5)
            }
        }
        if (isCustom(clean)) {
            return ThemeProfiles.parseColor(customHex(clean)) ?: Color(0xFF101922)
        }
        return when (clean) {
            INK -> Color(0xFF05080D)
            NAVY -> Color(0xFF0A1C40)
            PLUM -> Color(0xFF281034)
            FOREST -> Color(0xFF08261B)
            EMBER -> Color(0xFF2F1508)
            SLATE -> Color(0xFF33404F)
            FROST -> Color(0xFFDCE8F5)
            else -> if (desktop) Color(0xFF0D141C) else Color(0xFF101922)
        }
    }

    fun color(id: String): Color = panel(id, desktop = false)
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
            accent = raw.accent.trim().lowercase().let { value ->
                when {
                    value == DEFAULT || value in CyberAccents.GLOBAL -> value
                    CyberAccents.isCustom(value) -> CyberAccents.clean(value)
                    else -> DEFAULT
                }
            },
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
    /** Glass base color id. See [CyberGlassColors]. */
    val glassColor: String = CyberGlassColors.DEFAULT,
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
    fun surfaceFor(
        widgetId: String? = null,
        autoAccent: Color? = null,
        desktop: Boolean = false,
        contrastAccent: Color? = null,
        wallpaperBrightness: Float? = null,
    ): CyberSurfaceStyle {
        val own = widgetId?.let { widgetStyles[it] } ?: CyberWidgetStyle.NONE
        val accentId = own.accent.takeIf { it != CyberWidgetStyle.DEFAULT } ?: accent
        val cornerId = own.corner.takeIf { it != CyberWidgetStyle.DEFAULT } ?: corner
        val borderId = own.border.takeIf { it != CyberWidgetStyle.DEFAULT } ?: border
        val rawAccent = CyberAccents.resolvedColor(accentId, autoAccent, contrastAccent)
        val panel = CyberGlassColors.panel(glassColor, desktop, wallpaperBrightness)
        return CyberSurfaceStyle(
            accent = cyberEnsureContrast(rawAccent, panel, 3.6f),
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
                glassColor = CyberGlassColors.clean(raw.glassColor),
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
            obj.put("glassColor", clean.glassColor)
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
                    glassColor = obj.optString("glassColor", CyberGlassColors.DEFAULT),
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
