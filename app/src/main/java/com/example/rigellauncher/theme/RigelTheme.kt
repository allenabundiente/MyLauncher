package com.example.rigellauncher.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.rigellauncher.plugin.CardOverride
import com.example.rigellauncher.plugin.RigelDesign
import com.example.rigellauncher.plugin.RigelGeometry
import com.example.rigellauncher.plugin.RigelPalette

val LocalRigelPalette = staticCompositionLocalOf { RigelPalette() }
val LocalRigelGeometry = staticCompositionLocalOf { RigelGeometry() }
val LocalRigelCardOverrides = staticCompositionLocalOf<Map<String, CardOverride>> { emptyMap() }
val LocalRigelDesign = staticCompositionLocalOf { RigelDesign() }

/**
 * Applies the Rigel palette, geometry, card overrides and design choices to Compose.
 * Packs set the base values. CONFIG sliders and presets layer on top.
 */
@Composable
fun RigelTheme(
    palette: RigelPalette = RigelPalette(),
    geometry: RigelGeometry = RigelGeometry(),
    cardOverrides: Map<String, CardOverride> = emptyMap(),
    design: RigelDesign = RigelDesign(),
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
    CompositionLocalProvider(
        LocalRigelPalette provides palette,
        LocalRigelGeometry provides geometry,
        LocalRigelCardOverrides provides cardOverrides,
        LocalRigelDesign provides design,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
