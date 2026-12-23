package com.example.rigellauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rigellauncher.theme.LocalRigelGeometry

/**
 * Glass panel helpers.
 * Panels are translucent, so the wallpaper shows through.
 * Opacity, border width and shadow depth come from the theme geometry and CONFIG sliders.
 */

/** Makes a surface color translucent over the wallpaper. Light surfaces stay more solid for text contrast. */
fun glassFill(color: Color, opacity: Float = 1f): Color {
    val light = color.luminance() > 0.5f
    val alpha = (if (light) 0.88f else 0.70f) * opacity.coerceIn(0.4f, 1f)
    return color.copy(alpha = alpha.coerceIn(0.3f, 1f))
}

/** 1dp (or pack width) light border color that fits the panel brightness. */
fun glassBorder(color: Color): Color {
    val light = color.luminance() > 0.5f
    return if (light) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.14f)
}

/** Frosted glass panel: soft shadow, translucent fill and a light border. */
@Composable
fun Modifier.glass(
    fill: Color,
    shape: Shape,
    elevation: Dp = 12.dp,
): Modifier {
    val geometry = LocalRigelGeometry.current
    val elev = elevation * geometry.shadowScale.coerceIn(0f, 2f)
    val borderWidth = geometry.borderWidthDp.coerceIn(0f, 3f).dp
    var result = this
    if (elev > 0.dp) {
        result = result.shadow(
            elevation = elev,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.50f),
            spotColor = Color.Black.copy(alpha = 0.60f),
        )
    }
    result = result
        .clip(shape)
        .background(glassFill(fill, geometry.glassOpacity))
    if (borderWidth > 0.dp) {
        result = result.border(borderWidth, glassBorder(fill), shape)
    }
    return result
}

/** Rounded glass panel with a card radius in dp. */
@Composable
fun Modifier.glassRounded(
    fill: Color,
    radiusDp: Float,
    elevation: Dp = 12.dp,
): Modifier = glass(fill, RoundedCornerShape(radiusDp.dp), elevation)
