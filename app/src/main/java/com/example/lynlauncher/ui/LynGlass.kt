package com.example.lynlauncher.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynGyroTilt
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Liquid glass system.
 * Panels blur the wallpaper with Haze, add a light tint, a bright top edge, a soft inner highlight
 * and a soft shadow. On Android 13+ an AGSL shader draws edge refraction and specular shine.
 * Older versions use the plain frosted blur with a gradient top glow.
 */

/** Haze state of the wallpaper behind the shell. Null disables backdrop blur (for example in dialogs). */
val LocalLynHaze = staticCompositionLocalOf<HazeState?> { null }

/** 0 means the panel sits over the wallpaper. Higher values sit inside a glass window that already blurs. */
val LocalLynGlassDepth = staticCompositionLocalOf { 0 }

/** Makes a surface color translucent over the wallpaper. Light surfaces stay more solid for text contrast. */
fun glassFill(color: Color, opacity: Float = 1f, opacityScale: Float = 1f): Color {
    val light = color.luminance() > 0.5f
    val base = if (light) 0.60f else 0.52f
    val scale = opacityScale.coerceIn(0f, 1f)
    val alpha = base * opacity.coerceIn(0.4f, 1f) * scale
    val floor = if (scale >= 0.999f) 0.24f else 0f
    return color.copy(alpha = alpha.coerceIn(floor, 0.96f))
}

/** Solid tinted glass for PERFORMANCE: no blur, still readable on any wallpaper. */
fun solidGlassFill(color: Color, opacity: Float = 1f, opacityScale: Float = 1f): Color {
    val light = color.luminance() > 0.5f
    val base = if (light) 0.92f else 0.88f
    val scale = opacityScale.coerceIn(0f, 1f)
    val alpha = (base + 0.08f * opacity.coerceIn(0.4f, 1f)) * scale
    val floor = if (scale >= 0.999f) 0.86f else 0f
    return color.copy(alpha = alpha.coerceIn(floor, 1f))
}

/** Thin border color that fits the panel brightness. The bright top edge comes from the optics layer. */
fun glassBorder(color: Color): Color {
    val light = color.luminance() > 0.5f
    return if (light) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)
}

/** Haze style from the geometry sliders: blur strength, light tint and glass opacity. */
private fun hazeStyle(
    fill: Color,
    geometry: LynGeometry,
    opacityScale: Float = 1f,
    blurScale: Float = 1f,
): HazeStyle {
    val blur = geometry.glassBlur.coerceIn(0f, 1f)
    val tint = geometry.glassTint.coerceIn(0f, 1f)
    val body = glassFill(fill, geometry.glassOpacity, opacityScale)
    val lightTint = Color.White.copy(alpha = 0.04f + 0.22f * tint)
    return HazeStyle(
        backgroundColor = Color.Transparent,
        tints = listOf(HazeTint(lightTint), HazeTint(body)),
        blurRadius = (blur * 36f * blurScale.coerceIn(0f, 1f)).dp,
        noiseFactor = 0.04f,
        fallbackTint = HazeTint(body),
    )
}

/** Frosted glass panel: soft shadow, Haze blur, liquid optics and a thin border. */
@Composable
fun Modifier.glass(
    fill: Color,
    shape: Shape,
    elevation: Dp = 12.dp,
    blur: Boolean = true,
    opacityScale: Float = 1f,
    blurScale: Float = 1f,
    showBorder: Boolean = true,
    borderOpacity: Float = 1f,
): Modifier {
    val geometry = LocalLynGeometry.current
    val effects = LocalLynEffects.current
    val hazeState = LocalLynHaze.current
    val depth = LocalLynGlassDepth.current
    val elev = elevation * geometry.shadowScale.coerceIn(0f, 2f)
    val borderWidth = geometry.borderWidthDp.coerceIn(0f, 3f).dp
    var result = this
    if (elev > 0.dp && effects.softShadows) {
        result = result.shadow(
            elevation = elev,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.42f),
            spotColor = Color.Black.copy(alpha = 0.52f),
        )
    }
    result = result.clip(shape)
    // IDGAF top-level panels blur the live wallpaper with Haze. QUALITY and PERFORMANCE use a fill:
    // QUALITY sits over one cached blurred wallpaper, PERFORMANCE uses solid tinted glass.
    if (effects.liveBlur && blur && blurScale.coerceIn(0f, 1f) > 0.001f && hazeState != null && depth == 0) {
        result = result.hazeChild(state = hazeState, style = hazeStyle(fill, geometry, opacityScale, blurScale))
    } else {
        val body = if (effects.performance) {
            solidGlassFill(fill, geometry.glassOpacity, opacityScale)
        } else {
            glassFill(fill, geometry.glassOpacity, opacityScale)
        }
        result = result.background(body)
    }
    result = result.glassOptics(shape, refraction = effects.refraction)
    val borderAlpha = borderOpacity.coerceIn(0f, 1f)
    if (showBorder && borderWidth > 0.dp && borderAlpha > 0f) {
        val edge = glassBorder(fill)
        result = result.border(borderWidth, edge.copy(alpha = edge.alpha * borderAlpha), shape)
    }
    return result
}

