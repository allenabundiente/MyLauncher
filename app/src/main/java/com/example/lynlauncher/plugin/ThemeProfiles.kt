package com.example.lynlauncher.plugin

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Light, dark or follow system mode for custom palettes. */
object ThemeModes {
    const val DARK = "dark"
    const val LIGHT = "light"
    const val SYSTEM = "system"

    val ALL: List<String> = listOf(DARK, LIGHT, SYSTEM)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: DARK

    fun label(id: String): String = when (clean(id)) {
        LIGHT -> "LIGHT"
        SYSTEM -> "FOLLOW SYSTEM"
        else -> "DARK"
    }
}

/** Warm, neutral and cool tint for background and surfaces. */
object ThemeTones {
    const val WARM = "warm"
    const val NEUTRAL = "neutral"
    const val COOL = "cool"

    val ALL: List<String> = listOf(WARM, NEUTRAL, COOL)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: NEUTRAL

    fun label(id: String): String = clean(id).uppercase()
}

object ThemeColorRole {
    const val PRIMARY = "primary"
    const val SECONDARY = "secondary"
    const val ACCENT = "accent"

    val ALL: List<String> = listOf(PRIMARY, SECONDARY, ACCENT)

    fun label(role: String): String = role.uppercase()

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: PRIMARY
}

/**
 * Overall design style of a theme: surface shape, depth, edges and glow.
 * GLASS keeps the liquid glass look. NEO is neo-skeuomorphism: soft, matte, raised parts.
 * FLAT has even solid surfaces. OUTLINE has clear accent frames with little fill.
 */
object ThemeStyles {
    const val GLASS = "glass"
    const val NEO = "neo"
    const val FLAT = "flat"
    const val OUTLINE = "outline"
    const val HUD = "hud"

    val ALL: List<String> = listOf(GLASS, NEO, FLAT, OUTLINE, HUD)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: GLASS

    fun label(id: String): String = when (clean(id)) {
        NEO -> "NEO"
        FLAT -> "FLAT"
        OUTLINE -> "OUTLINE"
        HUD -> "HUD"
        else -> "GLASS"
    }

    fun hint(id: String): String = when (clean(id)) {
        NEO -> "NEO-SKEUOMORPHISM: SOFT MATTE RAISED CARDS. LIGHT FROM THE TOP LEFT, SHADE AT THE BOTTOM RIGHT. NO BLUR."
        FLAT -> "FLAT: SOLID EVEN CARDS. NO BLUR, SHADOWS OR SHINE."
        OUTLINE -> "OUTLINE: CLEAR ACCENT FRAMES AROUND EACH CARD. ALMOST NO FILL, NO BLUR."
        HUD -> "HUD: HARD-EDGED INK PANELS, THIN ACCENT LINES, CORNER BRACKETS, BARCODES AND OVERSIZED HEADLINE TYPE. NO BLUR OR SHADOW."
        else -> "GLASS: THE LIQUID GLASS LOOK WITH BLUR, EDGES AND GLOW."
    }
}

/** One suggested color combo for the editor. */
@Immutable
data class ThemeCombo(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
)

/** A saved custom palette. Built-in presets stay fixed; edits make a custom copy. */
@Immutable
data class CustomTheme(
    val id: String,
    val name: String,
    val basePreset: String = LynPalettes.PACK,
    val mode: String = ThemeModes.DARK,
    val tone: String = ThemeTones.NEUTRAL,
    val saturation: Float = 0.5f,
    val primary: Color = Color(0xFFE57E57),
    val secondary: Color = Color(0xFFF5BE6B),
    val accent: Color = Color(0xFFEC5E68),
    /** Overall design style. See [ThemeStyles]. */
    val style: String = ThemeStyles.GLASS,
)

/**
 * Theme editor rules: custom palette storage, color math, suggested combos.
 * All values are clamped. Text colors are chosen from the fill luminance for contrast.
 */
object ThemeProfiles {
    const val PREFS_KEY = "custom_themes"
    const val MAX_THEMES = 12
    const val MAX_NAME = 20
    private const val MAX_ID = 32

    private val SAFE_ID = Regex("^[a-z0-9_]{1,32}$")
    private val HEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

