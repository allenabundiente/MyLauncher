package com.example.lynlauncher.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynGyroTilt
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynThemeStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import com.example.lynlauncher.cyberglass.LocalCyberAutoAccent
import com.example.lynlauncher.cyberglass.LocalCyberDesktopScope
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.cyberglass.LocalCyberWallpaperAccents
import com.example.lynlauncher.cyberglass.cyberGlassActive
import com.example.lynlauncher.cyberglass.cyberOverlay
import dev.chrisbanes.haze.hazeChild
import kotlin.math.roundToInt

/**
 * Liquid glass system.
 * Panels blur the wallpaper with Haze, add a light tint, a bright top edge, a soft inner highlight
 * and a soft shadow. On Android 13+ an AGSL shader draws edge refraction and specular shine.
 * QUALITY gets a still refraction rim: the AGSL shader on top-level panels where it is available,
 * and a drawn prism rim on older phones and inner panels. Older phones in IDGAF use the plain
 * frosted blur with a gradient top glow and a moving highlight.
 * A theme can also change the whole surface style: NEO raises soft matte parts with a bevel,
 * FLAT uses even solid cards, and OUTLINE uses clear accent frames over almost no fill.
 */

/** Haze state of the wallpaper behind the shell. Null disables backdrop blur (for example in dialogs). */
val LocalLynHaze = staticCompositionLocalOf<HazeState?> { null }

/** 0 means the panel sits over the wallpaper. Higher values sit inside a glass window that already blurs. */
val LocalLynGlassDepth = staticCompositionLocalOf { 0 }

/** Saturated, cache-blurred wallpaper. On Android 13+ each top-level glass panel draws its own slice. */
val LocalLynGlassBackdrop = staticCompositionLocalOf<ImageBitmap?> { null }

/** Dominant wallpaper color, blended with the palette to tint the glass. */
val LocalLynGlassTint = staticCompositionLocalOf<Color?> { null }

