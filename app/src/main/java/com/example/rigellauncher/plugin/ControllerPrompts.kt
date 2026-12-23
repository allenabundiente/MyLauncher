package com.example.rigellauncher.plugin

/**
 * Controller prompt options and controller type detection.
 * Prompt images come from the user supplied Source.zip asset pack only.
 */
object ControllerPromptFamilies {
    const val AUTO = "auto"
    const val XBOX = "xbox"
    const val PS4 = "ps4"
    const val PS5 = "ps5"
    const val SWITCH = "switch"
    const val KEYBOARD = "keyboard"

    val ALL: List<String> = listOf(AUTO, XBOX, PS4, PS5, SWITCH, KEYBOARD)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: AUTO

    fun label(id: String): String = when (clean(id)) {
        AUTO -> "AUTO"
        XBOX -> "XBOX"
        PS4 -> "PS4"
        PS5 -> "PS5"
        SWITCH -> "SWITCH"
        else -> "KEYBOARD"
    }

    /** Resource folder key for the prompt images. AUTO resolves before this call. */
    fun assetKey(id: String): String = when (clean(id)) {
        XBOX -> "x"
        PS4 -> "p4"
        PS5 -> "p5"
        SWITCH -> "s"
        KEYBOARD -> "kb"
        else -> "x"
    }

    /** Detects a controller family from the InputDevice name and vendor id. */
    fun detect(name: String?, vendorId: Int): String {
        val text = name?.lowercase().orEmpty()
        fun has(vararg parts: String): Boolean = parts.any { text.contains(it) }
        return when {
            vendorId == 0x057E || has("nintendo", "switch", "joy-con", "joycon", "pro controller") -> SWITCH
            has("dualsense", "ps5") -> PS5
            vendorId == 0x054C && has("dualshock", "ps4") -> PS4
            vendorId == 0x054C || has("playstation", "sony", "dualshock", "ps4") -> PS4
            vendorId == 0x045E || has("xbox", "x-box") -> XBOX
            else -> XBOX
        }
    }
}

object ControllerPromptStyles {
    const val DEFAULT = "default"
    const val LIGHT = "light"
    const val RETRO = "retro"
    const val ALT = "alt"
    const val ALT2 = "alt2"
    const val STYLIZED = "stylized"

    val ALL: List<String> = listOf(DEFAULT, LIGHT, RETRO, ALT, ALT2, STYLIZED)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: DEFAULT

    fun label(id: String): String = when (clean(id)) {
        DEFAULT -> "DEFAULT"
        LIGHT -> "LIGHT"
        RETRO -> "RETRO"
        ALT -> "ALT"
        ALT2 -> "ALT 2"
        else -> "STYLIZED"
    }
}

object ControllerPromptInput {
    const val TOUCH = "touch"
    const val CONTROLLER = "controller"
    const val KEYBOARD = "keyboard"

    fun label(id: String): String = when (id) {
        CONTROLLER -> "CONTROLLER"
        KEYBOARD -> "KEYBOARD"
        else -> "TOUCH"
    }
}