    val COMBOS: List<ThemeCombo> = listOf(
        ThemeCombo(
            id = "lyn",
            label = "LYN",
            primary = Color(0xFFE57E57),
            secondary = Color(0xFFF5BE6B),
            accent = Color(0xFFEC5E68),
        ),
        ThemeCombo(
            id = "ocean",
            label = "OCEAN",
            primary = Color(0xFF3D8BFF),
            secondary = Color(0xFF5CE1E6),
            accent = Color(0xFF7A6CFF),
        ),
        ThemeCombo(
            id = "moss",
            label = "MOSS",
            primary = Color(0xFF5FD38A),
            secondary = Color(0xFFD8E86A),
            accent = Color(0xFF3FB8A0),
        ),
        ThemeCombo(
            id = "sunset",
            label = "SUNSET",
            primary = Color(0xFFFF7A3D),
            secondary = Color(0xFFFFC857),
            accent = Color(0xFFFF4D6D),
        ),
        ThemeCombo(
            id = "berry",
            label = "BERRY",
            primary = Color(0xFFC36BFF),
            secondary = Color(0xFFFF7AC8),
            accent = Color(0xFF7C5CFF),
        ),
        ThemeCombo(
            id = "ice",
            label = "ICE",
            primary = Color(0xFF6EC6FF),
            secondary = Color(0xFFC7F0FF),
            accent = Color(0xFF8FA8FF),
        ),
        ThemeCombo(
            id = "gold",
            label = "GOLD",
            primary = Color(0xFFFFB74D),
            secondary = Color(0xFFFFE082),
            accent = Color(0xFFFF8A65),
        ),
        ThemeCombo(
            id = "mono",
            label = "MONO",
            primary = Color(0xFFE8E2D6),
            secondary = Color(0xFFBDB6A8),
            accent = Color(0xFFFFFFFF),
        ),
    )

    fun cleanSelectedId(
        raw: String?,
        themes: List<CustomTheme>,
        fallback: String = LynPalettes.PACK,
    ): String {
        val value = raw?.trim().orEmpty()
        if (themes.any { it.id == value }) return value
        if (value == LynPalettes.PACK || LynPalettes.PRESETS.any { it.id == value }) return value
        return fallback
    }

    fun selectedLabel(id: String, themes: List<CustomTheme>): String {
        themes.firstOrNull { it.id == id }?.let { return it.name }
        LynPalettes.PRESETS.firstOrNull { it.id == id }?.let { return it.label }
        return "PACK"
    }

    fun newId(existing: List<CustomTheme>): String {
        var n = System.currentTimeMillis() % 2_176_782_336L
        var id: String
        do {
            id = "custom_" + n.toString(36)
            n += 1
        } while (existing.any { it.id == id })
        return id.take(MAX_ID)
    }

    fun fromPalette(
        id: String,
        name: String,
        basePreset: String,
        palette: LynPalette,
        style: String = ThemeStyles.GLASS,
    ): CustomTheme = CustomTheme(
        id = id,
        name = sanitizeName(name) ?: "CUSTOM",
        basePreset = LynPalettes.cleanPreset(basePreset),
        mode = ThemeModes.DARK,
        tone = ThemeTones.NEUTRAL,
        saturation = 0.5f,
        primary = palette.accentCoral,
        secondary = palette.accentAmber,
        accent = palette.accentRose,
        style = ThemeStyles.clean(style),
    )

    /** Style of the theme [id]. Custom themes carry their own; built-in presets use their style. */
    fun styleFor(id: String, themes: List<CustomTheme>): String =
        themes.firstOrNull { it.id == id }?.style?.let(ThemeStyles::clean) ?: LynPalettes.styleFor(id)

    fun paletteFor(
        id: String,
        packPalette: LynPalette,
        themes: List<CustomTheme>,
        systemDark: Boolean,
    ): LynPalette {
        themes.firstOrNull { it.id == id }?.let { return resolve(it, systemDark) }
        return LynPalettes.paletteFor(id, packPalette)
    }