/** Faint static noise drawn over glass. The pattern is made once and tiled at about 3% opacity. */
private val NOISE_BRUSH: ShaderBrush by lazy {
    val side = 64
    val pixels = IntArray(side * side)
    val random = java.util.Random(7L)
    for (i in pixels.indices) {
        val v = if (random.nextBoolean()) 255 else 0
        pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    val bitmap = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
    ShaderBrush(BitmapShader(bitmap, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT))
}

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

/**
 * Panel surface. The theme style picks the look:
 * GLASS: soft shadow, Haze blur, liquid optics and a thin border.
 * NEO: soft matte raised card with a top-left light edge and a bottom-right shade edge.
 * FLAT: even solid card with no shadow, blur, shine or border.
 * OUTLINE: clear accent frame over a light fill, with no shadow or blur.
 */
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
    cyberKey: String? = null,
    /** Draw the glass fill, blur and shine. False keeps only the border and frame: a clear card. */
    showFill: Boolean = true,
    /** Optional hologram tint for the base fill only. Content and borders keep their colors. */
    holoTint: Color? = null,
): Modifier {
    val geometry = LocalLynGeometry.current
    val effects = LocalLynEffects.current
    val hazeState = LocalLynHaze.current
    val depth = LocalLynGlassDepth.current
    val backdrop = LocalLynGlassBackdrop.current
    val wallpaperTint = LocalLynGlassTint.current
    val style = ThemeStyles.clean(LocalLynThemeStyle.current)
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val neo = style == ThemeStyles.NEO
    val hud = style == ThemeStyles.HUD
    // HUD panels are hard-edged rectangles even when the caller asks for rounded corners.
    val frameShape = if (hud) RectangleShape else shape
    val elev = elevation * (if (neo) 1.15f else 1f) * geometry.shadowScale.coerceIn(0f, 2f)
    val borderWidth = geometry.borderWidthDp.coerceIn(0f, 3f).dp
    // Cyber Glass add-on: off by default. The theme add-on styles the whole launcher; the
    // desktop add-on styles only surfaces inside desktop mode. Performance mode drops live blur.
    val cyber = LocalCyberGlass.current
    val cyberOn = cyberGlassActive(cyber) ||
        (cyberKey != null && (cyber.themeOn || cyber.desktopOn))
    val cyberStyle = if (cyberOn) {
        val wallpaperAccents = LocalCyberWallpaperAccents.current
        val fallbackAccent = LocalCyberAutoAccent.current
        cyber.surfaceFor(
            widgetId = cyberKey,
            autoAccent = wallpaperAccents?.auto ?: fallbackAccent,
            desktop = LocalCyberDesktopScope.current,
            contrastAccent = wallpaperAccents?.contrast ?: fallbackAccent,
            wallpaperBrightness = wallpaperAccents?.brightness,
        )
    } else {
        null
    }
    val perf = effects.performance || cyberStyle?.performance == true
    val cyberBlur = cyberStyle?.blur ?: 1f
    val scale = (opacityScale * (cyberStyle?.opacity ?: 1f)).coerceIn(0f, 1f)
    // Opacity 0 or a hidden fill draws no base fill, blur, shadow or shine: the card stays clear.
    val drawFill = showFill && scale > 0.001f
    val effBlur = blurScale.coerceIn(0f, 1f) * cyberBlur
    val api33 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val sliceActive = style == ThemeStyles.GLASS && api33 && backdrop != null && depth == 0 &&
        !perf && blur && effBlur > 0.001f && drawFill
    // Screen size is read only when a wallpaper slice is drawn, so other cards skip it.
    var rootWidth = 0f
    var rootHeight = 0f
    if (sliceActive) {
        val density = LocalDensity.current
        val config = LocalConfiguration.current
        rootWidth = with(density) { config.screenWidthDp.dp.toPx() }
        rootHeight = with(density) { config.screenHeightDp.dp.toPx() }
    }
    var result = this
    if (drawFill && style != ThemeStyles.FLAT && style != ThemeStyles.OUTLINE && style != ThemeStyles.HUD &&
        elev > 0.dp && effects.softShadows
    ) {
        result = result.shadow(
            elevation = elev,
            shape = frameShape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (neo) 0.30f else 0.42f),
            spotColor = Color.Black.copy(alpha = if (neo) 0.40f else 0.52f),
        )
    }
    result = result.clip(frameShape)
    if (drawFill && holoTint != null) {
        // Hologram base card: tinted gradient with faint scanlines. Only the base fill is tinted.
        result = result.holoFill(holoTint, scale, details = !perf)
    } else when (style) {
        ThemeStyles.NEO -> {
            if (drawFill) {
                result = result
                    .background(neoFill(fill, geometry.glassOpacity, opacityScale))
                    .neoBevel(frameShape)
            }
        }
        ThemeStyles.FLAT -> if (drawFill) result = result.background(flatFill(fill, opacityScale))
        ThemeStyles.OUTLINE -> if (drawFill) result = result.background(fill.copy(alpha = 0.12f * scale))
        ThemeStyles.HUD -> if (drawFill) result = result.background(flatFill(fill, scale))
        else -> {
            // API 33+ QUALITY: draw the wallpaper slice directly behind this panel, add a tint
            // blended from the wallpaper hue and palette, and faint static noise.
            // IDGAF top-level panels blur the live wallpaper with Haze. SOLID uses a solid tint.
            if (drawFill) {
                if (sliceActive && backdrop != null) {
                    result = result.glassSlice(
                        backdrop = backdrop,
                        fill = fill,
                        wallpaperTint = wallpaperTint,
                        geometry = geometry,
                        opacityScale = scale,
                        rootWidth = rootWidth,
                        rootHeight = rootHeight,
                    )
                } else if (!perf && effects.liveBlur && blur && effBlur > 0.001f && hazeState != null && depth == 0) {
                    result = result.hazeChild(state = hazeState, style = hazeStyle(fill, geometry, scale, effBlur))
                } else {
                    val body = if (perf) {
                        solidGlassFill(fill, geometry.glassOpacity, scale)
                    } else {
                        glassFill(fill, geometry.glassOpacity, scale)
                    }
                    result = result.background(body)
                    if (!perf) result = result.glassNoise()
                }
                result = result.glassOptics(frameShape, refraction = effects.refraction)
            }
        }
    }
    val borderAlpha = borderOpacity.coerceIn(0f, 1f)
    if (style == ThemeStyles.OUTLINE) {
        // A clear accent frame. The width never drops below 1.4dp so the frame stays visible.
        val frame = if (borderWidth > 1.4.dp) borderWidth else 1.4.dp
        if (borderAlpha > 0f) {
            result = result.border(frame, accent.copy(alpha = 0.85f * borderAlpha), frameShape)
        }
    } else if (style == ThemeStyles.HUD) {
        if (showBorder && borderAlpha > 0f && !cyberOn) {
            result = result
                .border(1.dp, accent.copy(alpha = 0.85f * borderAlpha), frameShape)
                .hudFrame(palette, borderAlpha)
        }
    } else if (style == ThemeStyles.GLASS && showBorder && borderWidth > 0.dp && borderAlpha > 0f) {
        // 1 dp rim: bright at the top-left and nearly invisible elsewhere.
        val edge = remember(borderAlpha) {
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.55f * borderAlpha),
                0.28f to Color.White.copy(alpha = 0.12f * borderAlpha),
                1f to Color.White.copy(alpha = 0.03f * borderAlpha),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }
        result = result.border(borderWidth, edge, frameShape)
    }
    // Cyber Glass frame: accent edge, notched or angled corners, brackets and hazard stripes.
    if (cyberStyle != null) {
        result = result.cyberOverlay(
            style = cyberStyle,
            borderEnabled = showBorder,
            softGlow = !perf && effects.softShadows,
        )
    }
    return result
}

