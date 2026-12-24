package com.example.lynlauncher.plugin

/** Look options for the MEDIA tab sound wave background. */
object MediaWaves {
    const val WAVE = "wave"
    const val BARS = "bars"
    const val DUAL = "dual"

    val STYLES: List<String> = listOf(WAVE, BARS, DUAL)

    fun cleanStyle(raw: String?): String {
        val value = raw?.trim()?.lowercase()
        return if (value in STYLES) value!! else WAVE
    }

    fun styleLabel(id: String): String = when (cleanStyle(id)) {
        BARS -> "BARS"
        DUAL -> "DUAL"
        else -> "WAVE"
    }

    const val COLOR_THEME = "theme"
    const val COLOR_ALBUM = "album"
    const val COLOR_CORAL = "coral"
    const val COLOR_AMBER = "amber"
    const val COLOR_ROSE = "rose"

    val COLORS: List<String> = listOf(COLOR_THEME, COLOR_ALBUM, COLOR_CORAL, COLOR_AMBER, COLOR_ROSE)

    fun cleanColor(raw: String?): String {
        val value = raw?.trim()?.lowercase()
        return if (value in COLORS) value!! else COLOR_THEME
    }

    fun colorLabel(id: String): String = when (cleanColor(id)) {
        COLOR_ALBUM -> "ALBUM"
        COLOR_CORAL -> "CORAL"
        COLOR_AMBER -> "AMBER"
        COLOR_ROSE -> "ROSE"
        else -> "THEME"
    }

    fun cleanSpeed(raw: Float): Float {
        if (!raw.isFinite()) return 1f
        return raw.coerceIn(0.3f, 2.5f)
    }

    fun cleanHeight(raw: Float): Float {
        if (!raw.isFinite()) return 0.7f
        return raw.coerceIn(0.15f, 1f)
    }
}
