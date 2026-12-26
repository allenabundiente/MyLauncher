package com.example.lynlauncher.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.lynlauncher.plugin.CardOverride
import com.example.lynlauncher.plugin.LynClean
import com.example.lynlauncher.plugin.LynDesign
import com.example.lynlauncher.plugin.LynEffects
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.ValueClamp

val LocalLynPalette = staticCompositionLocalOf { LynPalette() }

/** Overall design style of the active theme. See [ThemeStyles]. */
val LocalLynThemeStyle = staticCompositionLocalOf { ThemeStyles.GLASS }
val LocalLynGeometry = staticCompositionLocalOf { LynGeometry() }
val LocalLynCardOverrides = staticCompositionLocalOf<Map<String, CardOverride>> { emptyMap() }
val LocalLynDesign = staticCompositionLocalOf { LynDesign() }
val LocalLynClean = staticCompositionLocalOf { LynClean() }
val LocalLynEffects = staticCompositionLocalOf { LynEffects() }
val LocalLynWallpaperColors = staticCompositionLocalOf<List<androidx.compose.ui.graphics.Color>> { emptyList() }

/** Gyroscope tilt from -1 to 1. Read only inside draw or graphicsLayer blocks. */
val LocalLynGyroTilt = staticCompositionLocalOf<State<Offset>> { mutableStateOf(Offset.Zero) }

/**
 * Applies the Lyn palette, geometry, card overrides, design choices and effect flags to Compose.
 * Packs set the base values. CONFIG sliders and presets layer on top.
 */
@Composable
fun LynTheme(
    palette: LynPalette = LynPalette(),
    geometry: LynGeometry = LynGeometry(),
    cardOverrides: Map<String, CardOverride> = emptyMap(),
    design: LynDesign = LynDesign(),
    effects: LynEffects = LynEffects(),
    gyroTilt: State<Offset>? = null,
    style: String = ThemeStyles.GLASS,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(palette) { lynColorScheme(palette) }
    val themeStyle = ThemeStyles.clean(style)
    val fallbackTilt = remember { mutableStateOf(Offset.Zero) }
    val tilt = gyroTilt ?: fallbackTilt
    val clean = remember(design) {
        LynClean(
            hideTitles = design.hideTitles,
            hideSubtitles = design.hideSubtitles,
            hideControllerHelp = design.hideControllerHelp,
            hideStatusLabels = design.hideStatusLabels,
            hideAppNames = design.hideAppNames,
        )
    }
    // TEXT SCALE in CONFIG scales all sp text. Layout sizes in dp do not change.
    val density = LocalDensity.current
    val textScale = ValueClamp.textScale(design.textScale)
    val scaledDensity = remember(density, textScale) {
        Density(density.density, density.fontScale * textScale)
    }
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalLynPalette provides palette,
        LocalLynThemeStyle provides themeStyle,
        LocalLynGeometry provides geometry,
        LocalLynCardOverrides provides cardOverrides,
        LocalLynDesign provides design,
        LocalLynClean provides clean,
        LocalLynEffects provides effects,
        LocalLynGyroTilt provides tilt,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

private fun lynColorScheme(palette: LynPalette) = darkColorScheme(
    primary = palette.accentCoral,
    onPrimary = palette.bg,
    secondary = palette.accentAmber,
    onSecondary = palette.bg,
    tertiary = palette.accentRose,
    onTertiary = palette.bg,
    background = palette.bg,
    onBackground = palette.textOnDark,
    surface = palette.surfaceContrast,
    onSurface = palette.textOnDark,
    surfaceVariant = palette.surfacePrimary,
    onSurfaceVariant = palette.textOnLight,
    outline = palette.surfaceSecondary,
)

/**
 * Swaps the palette, design style and Material colors inside [content].
 * The shell uses this for per-tab themes. Text scale and other locals stay unchanged.
 */
@Composable
fun LynPaletteScope(
    palette: LynPalette,
    style: String = ThemeStyles.GLASS,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(palette) { lynColorScheme(palette) }
    val themeStyle = ThemeStyles.clean(style)
    CompositionLocalProvider(
        LocalLynPalette provides palette,
        LocalLynThemeStyle provides themeStyle,
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
