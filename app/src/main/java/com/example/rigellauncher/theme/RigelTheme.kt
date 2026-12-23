package com.example.rigellauncher.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import com.example.rigellauncher.plugin.CardOverride
import com.example.rigellauncher.plugin.RigelClean
import com.example.rigellauncher.plugin.RigelDesign
import com.example.rigellauncher.plugin.RigelEffects
import com.example.rigellauncher.plugin.RigelGeometry
import com.example.rigellauncher.plugin.RigelPalette

val LocalRigelPalette = staticCompositionLocalOf { RigelPalette() }
val LocalRigelGeometry = staticCompositionLocalOf { RigelGeometry() }
val LocalRigelCardOverrides = staticCompositionLocalOf<Map<String, CardOverride>> { emptyMap() }
val LocalRigelDesign = staticCompositionLocalOf { RigelDesign() }
val LocalRigelClean = staticCompositionLocalOf { RigelClean() }
val LocalRigelEffects = staticCompositionLocalOf { RigelEffects() }
val LocalRigelWallpaperColors = staticCompositionLocalOf<List<androidx.compose.ui.graphics.Color>> { emptyList() }

/** Gyroscope tilt from -1 to 1. Read only inside draw or graphicsLayer blocks. */
val LocalRigelGyroTilt = staticCompositionLocalOf<State<Offset>> { mutableStateOf(Offset.Zero) }

/**
 * Applies the Rigel palette, geometry, card overrides, design choices and effect flags to Compose.
 * Packs set the base values. CONFIG sliders and presets layer on top.
 */
@Composable
fun RigelTheme(
    palette: RigelPalette = RigelPalette(),
    geometry: RigelGeometry = RigelGeometry(),
    cardOverrides: Map<String, CardOverride> = emptyMap(),
    design: RigelDesign = RigelDesign(),
    effects: RigelEffects = RigelEffects(),
    gyroTilt: State<Offset>? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(palette) {
        darkColorScheme(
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
    }
    val fallbackTilt = remember { mutableStateOf(Offset.Zero) }
    val tilt = gyroTilt ?: fallbackTilt
    val clean = remember(design) {
        RigelClean(
            hideTitles = design.hideTitles,
            hideSubtitles = design.hideSubtitles,
            hideControllerHelp = design.hideControllerHelp,
            hideStatusLabels = design.hideStatusLabels,
            hideAppNames = design.hideAppNames,
        )
    }
    CompositionLocalProvider(
        LocalRigelPalette provides palette,
        LocalRigelGeometry provides geometry,
        LocalRigelCardOverrides provides cardOverrides,
        LocalRigelDesign provides design,
        LocalRigelClean provides clean,
        LocalRigelEffects provides effects,
        LocalRigelGyroTilt provides tilt,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