/**
 * Edge refraction, bright top edge, inner highlight and gyro specular shine.
 * IDGAF uses AGSL on Android 13+ and a moving radial highlight on older phones.
 * QUALITY gets the soft top edge only. PERFORMANCE draws no shine.
 */
@Composable
private fun Modifier.glassOptics(shape: Shape, refraction: Boolean): Modifier {
    val effects = LocalLynEffects.current
    if (effects.performance) return this
    val geometry = LocalLynGeometry.current
    val density = LocalDensity.current
    val tilt = LocalLynGyroTilt.current
    val tint = geometry.glassTint.coerceIn(0f, 1f)
    val api33 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val shader = remember(api33, refraction) {
        if (api33 && refraction) runCatching { RuntimeShader(GLASS_AGSL) }.getOrNull() else null
    }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
    if (shader != null && brush != null && refraction) {
        val shine = 0.55f + 0.75f * tint
        val rim = 0.60f + 0.40f * tint
        return drawBehind {
            val radius = shape.radiusPx(size, density)
            val t = tilt.value
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("radius", radius)
            shader.setFloatUniform("shine", shine)
            shader.setFloatUniform("rim", rim)
            shader.setFloatUniform("highlight", 1f, 1f, 1f)
            shader.setFloatUniform("tilt", t.x, t.y)
            drawRect(brush = brush)
        }
    }
    return drawWithCache {
        val topAlpha = 0.10f + 0.16f * tint
        val glow = Brush.verticalGradient(
            0f to Color.White.copy(alpha = topAlpha),
            0.18f to Color.White.copy(alpha = topAlpha * 0.30f),
            0.45f to Color.Transparent,
            1f to Color.Transparent,
        )
        onDrawBehind {
            drawRect(brush = glow)
            if (refraction) {
                // Older phones: moving specular highlight driven by the gyroscope.
                val t = tilt.value
                val cx = size.width * (0.32f + 0.22f * t.x)
                val cy = size.height * (0.26f + 0.16f * t.y)
                val radius = size.minDimension * 0.55f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

private fun Shape.radiusPx(size: Size, density: Density): Float {
    if (this !is RoundedCornerShape) return 0f
    return with(density) {
        maxOf(
            topStart.toPx(size, this),
            topEnd.toPx(size, this),
            bottomStart.toPx(size, this),
            bottomEnd.toPx(size, this),
        )
    }
}

/**
 * AGSL liquid glass overlay. It works in panel-local coordinates.
 * - rounded box edge distance drives the refraction rim and bright top edge
 * - a diagonal band gives the specular shine
 * - the top-left area gets a soft body glow
 * The output alpha is premultiplied, so the panel stays readable on any wallpaper.
 */
private const val GLASS_AGSL = """
uniform float2 size;
uniform float radius;
uniform float shine;
uniform float rim;
uniform float3 highlight;
uniform float2 tilt;

float roundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float r = clamp(radius, 0.0, min(halfSize.x, halfSize.y));
    float d = roundedBox(p, halfSize, r);
    float edge = max(-d, 0.0);
    float shortSide = max(1.0, min(halfSize.x, halfSize.y) * 2.0);
    float yNorm = clamp((p.y + halfSize.y) / max(size.y, 1.0), 0.0, 1.0);
    float xNorm = clamp(coord.x / max(size.x, 1.0), 0.0, 1.0);
    float topness = 1.0 - yNorm;
    float rimW = max(2.0, shortSide * 0.045);
    float rimBand = exp(-edge / rimW);
    float topLine = exp(-edge / max(1.2, rimW * 0.20)) * smoothstep(0.20, 1.0, topness) * 0.60;
    float inner = exp(-abs(edge - rimW * 1.15) / max(1.2, rimW * 0.22)) * smoothstep(0.10, 0.95, topness) * 0.14;
    float3 prism = mix(float3(0.78, 0.90, 1.0), float3(1.0, 0.88, 0.78), yNorm);
    float rimA = rimBand * (0.04 + 0.16 * topness) * rim;
    float diag = (xNorm + tilt.x * 0.30) * 0.85 + (yNorm + tilt.y * 0.20) * 0.60 - 0.40;
    float band = exp(-diag * diag * 36.0);
    float shineA = band * smoothstep(0.0, rimW * 1.6, edge) * 0.12 * shine;
    float glow = topness * (1.0 - xNorm * 0.55) * 0.05 * shine;
    float2 tiltPos = float2(0.34 + tilt.x * 0.28, 0.26 + tilt.y * 0.22);
    float2 tiltVec = float2(xNorm, yNorm) - tiltPos;
    float spec = exp(-dot(tiltVec, tiltVec) * 26.0) * 0.20 * shine;
    float3 acc = highlight * topLine
        + highlight * inner
        + prism * rimA
        + highlight * shineA
        + highlight * glow
        + highlight * spec;
    float alpha = clamp(topLine + inner + rimA + shineA + glow + spec, 0.0, 0.85);
    return half4(acc.r, acc.g, acc.b, alpha);
}
"""