    /** Builds a full palette from a custom theme. Text colors are picked for contrast. */
    fun resolve(theme: CustomTheme, systemDark: Boolean): LynPalette {
        val dark = when (theme.mode) {
            ThemeModes.LIGHT -> false
            ThemeModes.SYSTEM -> systemDark
            else -> true
        }
        val tone = toneColor(theme.tone)
        val satFactor = 0.25f + 1.5f * theme.saturation.coerceIn(0f, 1f)
        val primary = adjustSaturation(theme.primary, satFactor)
        val secondary = adjustSaturation(theme.secondary, satFactor)
        val accent = adjustSaturation(theme.accent, satFactor)

        val baseBg = if (dark) Color(0xFF13110F) else Color(0xFFF3EEE4)
        val bg = mix(mix(baseBg, tone, if (dark) 0.10f else 0.14f), primary, if (dark) 0.06f else 0.04f)
        val surfaceContrast = if (dark) {
            mix(mix(bg, Color(0xFF2B2622), 0.65f), primary, 0.04f)
        } else {
            mix(mix(bg, Color.White, 0.78f), primary, 0.03f)
        }
        val surfacePrimary = if (dark) {
            mix(Color(0xFFF2ECDF), tone, 0.10f)
        } else {
            mix(mix(Color.White, bg, 0.10f), tone, 0.05f)
        }
        val surfaceSecondary = if (dark) {
            mix(Color(0xFFA89A87), tone, 0.12f)
        } else {
            mix(Color(0xFF6E665D), tone, 0.08f)
        }
        return LynPalette(
            bg = bg,
            surfacePrimary = surfacePrimary,
            surfaceSecondary = surfaceSecondary,
            surfaceContrast = surfaceContrast,
            textOnLight = bestText(surfacePrimary),
            textOnDark = bestText(surfaceContrast),
            accentCoral = primary,
            accentAmber = secondary,
            accentRose = accent,
        )
    }

    fun sanitizeName(raw: String?): String? =
        raw?.filterNot { it.isISOControl() }?.trim()?.take(MAX_NAME)?.ifEmpty { null }

    private fun toneColor(tone: String): Color = when (ThemeTones.clean(tone)) {
        ThemeTones.WARM -> Color(0.95f, 0.62f, 0.38f)
        ThemeTones.COOL -> Color(0.45f, 0.65f, 0.95f)
        else -> Color(0.74f, 0.70f, 0.64f)
    }

