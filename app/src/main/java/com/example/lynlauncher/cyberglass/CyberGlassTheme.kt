package com.example.lynlauncher.cyberglass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.lynlauncher.plugin.LynPalette

/** Settings of the optional Cyber Glass add-on. The default is both toggles off. */
val LocalCyberGlass = staticCompositionLocalOf { CyberGlassSettings.DEFAULT }

/** True inside the Dex desktop. Lets the desktop add-on change only desktop surfaces. */
val LocalCyberDesktopScope = staticCompositionLocalOf { false }

/** True when the Cyber Glass look applies here: the theme add-on, or the desktop add-on in desktop mode. */
@Composable
fun cyberGlassActive(
    settings: CyberGlassSettings = LocalCyberGlass.current,
    desktopScope: Boolean = LocalCyberDesktopScope.current,
): Boolean = settings.themeOn || (desktopScope && settings.desktopOn)

/**
 * Builds the Cyber Glass palette from the active palette: one accent color (default lime) with
 * a light and a deep shade of the same hue, deep ink surfaces and light text that stays readable
 * on any wallpaper.
 */
fun cyberPalette(base: LynPalette, accentId: String, desktop: Boolean = false): LynPalette {
    val accent = CyberAccents.color(accentId)
    val light = lerp(accent, Color.White, 0.34f)
    val deep = lerp(accent, Color.Black, 0.32f)
    val ink = if (desktop) Color(0xFF06090E) else Color(0xFF080B11)
    val panel = if (desktop) Color(0xFF0D141C) else Color(0xFF101922)
    return base.copy(
        bg = ink,
        surfaceContrast = panel,
        textOnDark = lerp(Color(0xFFEAF6F1), accent, 0.06f),
        accentCoral = accent,
        accentAmber = light,
        accentRose = deep,
    )
}