/** One panel's wallpaper slice plus its tint and noise. Drawn behind the panel content. */
@Composable
private fun Modifier.glassSlice(
    backdrop: ImageBitmap,
    fill: Color,
    wallpaperTint: Color?,
    geometry: LynGeometry,
    opacityScale: Float,
    rootWidth: Float,
    rootHeight: Float,
): Modifier {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // Tint: 25-40% with a hue taken from the wallpaper and blended with the palette fill.
    val tint = if (wallpaperTint != null) blendColors(fill, wallpaperTint, 0.42f) else fill
    val tintAlpha = ((0.25f + 0.15f * geometry.glassTint.coerceIn(0f, 1f)) *
        geometry.glassOpacity.coerceIn(0.4f, 1f) * opacityScale.coerceIn(0f, 1f)).coerceIn(0f, 0.50f)
    return this
        .onGloballyPositioned { coords ->
            val next = coords.boundsInRoot()
            if (next != bounds) bounds = next
        }
        .drawBehind {
            val imgW = backdrop.width
            val imgH = backdrop.height
            if (imgW <= 0 || imgH <= 0 || size.width <= 1f || size.height <= 1f) return@drawBehind
            // The wallpaper is drawn with ContentScale.Crop. Map the panel root bounds to its pixels.
            val screenW = rootWidth.coerceAtLeast(1f)
            val screenH = rootHeight.coerceAtLeast(1f)
            val cover = maxOf(screenW / imgW, screenH / imgH)
            val originX = (screenW - imgW * cover) / 2f
            val originY = (screenH - imgH * cover) / 2f
            val b = bounds
            val srcLeft = ((b.left - originX) / cover).coerceIn(0f, (imgW - 1).toFloat())
            val srcTop = ((b.top - originY) / cover).coerceIn(0f, (imgH - 1).toFloat())
            val srcW = (b.width / cover).coerceIn(1f, imgW - srcLeft)
            val srcH = (b.height / cover).coerceIn(1f, imgH - srcTop)
            drawImage(
                image = backdrop,
                srcOffset = IntOffset(srcLeft.roundToInt(), srcTop.roundToInt()),
                srcSize = IntSize(srcW.roundToInt().coerceAtLeast(1), srcH.roundToInt().coerceAtLeast(1)),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.Low,
            )
            if (tintAlpha > 0f) drawRect(color = tint.copy(alpha = tintAlpha))
            drawRect(brush = NOISE_BRUSH, alpha = 0.03f)
        }
}

private fun Modifier.glassNoise(): Modifier = drawBehind {
    drawRect(brush = NOISE_BRUSH, alpha = 0.03f)
}

private fun blendColors(base: Color, tint: Color, amount: Float): Color {
    val a = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red + (tint.red - base.red) * a,
        green = base.green + (tint.green - base.green) * a,
        blue = base.blue + (tint.blue - base.blue) * a,
        alpha = 1f,
    )
}

/**
 * Hologram base fill: tinted gradient, top sheen and faint scanlines. Draws behind content only.
 * Scanlines use one repeating shader, so each card needs one draw call for all lines. Performance
 * mode keeps the tint wash and drops the sheen and scanlines.
 */