    private fun mix(a: Color, b: Color, t: Float): Color {
        val k = t.coerceIn(0f, 1f)
        return Color(
            red = (a.red + (b.red - a.red) * k).coerceIn(0f, 1f),
            green = (a.green + (b.green - a.green) * k).coerceIn(0f, 1f),
            blue = (a.blue + (b.blue - a.blue) * k).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    private fun adjustSaturation(color: Color, factor: Float): Color {
        val lum = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
        val f = factor.coerceIn(0f, 2f)
        return Color(
            red = (lum + (color.red - lum) * f).coerceIn(0f, 1f),
            green = (lum + (color.green - lum) * f).coerceIn(0f, 1f),
            blue = (lum + (color.blue - lum) * f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    /** Picks dark or light text with the higher contrast ratio on [fill]. */
    private fun bestText(fill: Color): Color {
        val inkDark = Color(0xFF17130F)
        val inkLight = Color(0xFFF4EFE4)
        val fillLum = fill.luminance()
        fun ratio(text: Color): Float {
            val textLum = text.luminance()
            val high = max(textLum, fillLum) + 0.05f
            val low = min(textLum, fillLum) + 0.05f
            return high / low
        }
        return if (ratio(inkDark) >= ratio(inkLight)) inkDark else inkLight
    }

    fun encode(themes: List<CustomTheme>): JSONArray {
        val array = JSONArray()
        themes.take(MAX_THEMES).forEach { theme ->
            if (!SAFE_ID.matches(theme.id)) return@forEach
            val obj = JSONObject()
            obj.put("id", theme.id)
            obj.put("name", sanitizeName(theme.name) ?: "CUSTOM")
            obj.put("basePreset", LynPalettes.cleanPreset(theme.basePreset))
            obj.put("mode", ThemeModes.clean(theme.mode))
            obj.put("tone", ThemeTones.clean(theme.tone))
            obj.put("saturation", theme.saturation.coerceIn(0f, 1f).toDouble())
            obj.put("primary", hex(theme.primary))
            obj.put("secondary", hex(theme.secondary))
            obj.put("accent", hex(theme.accent))
            obj.put("style", ThemeStyles.clean(theme.style))
            array.put(obj)
        }
        return array
    }

    fun decodePrefs(raw: String?): List<CustomTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return decode(array)
    }

    fun decode(array: JSONArray?): List<CustomTheme> {
        if (array == null) return emptyList()
        val result = ArrayList<CustomTheme>(minOf(array.length(), MAX_THEMES))
        val limit = minOf(array.length(), MAX_THEMES)
        for (index in 0 until limit) {
            val obj = array.optJSONObject(index) ?: continue
            val id = obj.optString("id").trim()
            if (!SAFE_ID.matches(id) || result.any { it.id == id }) continue
            val name = sanitizeName(obj.optString("name")) ?: "CUSTOM"
            val basePreset = LynPalettes.cleanPreset(obj.optString("basePreset", LynPalettes.PACK))
            val mode = ThemeModes.clean(obj.optString("mode"))
            val tone = ThemeTones.clean(obj.optString("tone"))
            val rawSat = obj.optDouble("saturation", 0.5)
            val saturation = if (rawSat.isFinite()) rawSat.toFloat().coerceIn(0f, 1f) else 0.5f
            val primary = parseColor(obj.optString("primary")) ?: Color(0xFFE57E57)
            val secondary = parseColor(obj.optString("secondary")) ?: Color(0xFFF5BE6B)
            val accent = parseColor(obj.optString("accent")) ?: Color(0xFFEC5E68)
            val style = ThemeStyles.clean(obj.optString("style"))
            result.add(
                CustomTheme(
                    id = id,
                    name = name,
                    basePreset = basePreset,
                    mode = mode,
                    tone = tone,
                    saturation = saturation,
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    style = style,
                ),
            )
        }
        return result
    }

    /** Text prefix of a shared theme code, so a pasted text is easy to check. */
    const val SHARE_PREFIX = "LYN-THEME:1:"

    /** Shares one theme as a small text block with hex colors. No code runs from it. */
    fun encodeShare(theme: CustomTheme): String {
        val obj = JSONObject()
        obj.put("name", sanitizeName(theme.name) ?: "CUSTOM")
        obj.put("basePreset", LynPalettes.cleanPreset(theme.basePreset))
        obj.put("mode", ThemeModes.clean(theme.mode))
        obj.put("tone", ThemeTones.clean(theme.tone))
        obj.put("saturation", theme.saturation.coerceIn(0f, 1f).toDouble())
        obj.put("primary", hex(theme.primary))
        obj.put("secondary", hex(theme.secondary))
        obj.put("accent", hex(theme.accent))
        obj.put("style", ThemeStyles.clean(theme.style))
        return SHARE_PREFIX + obj.toString()
    }

    /** Reads a shared theme code from pasted text. Returns null for bad or foreign text. */
    fun decodeShare(raw: String?): CustomTheme? {
        val text = raw?.trim().orEmpty()
        val start = text.indexOf(SHARE_PREFIX)
        if (start < 0) return null
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        val body = text.substring(start + SHARE_PREFIX.length, end).trim()
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val name = sanitizeName(obj.optString("name")) ?: "SHARED THEME"
        val basePreset = LynPalettes.cleanPreset(obj.optString("basePreset", LynPalettes.PACK))
        val mode = ThemeModes.clean(obj.optString("mode"))
        val tone = ThemeTones.clean(obj.optString("tone"))
        val rawSat = obj.optDouble("saturation", 0.5)
        val saturation = if (rawSat.isFinite()) rawSat.toFloat().coerceIn(0f, 1f) else 0.5f
        val primary = parseColor(obj.optString("primary")) ?: return null
        val secondary = parseColor(obj.optString("secondary")) ?: Color(0xFFF5BE6B)
        val accent = parseColor(obj.optString("accent")) ?: Color(0xFFEC5E68)
        val style = ThemeStyles.clean(obj.optString("style"))
        return CustomTheme(
            id = "shared",
            name = name,
            basePreset = basePreset,
            mode = mode,
            tone = tone,
            saturation = saturation,
            primary = primary,
            secondary = secondary,
            accent = accent,
            style = style,
        )
    }

    fun hex(color: Color): String =
        String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

    fun parseColor(raw: String?): Color? {
        val value = raw?.trim().orEmpty()
        if (!HEX.matches(value)) return null
        return runCatching { Color(AndroidColor.parseColor(value)) }.getOrNull()
    }
}

/** Per-tab theme choices. A tab can follow the global palette or use its own theme. */
object TabThemes {
    const val FOLLOW = "follow"

    /** Tab ids, in the same order as the dock tabs. */
    val TABS: List<String> = listOf("home", "apps", "media", "sys", "game", "config")

    fun label(tabId: String): String = when (tabId) {
        "apps" -> "APPS"
        "media" -> "MEDIA"
        "sys" -> "SYS"
        "game" -> "GAME"
        "config" -> "CONFIG"
        else -> "HOME"
    }

    /** Returns a valid theme id, or [FOLLOW] when the tab follows the global palette. */
    fun cleanSelection(raw: String?, themes: List<CustomTheme>): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value == FOLLOW) return FOLLOW
        return ThemeProfiles.cleanSelectedId(value, themes, fallback = FOLLOW)
    }

    /** Theme id for one tab. Missing, empty or invalid entries follow the global palette. */
    fun selectedFor(map: Map<String, String>, tabId: String, themes: List<CustomTheme>): String {
        if (tabId !in TABS) return FOLLOW
        return cleanSelection(map[tabId], themes)
    }

    fun labelFor(id: String, themes: List<CustomTheme>): String =
        if (id == FOLLOW) "GLOBAL" else ThemeProfiles.selectedLabel(id, themes)

    /** Drops unknown tabs and invalid theme ids. */
    fun clean(map: Map<String, String>, themes: List<CustomTheme>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        TABS.forEach { tab ->
            val id = cleanSelection(map[tab], themes)
            if (id != FOLLOW) out[tab] = id
        }
        return out
    }

    fun encodePrefs(map: Map<String, String>): String = encodeObject(map).toString()

    fun encodeObject(map: Map<String, String>): JSONObject {
        val obj = JSONObject()
        TABS.forEach { tab -> map[tab]?.let { obj.put(tab, it) } }
        return obj
    }

    fun decodePrefs(raw: String?, themes: List<CustomTheme>): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decodeObject(obj, themes)
    }

    fun decodeObject(obj: JSONObject?, themes: List<CustomTheme>): Map<String, String> {
        if (obj == null) return emptyMap()
        val raw = LinkedHashMap<String, String>()
        TABS.forEach { tab -> if (obj.has(tab)) raw[tab] = obj.optString(tab, "") }
        return clean(raw, themes)
    }
}

/** Per-page HOME themes, keyed by HOME page id. A page without a choice follows the HOME tab theme. */
object HomePageThemes {
    const val FOLLOW = "follow"
    private val PAGE_ID = Regex("^[a-z0-9_]{1,32}$")
    private const val MAX_PAGES = 16

