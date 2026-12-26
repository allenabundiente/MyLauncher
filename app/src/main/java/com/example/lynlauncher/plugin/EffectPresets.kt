package com.example.lynlauncher.plugin

import androidx.compose.runtime.Immutable

/** Effect presets for the whole launcher. User choice is saved; battery saver or heat can force performance. */
object EffectPresets {
    const val PERFORMANCE = "performance"
    const val QUALITY = "quality"
    const val IDGAF = "idgaf"

    const val DEFAULT = QUALITY
    val ALL: List<String> = listOf(PERFORMANCE, QUALITY, IDGAF)

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in ALL) value else DEFAULT
    }

    fun label(id: String): String = when (clean(id)) {
        PERFORMANCE -> "PERFORMANCE"
        IDGAF -> "IDGAF"
        else -> "QUALITY"
    }
}

/**
 * Active effect flags after presets, battery saver, heat and visibility are applied.
 * [chosen] is the saved user choice. [effective] is what runs now.
 * [forcedReason] is set only when the system limit wins. [autoReason] is always the current
 * system limit (battery saver or heat), even when the user forces [chosen].
 * [forceOverride] is true when the user forces [chosen] against the system limit.
 * [visible] is false while the launcher is paused, so effects and sensors stop.
 */
@Immutable
data class LynEffects(
    val chosen: String = EffectPresets.DEFAULT,
    val effective: String = EffectPresets.DEFAULT,
    val forcedReason: String? = null,
    val autoReason: String? = null,
    val forceOverride: Boolean = false,
    /** Super performance mode is saved and on. It wins over every preset and force flag. */
    val superPerformance: Boolean = false,
    val visible: Boolean = true,
) {
    val performance: Boolean get() = superPerformance || effective == EffectPresets.PERFORMANCE
    val quality: Boolean get() = effective == EffectPresets.QUALITY
    val idgaf: Boolean get() = effective == EffectPresets.IDGAF

    /** Haze live backdrop blur behind top-level panels. IDGAF only. */
    val liveBlur: Boolean get() = idgaf && visible

    /** One cached blurred wallpaper behind all panels. QUALITY only. */
    val cachedBlur: Boolean get() = quality

    /** Live AGSL refraction, gyro tilt and moving specular shine. IDGAF only. */
    val refraction: Boolean get() = idgaf && visible

    /** Still liquid glass refraction rim on glass panels. QUALITY and IDGAF. */
    val liquidRefraction: Boolean get() = (quality || idgaf) && visible

    /** Gyroscope-driven specular shine and wallpaper parallax. */
    val gyroShine: Boolean get() = idgaf && visible
    val parallax: Boolean get() = idgaf && visible

    /** Album-art color glow, wave and bounce motion. */
    val albumGlow: Boolean get() = idgaf && visible
    val richAnimations: Boolean get() = idgaf && visible

    val softShadows: Boolean get() = !performance
    /** Saved force mode, independent of the current system limit. */
    val forceSaved: Boolean get() = forceOverride
    val shortFades: Boolean get() = performance
    val staticCarouselTilt: Boolean get() = performance
}