private fun Modifier.holoFill(tint: Color, scale: Float, details: Boolean = true): Modifier = drawWithCache {
    val s = scale.coerceIn(0f, 1f)
    val wash = Brush.verticalGradient(
        0f to tint.copy(alpha = 0.58f * s),
        0.45f to tint.copy(alpha = 0.30f * s),
        1f to tint.copy(alpha = 0.44f * s),
    )
    val sheen = if (details) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.14f * s),
            0.40f to Color.Transparent,
        )
    } else {
        null
    }
    val scanBrush = if (details) {
        val scanColor = Color.White.copy(alpha = 0.05f * s)
        val scanStep = 5.dp.toPx().coerceAtLeast(2f)
        val scanHeight = 1.dp.toPx().coerceAtLeast(1f)
        val ratio = (scanHeight / scanStep).coerceIn(0.05f, 0.8f)
        val shader = android.graphics.LinearGradient(
            0f,
            0f,
            0f,
            scanStep,
            intArrayOf(scanColor.toArgb(), scanColor.toArgb(), scanColor.copy(alpha = 0f).toArgb(), scanColor.copy(alpha = 0f).toArgb()),
            floatArrayOf(0f, ratio, ratio + 0.0001f, 1f),
            android.graphics.Shader.TileMode.REPEAT,
        )
        ShaderBrush(shader)
    } else {
        null
    }
    onDrawBehind {
        drawRect(brush = wash)
        if (sheen != null) drawRect(brush = sheen)
        if (scanBrush != null && size.height > 1f && size.width > 1f) drawRect(brush = scanBrush)
    }
}

/** NEO fill: a soft matte surface lifted a little toward white for a raised look. */
private fun neoFill(color: Color, opacity: Float, opacityScale: Float): Color {
    val light = color.luminance() > 0.5f
    val lift = if (light) 0f else 0.08f
    val raised = Color(
        red = color.red + (1f - color.red) * lift,
        green = color.green + (1f - color.green) * lift,
        blue = color.blue + (1f - color.blue) * lift,
        alpha = 1f,
    )
    val scale = opacityScale.coerceIn(0f, 1f)
    val alpha = (if (light) 0.97f else 0.95f) * opacity.coerceIn(0.4f, 1f) * scale
    return raised.copy(alpha = alpha.coerceIn(if (scale >= 0.999f) 0.80f else 0f, 1f))
}

/** FLAT fill: an even solid card, readable on any wallpaper. */
private fun flatFill(color: Color, opacityScale: Float): Color {
    val scale = opacityScale.coerceIn(0f, 1f)
    val base = if (color.luminance() > 0.5f) 0.94f else 0.92f
    return color.copy(alpha = (base * scale).coerceIn(if (scale >= 0.999f) 0.78f else 0f, 1f))
}

/** Raised bevel for NEO: light comes from the top left, shade falls to the bottom right. */
private fun Modifier.neoBevel(shape: Shape): Modifier = drawWithCache {
    val radius = shape.radiusPx(size, this)
    val stroke = 1.6.dp.toPx()
    val inset = stroke / 2f + 0.5.dp.toPx()
    val width = (size.width - inset * 2f).coerceAtLeast(0f)
    val height = (size.height - inset * 2f).coerceAtLeast(0f)
    val corner = CornerRadius((radius - inset).coerceAtLeast(0f))
    val topLight = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.66f),
            Color.White.copy(alpha = 0.10f),
            Color.Transparent,
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    val bottomShade = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.Black.copy(alpha = 0.12f),
            Color.Black.copy(alpha = 0.40f),
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    val innerGlow = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.16f),
        0.38f to Color.Transparent,
        1f to Color.Transparent,
    )
    onDrawBehind {
        drawRect(brush = innerGlow)
        if (width > 0f && height > 0f && size.width > 1f && size.height > 1f) {
            drawRoundRect(
                brush = topLight,
                topLeft = Offset(inset, inset),
                size = Size(width, height),
                cornerRadius = corner,
                style = Stroke(stroke * 1.3f),
            )
            drawRoundRect(
                brush = bottomShade,
                topLeft = Offset(inset, inset),
                size = Size(width, height),
                cornerRadius = corner,
                style = Stroke(stroke),
            )
        }
    }
}

/**
 * Edge refraction, bright top edge, inner highlight and gyro specular shine.
 * IDGAF uses the AGSL shader on Android 13+ and a moving radial highlight on older phones.
 * LIQUID uses the same shader with still values on top-level panels (depth 0) on Android 13+.
 * Inner panels and older phones in LIQUID get a drawn prism rim instead, so many cards stay fast.
 * FROSTED gets the soft top highlight without the liquid rim. SOLID draws no shine.
 */