    fun cleanPageId(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf { PAGE_ID.matches(it) }

    /** Returns a valid theme id, or [FOLLOW] when the page follows the HOME tab theme. */
    fun cleanSelection(raw: String?, themes: List<CustomTheme>): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value == FOLLOW) return FOLLOW
        return ThemeProfiles.cleanSelectedId(value, themes, fallback = FOLLOW)
    }

    /** Theme id for one HOME page. Missing or invalid entries follow the HOME tab theme. */
    fun selectedFor(map: Map<String, String>, pageId: String, themes: List<CustomTheme>): String {
        val id = cleanPageId(pageId) ?: return FOLLOW
        return cleanSelection(map[id], themes)
    }

    /** Drops unknown page ids and invalid theme ids. */
    fun clean(map: Map<String, String>, themes: List<CustomTheme>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        map.forEach { (key, value) ->
            if (out.size >= MAX_PAGES) return@forEach
            val page = cleanPageId(key) ?: return@forEach
            val id = cleanSelection(value, themes)
            if (id != FOLLOW) out[page] = id
        }
        return out
    }

    fun encodePrefs(map: Map<String, String>): String = encodeObject(map).toString()

    fun encodeObject(map: Map<String, String>): JSONObject {
        val obj = JSONObject()
        map.entries.take(MAX_PAGES).forEach { (key, value) ->
            val page = cleanPageId(key) ?: return@forEach
            obj.put(page, value)
        }
        return obj
    }

    fun decodePrefs(raw: String?, themes: List<CustomTheme>): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decodeObject(obj, themes)
    }

    fun decodeObject(obj: JSONObject?, themes: List<CustomTheme>): Map<String, String> {
        if (obj == null) return emptyMap()
        val raw = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            raw[key] = obj.optString(key, "")
        }
        return clean(raw, themes)
    }
}
