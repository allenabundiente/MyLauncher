package com.example.lynlauncher.plugin

/** Tiles that can be placed on the HOME control panel widget. */
object ControlTiles {
    const val WIFI = "wifi"
    const val BLUETOOTH = "bluetooth"
    const val HOTSPOT = "hotspot"
    const val TORCH = "torch"
    const val BRIGHTNESS = "brightness"
    const val VOLUME = "volume"
    const val DND = "dnd"
    const val ROTATION = "rotation"
    const val AIRPLANE = "airplane"
    const val BATTERY = "battery"
    const val SETTINGS = "settings"

    val ALL: List<String> = listOf(
        WIFI,
        BLUETOOTH,
        HOTSPOT,
        TORCH,
        BRIGHTNESS,
        VOLUME,
        DND,
        ROTATION,
        AIRPLANE,
        BATTERY,
        SETTINGS,
    )

    val DEFAULT: List<String> = listOf(WIFI, BLUETOOTH, TORCH, BRIGHTNESS, VOLUME, BATTERY, SETTINGS)

    fun label(id: String): String = when (id) {
        WIFI -> "WI-FI"
        BLUETOOTH -> "BLUETOOTH"
        HOTSPOT -> "HOTSPOT"
        TORCH -> "TORCH"
        BRIGHTNESS -> "BRIGHTNESS"
        VOLUME -> "VOLUME"
        DND -> "DO NOT DISTURB"
        ROTATION -> "ROTATION"
        AIRPLANE -> "AIRPLANE"
        BATTERY -> "BATTERY"
        SETTINGS -> "SETTINGS"
        else -> id.uppercase()
    }

    fun hint(id: String): String = when (id) {
        WIFI -> "Opens the Wi-Fi panel. State comes from Android."
        BLUETOOTH -> "Opens Bluetooth settings. Android does not allow a normal app to toggle it."
        HOTSPOT -> "Opens network settings. No public on/off control for normal apps."
        TORCH -> "Toggles the camera flashlight directly."
        BRIGHTNESS -> "Shows the level and opens display settings."
        VOLUME -> "Shows media volume. Tap raises, press and hold lowers."
        DND -> "Toggles Do Not Disturb after you grant access, else opens settings."
        ROTATION -> "Toggles auto-rotate when write access is granted, else opens display settings."
        AIRPLANE -> "Opens airplane mode settings. Android only allows settings pages."
        BATTERY -> "Shows the real battery level and opens battery settings."
        SETTINGS -> "Opens the Android settings screen."
        else -> ""
    }

    /** Parses a saved comma list. Unknown ids are dropped and duplicates removed. */
    fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val out = ArrayList<String>()
        raw.split(',').forEach { part ->
            val id = part.trim().lowercase()
            if (id in ALL && id !in out && out.size < ALL.size) out.add(id)
        }
        return out
    }

    fun encodeList(list: List<String>): String =
        list.filter { it in ALL }.distinct().take(ALL.size).joinToString(",")
}