@Composable
private fun Modifier.glassOptics(shape: Shape, refraction: Boolean): Modifier {
    val effects = LocalLynEffects.current
    if (effects.performance) return this
    val geometry = LocalLynGeometry.current
    val density = LocalDensity.current
    val tilt = LocalLynGyroTilt.current
    val depth = LocalLynGlassDepth.current
    val tint = geometry.glassTint.coerceIn(0f, 1f)
    val api33 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val liquid = effects.liquidRefraction
    // QUALITY: still liquid refraction shader only on top-level glass panels.
    val stillShader = liquid && !refraction && api33 && depth == 0
    val shader = remember(api33, refraction, stillShader) {
        if (api33 && (refraction || stillShader)) {
            runCatching { RuntimeShader(GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
    if (shader != null && brush != null && (refraction || stillShader)) {
        val shine = 0.55f + 0.75f * tint
        val rim = 0.60f + 0.40f * tint
        // Edge refraction stays in the outer 12-20 dp.
        val bandWidth = with(density) { 16.dp.toPx() }
            .coerceIn(with(density) { 12.dp.toPx() }, with(density) { 20.dp.toPx() })
        return drawBehind {
            val radius = shape.radiusPx(size, density)
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("radius", radius)
            shader.setFloatUniform("bandWidth", bandWidth)
            shader.setFloatUniform("highlight", 1f, 1f, 1f)
            if (stillShader) {
                // Still liquid glass: no gyro, softer shine and rim than IDGAF.
                shader.setFloatUniform("shine", shine * 0.85f)
                shader.setFloatUniform("rim", rim * 0.92f)
                shader.setFloatUniform("tilt", 0f, 0f)
            } else {
                val t = tilt.value
                shader.setFloatUniform("shine", shine)
                shader.setFloatUniform("rim", rim)
                shader.setFloatUniform("tilt", t.x, t.y)
            }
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
        // The still liquid rim brushes are built once per size change, not per frame.
        val rim = if (liquid) buildLiquidRim(shape, tint, size, this) else null
        onDrawBehind {
            drawRect(brush = glow)
            if (rim != null) drawLiquidRim(rim)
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

/** Precomputed brushes and bounds for the still liquid glass rim. */
private class LiquidRim(
    val prism: Brush,
    val topGlow: Brush,
    val sheen: Brush,
    val topLeft: Offset,
    val rimSize: Size,
    val corner: CornerRadius,
    val rimWidth: Float,
    val innerTopLeft: Offset,
    val innerSize: Size,
    val innerCorner: CornerRadius,
    val innerStroke: Float,
    val sheenCorner: CornerRadius,
)

/**
 * Still liquid glass rim for QUALITY on older phones and inner panels:
 * a cool-to-warm prism edge, a bright top edge and a soft diagonal sheen.
 * It costs a few rounded rect strokes and needs no shader.
 */
private fun buildLiquidRim(shape: Shape, tint: Float, size: Size, density: Density): LiquidRim? {
    if (size.width <= 1f || size.height <= 1f) return null
    return with(density) {
        val radius = shape.radiusPx(size, this)
        val rimWidth = (1.8f + 1.4f * tint).dp.toPx()
        val outset = 0.5.dp.toPx() + rimWidth / 2f
        val innerSize = Size(
            (size.width - outset * 2f).coerceAtLeast(0f),
            (size.height - outset * 2f).coerceAtLeast(0f),
        )
        if (innerSize.width <= 0f || innerSize.height <= 0f) return null
        val topLeft = Offset(outset, outset)
        // Prism rim: cool light enters at the top-left, warm light leaves at the bottom-right.
        val prism = Brush.linearGradient(
            colors = listOf(
                Color(0.78f, 0.92f, 1f, 0.46f + 0.22f * tint),
                Color(1f, 1f, 1f, 0.20f + 0.14f * tint),
                Color(1f, 0.88f, 0.72f, 0.36f + 0.22f * tint),
            ),
            start = topLeft,
            end = Offset(size.width, size.height),
        )
        // Bright top edge that fades down the sides.
        val topGlow = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.30f + 0.20f * tint),
            0.45f to Color.White.copy(alpha = 0.05f),
            1f to Color.Transparent,
            startY = 0f,
            endY = size.height * 0.60f,
        )
        val innerInset = outset + 3.dp.toPx()
        val innerCorner = (radius - innerInset).coerceAtLeast(0f)
        val glowSize = Size(
            (size.width - innerInset * 2f).coerceAtLeast(0f),
            (size.height - innerInset * 2f).coerceAtLeast(0f),
        )
        // Soft diagonal sheen across the top-left corner.
        val sheen = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.07f + 0.05f * tint),
                Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(size.width * 0.62f, size.height * 0.62f),
        )
        LiquidRim(
            prism = prism,
            topGlow = topGlow,
            sheen = sheen,
            topLeft = topLeft,
            rimSize = innerSize,
            corner = CornerRadius((radius - outset).coerceAtLeast(0f)),
            rimWidth = rimWidth,
            innerTopLeft = Offset(innerInset, innerInset),
            innerSize = glowSize,
            innerCorner = CornerRadius(innerCorner),
            innerStroke = 1.2.dp.toPx(),
            sheenCorner = CornerRadius(radius.coerceAtMost(size.minDimension / 2f)),
        )
    }
}

private fun DrawScope.drawLiquidRim(rim: LiquidRim) {
    drawRoundRect(
        brush = rim.prism,
        topLeft = rim.topLeft,
        size = rim.rimSize,
        cornerRadius = rim.corner,
        style = Stroke(width = rim.rimWidth),
    )
    if (rim.innerSize.width > 0f && rim.innerSize.height > 0f) {
        drawRoundRect(
            brush = rim.topGlow,
            topLeft = rim.innerTopLeft,
            size = rim.innerSize,
            cornerRadius = rim.innerCorner,
            style = Stroke(width = rim.innerStroke),
        )
    }
    drawRoundRect(
        brush = rim.sheen,
        cornerRadius = rim.sheenCorner,
    )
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
uniform float bandWidth;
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
    float rimW = clamp(bandWidth, 4.0, shortSide * 0.5);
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

/** HUD frame drawn over a panel: corner brackets, top rule and a small barcode block. */
private fun Modifier.hudFrame(palette: LynPalette, alpha: Float): Modifier = drawWithContent {
    drawContent()
    val w = size.width
    val h = size.height
    if (w < 32f || h < 24f) return@drawWithContent
    val a = alpha.coerceIn(0f, 1f)
    val accent = palette.accentCoral
    val ink = palette.textOnDark
    val inset = 3.dp.toPx()
    val arm = minOf(14.dp.toPx(), w * 0.14f, h * 0.28f)
    val stroke = 1.6.dp.toPx()
    // Corner brackets.
    drawLine(accent.copy(alpha = 0.9f * a), Offset(inset, inset + arm), Offset(inset, inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(inset, inset), Offset(inset + arm, inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(w - inset - arm, inset), Offset(w - inset, inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(inset, h - inset - arm), Offset(inset, h - inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), strokeWidth = stroke)
    drawLine(accent.copy(alpha = 0.9f * a), Offset(w - inset, h - inset), Offset(w - inset, h - inset - arm), strokeWidth = stroke)
    // Thin HUD rule along the top edge and a short accent tick.
    drawLine(
        color = accent.copy(alpha = 0.55f * a),
        start = Offset(inset + arm + 5.dp.toPx(), inset),
        end = Offset((inset + arm + 5.dp.toPx() + w * 0.22f).coerceAtMost(w - inset - arm - 5.dp.toPx()), inset),
        strokeWidth = 1.dp.toPx(),
    )
    // Barcode block at the lower right inside the panel.
    val barH = 3.5.dp.toPx()
    val barTop = h - inset - barH - 1.dp.toPx()
    val maxW = (w * 0.18f).coerceAtMost(46.dp.toPx())
    var x = w - inset - 4.dp.toPx() - maxW
    val end = w - inset - 4.dp.toPx()
    var i = 0
    while (x < end && i < 20) {
        val barW = (if (i % 3 == 0) 2.2.dp.toPx() else 1.dp.toPx()).coerceAtMost(end - x)
        if (barW <= 0f) break
        drawRect(
            color = (if (i % 5 == 0) accent else ink).copy(alpha = 0.55f * a),
            topLeft = Offset(x, barTop),
            size = Size(barW, barH),
        )
        x += barW + 1.6.dp.toPx()
        i += 1
    }
}
