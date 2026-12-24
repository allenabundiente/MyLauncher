package com.example.lynlauncher.plugin

/** Page and tab transition options for dock page changes. */
object PageTransitions {
    const val NONE = "none"
    const val FADE = "fade"
    const val SLIDE = "slide"
    const val ZOOM = "zoom"
    const val RISE = "rise"

    const val DEFAULT_EFFECT = FADE

    val ALL: List<String> = listOf(NONE, FADE, SLIDE, ZOOM, RISE)

    fun cleanEffect(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in ALL) value else DEFAULT_EFFECT
    }

    fun label(id: String): String = when (cleanEffect(id)) {
        NONE -> "NONE"
        SLIDE -> "SLIDE"
        ZOOM -> "ZOOM"
        RISE -> "RISE"
        else -> "FADE"
    }

    const val QUALITY_LOW = "low"
    const val QUALITY_BALANCED = "balanced"
    const val QUALITY_HIGH = "high"

    const val DEFAULT_QUALITY = QUALITY_HIGH

    val QUALITY_ALL: List<String> = listOf(QUALITY_LOW, QUALITY_BALANCED, QUALITY_HIGH)

    fun cleanQuality(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in QUALITY_ALL) value else DEFAULT_QUALITY
    }

    fun qualityLabel(id: String): String = when (cleanQuality(id)) {
        QUALITY_LOW -> "LOW"
        QUALITY_BALANCED -> "BALANCED"
        else -> "HIGH"
    }

    const val MIN_SPEED_MS = 80f
    const val MAX_SPEED_MS = 600f
    const val DEFAULT_SPEED_MS = 260f

    fun cleanSpeed(raw: Float): Float {
        if (!raw.isFinite()) return DEFAULT_SPEED_MS
        return raw.coerceIn(MIN_SPEED_MS, MAX_SPEED_MS)
    }

    /** Travel distance ratio for SLIDE and RISE. LOW uses a short fade with no travel. */
    fun travel(quality: String): Float = when (cleanQuality(quality)) {
        QUALITY_LOW -> 0f
        QUALITY_BALANCED -> 0.55f
        else -> 1f
    }

    /** Start scale for ZOOM. 1 means no zoom (LOW uses a fade only). */
    fun zoomScale(quality: String): Float = when (cleanQuality(quality)) {
        QUALITY_LOW -> 1f
        QUALITY_BALANCED -> 0.93f
        else -> 0.86f
    }
}
