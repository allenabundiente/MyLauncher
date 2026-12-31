package com.example.lynlauncher.cyberglass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.lynlauncher.plugin.LynPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Settings of the optional Cyber Glass add-on. The default is both toggles off. */
val LocalCyberGlass = staticCompositionLocalOf { CyberGlassSettings.DEFAULT }

/** True inside the Dex desktop. Lets the desktop add-on change only desktop surfaces. */
val LocalCyberDesktopScope = staticCompositionLocalOf { false }

/** Wallpaper color picked for the AUTO accent. Null keeps the default lime. */
val LocalCyberAutoAccent = staticCompositionLocalOf<Color?> { null }

/** Wallpaper accent colors and brightness. AUTO takes the dominant color, CONTRAST the opposite hue. */
@Immutable
data class CyberWallpaperAccents(
    val auto: Color?,
    val contrast: Color?,
    /** Mean wallpaper luminance from 0 (black) to 1 (white), or null without a wallpaper. */
    val brightness: Float? = null,
)

/** Wallpaper accent colors for per-widget AUTO and CONTRAST accents. Null when unavailable. */
val LocalCyberWallpaperAccents = staticCompositionLocalOf<CyberWallpaperAccents?> { null }

/** True when the Cyber Glass look applies here: the theme add-on, or the desktop add-on in desktop mode. */
@Composable
fun cyberGlassActive(
    settings: CyberGlassSettings = LocalCyberGlass.current,
    desktopScope: Boolean = LocalCyberDesktopScope.current,
): Boolean = settings.themeOn || (desktopScope && settings.desktopOn)

private fun srgbChannel(v: Float): Float =
    if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)

private fun luminance(c: Color): Float =
    0.2126f * srgbChannel(c.red) + 0.7152f * srgbChannel(c.green) + 0.0722f * srgbChannel(c.blue)

/** WCAG style contrast ratio between two opaque colors. */
fun cyberContrastRatio(a: Color, b: Color): Float {
    val la = luminance(a)
    val lb = luminance(b)
    val hi = max(la, lb)
    val lo = min(la, lb)
    return (hi + 0.05f) / (lo + 0.05f)
}

/**
 * Luminance where black and white text give the same contrast on a fill. Panels brighter than this
 * count as light panels: light base, dark text and darker accents. Darker panels count as dark
 * panels: dark base, light text and lighter accents. One threshold keeps every color consistent.
 */
private const val LIGHT_PANEL_LUMINANCE = 0.179f

/** Moves [color] toward black or white until it has at least [minRatio] contrast on [background]. */
fun cyberEnsureContrast(color: Color, background: Color, minRatio: Float): Color {
    if (cyberContrastRatio(color, background) >= minRatio) return color
    // Dark panels need lighter colors; light panels need darker colors.
    val target = if (luminance(background) > LIGHT_PANEL_LUMINANCE) Color.Black else Color.White
    var t = 0.10f
    while (t <= 1f) {
        val next = lerp(color, target, t)
        if (cyberContrastRatio(next, background) >= minRatio) return next
        t += 0.10f
    }
    return target
}

/** Picks a bright accent with the hue opposite the wallpaper color, so widgets stand out. */
fun cyberContrastAccent(wallpaper: Color?): Color? {
    if (wallpaper == null) return null
    val r = wallpaper.red
    val g = wallpaper.green
    val b = wallpaper.blue
    val hi = max(r, max(g, b))
    val lo = min(r, min(g, b))
    val chroma = hi - lo
    val sat = if (hi <= 0.0001f) 0f else chroma / hi
    if (sat < 0.12f) {
        // Neutral wallpaper: pick a vivid accent by its brightness.
        return if (luminance(wallpaper) > 0.35f) Color(0xFF4D8DFF) else Color(0xFFFF6FB5)
    }
    var hue = when (hi) {
        r -> 60f * (((g - b) / chroma) % 6f)
        g -> 60f * (((b - r) / chroma) + 2f)
        else -> 60f * (((r - g) / chroma) + 4f)
    }
    if (hue < 0f) hue += 360f
    val opposite = (hue + 180f) % 360f
    val h6 = opposite / 60f
    val sector = kotlin.math.floor(h6).toInt()
    val f = h6 - sector
    val v = 0.98f
    val s = 0.78f
    val p = v * (1f - s)
    val q = v * (1f - s * f)
    val t = v * (1f - s * (1f - f))
    return when (sector % 6) {
        0 -> Color(v, t, p)
        1 -> Color(q, v, p)
        2 -> Color(p, v, t)
        3 -> Color(p, q, v)
        4 -> Color(t, p, v)
        else -> Color(v, p, q)
    }
}

/**
 * Builds the Cyber Glass palette from the active palette: one accent color (default lime, or
 * the wallpaper color for AUTO / CONTRAST) with a light and a deep shade of the same hue, the
 * chosen glass panel color and readable text. A contrast guard adapts the accent and the text
 * to dark or light panels, whatever the wallpaper or the picked custom color.
 */
fun cyberPalette(
    base: LynPalette,
    accentId: String,
    desktop: Boolean = false,
    accentOverride: Color? = null,
    glassId: String = CyberGlassColors.DEFAULT,
    wallpaperBrightness: Float? = null,
): LynPalette {
    val panel = CyberGlassColors.panel(glassId, desktop, wallpaperBrightness)
    val panelLight = luminance(panel) > LIGHT_PANEL_LUMINANCE
    // Light panels use a light base too, so chip text on darkened accents stays readable.
    val ink = when {
        panelLight -> Color(0xFFE9EFF7)
        desktop -> Color(0xFF06090E)
        else -> Color(0xFF080B11)
    }
    val rawAccent = CyberAccents.resolvedColor(accentId, accentOverride)
    val accent = cyberEnsureContrast(rawAccent, panel, 3.6f)
    val toward = if (panelLight) Color.Black else Color.White
    val light = cyberEnsureContrast(lerp(accent, toward, 0.34f), panel, 4.5f)
    val deep = lerp(accent, Color.Black, 0.32f)
    val textBase = if (panelLight) Color(0xFF0B1118) else Color(0xFFEAF6F1)
    val text = cyberEnsureContrast(lerp(textBase, accent, 0.06f), panel, 7f)
    // Muted text blends surfaceSecondary toward textOnDark, so keep the secondary readable.
    val secondary = if (panelLight) {
        cyberEnsureContrast(Color(0xFF4A5562), panel, 3.2f)
    } else {
        base.surfaceSecondary
    }
    return base.copy(
        bg = ink,
        surfaceSecondary = secondary,
        surfaceContrast = panel,
        textOnDark = text,
        accentCoral = accent,
        accentAmber = light,
        accentRose = deep,
    )
}
