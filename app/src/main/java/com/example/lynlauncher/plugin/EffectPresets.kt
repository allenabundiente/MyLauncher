package com.example.lynlauncher.plugin

import androidx.compose.runtime.Immutable

/**
 * Four-step effect dial for the whole launcher: SOLID, FROSTED, LIQUID and IDGAF.
 * User choice is saved; battery saver and heat can lower the active step at runtime.
 * Old ids "performance" and "quality" still map to SOLID and LIQUID.
 */
object EffectPresets {
    const val SOLID = "solid"
    const val FROSTED = "frosted"
    const val LIQUID = "liquid"
    const val IDGAF = "idgaf"

    /** Old saved ids. Kept so old saved values and backups keep working. */
    const val LEGACY_PERFORMANCE = "performance"
    const val LEGACY_QUALITY = "quality"

    const val DEFAULT = LIQUID
    val ALL: List<String> = listOf(SOLID, FROSTED, LIQUID, IDGAF)

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return when (value) {
            SOLID, LEGACY_PERFORMANCE -> SOLID
            FROSTED -> FROSTED
            LIQUID, LEGACY_QUALITY -> LIQUID
            IDGAF -> IDGAF
            else -> DEFAULT
        }
    }

    fun label(id: String): String = when (clean(id)) {
        SOLID -> "SOLID"
        FROSTED -> "FROSTED"
        LIQUID -> "LIQUID"
        else -> "IDGAF"
    }

    /** Step number: SOLID is 1 and IDGAF is 4. */
    fun step(id: String): Int = ALL.indexOf(clean(id)).coerceAtLeast(0) + 1

    /** Returns the lower of two steps. Used for the battery saver and heat caps. */
    fun lower(a: String, b: String): String {
        val cleanA = clean(a)
        val cleanB = clean(b)
        return if (ALL.indexOf(cleanA) <= ALL.indexOf(cleanB)) cleanA else cleanB
    }
}

/**
 * Active effect flags after presets, battery saver, heat, reduced motion and visibility are applied.
 * [chosen] is the saved user choice. [effective] is what runs now.
 * [forcedReason] is set only when the system limit wins. [autoReason] is always the current
 * system limit (battery saver or heat), even when the user forces [chosen].
 * [forceOverride] is true when the user forces [chosen] against the system limit.
 * [visible] is false while the launcher is paused, so effects and sensors stop.
 * [reducedMotion] is true when Android reports that animations are turned off.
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
    /** Android Remove animations or animator scale 0. Loops, motion and sensors stay off. */
    val reducedMotion: Boolean = false,
) {
    /** SOLID step or super performance: flat glass, titles only, short fades. */
    val performance: Boolean get() = superPerformance || effective == EffectPresets.SOLID
    val frosted: Boolean get() = effective == EffectPresets.FROSTED
    val liquid: Boolean get() = effective == EffectPresets.LIQUID
    val idgaf: Boolean get() = effective == EffectPresets.IDGAF
    val quality: Boolean get() = liquid

    /** Haze live backdrop blur behind top-level panels. IDGAF only. */
    val liveBlur: Boolean get() = idgaf && visible

    /** One cached blurred wallpaper behind all panels. FROSTED and LIQUID only. */
    val cachedBlur: Boolean get() = frosted || liquid

    /** Live AGSL refraction, gyro tilt and moving specular shine. IDGAF only. */
    val refraction: Boolean get() = idgaf && visible && !reducedMotion

    /** Still liquid glass refraction rim on glass panels. LIQUID and IDGAF. */
    val liquidRefraction: Boolean get() = (liquid || idgaf) && visible

    /** Gyroscope-driven specular shine and wallpaper parallax. */
    val gyroShine: Boolean get() = idgaf && visible && !reducedMotion
    val parallax: Boolean get() = idgaf && visible && !reducedMotion

    /** Album-art color glow, wave and bounce motion. */
    val albumGlow: Boolean get() = idgaf && visible
    val richAnimations: Boolean get() = idgaf && visible && !reducedMotion

    val softShadows: Boolean get() = !performance
    /** Saved force mode, independent of the current system limit. */
    val forceSaved: Boolean get() = forceOverride
    val shortFades: Boolean get() = performance || reducedMotion
    val staticCarouselTilt: Boolean get() = performance
}
