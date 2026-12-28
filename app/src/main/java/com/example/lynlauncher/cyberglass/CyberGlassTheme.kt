package com.example.lynlauncher.cyberglass

import androidx.compose.runtime.Composable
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

/** Lightens [color] toward white until it has at least [minRatio] contrast on [background]. */
fun cyberEnsureContrast(color: Color, background: Color, minRatio: Float): Color {
    if (cyberContrastRatio(color, background) >= minRatio) return color
    var t = 0.12f
    while (t <= 1f) {
        val next = lerp(color, Color.White, t)
        if (cyberContrastRatio(next, background) >= minRatio) return next
        t += 0.12f
    }
    return Color.White
}

/**
 * Builds the Cyber Glass palette from the active palette: one accent color (default lime, or
 * the wallpaper color for AUTO) with a light and a deep shade of the same hue, deep ink surfaces
 * and light text. A contrast guard lightens the accent and the text until they stay readable on
 * the deep ink panel, whatever the wallpaper or the picked color.
 */
fun cyberPalette(
    base: LynPalette,
    accentId: String,
    desktop: Boolean = false,
    accentOverride: Color? = null,
): LynPalette {
    val ink = if (desktop) Color(0xFF06090E) else Color(0xFF080B11)
    val panel = if (desktop) Color(0xFF0D141C) else Color(0xFF101922)
    val rawAccent = accentOverride ?: CyberAccents.color(accentId)
    val accent = cyberEnsureContrast(rawAccent, panel, 3.6f)
    val light = cyberEnsureContrast(lerp(accent, Color.White, 0.34f), panel, 4.5f)
    val deep = lerp(accent, Color.Black, 0.32f)
    val text = cyberEnsureContrast(lerp(Color(0xFFEAF6F1), accent, 0.06f), panel, 7f)
    return base.copy(
        bg = ink,
        surfaceContrast = panel,
        textOnDark = text,
        accentCoral = accent,
        accentAmber = light,
        accentRose = deep,
    )
}
