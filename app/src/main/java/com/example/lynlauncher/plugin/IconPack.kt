package com.example.lynlauncher.plugin

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Icon rules from launcher_theme.json: an Android icon pack and custom app icon names.
 * Icon names are data only: the loader looks them up as drawable resources in the icon pack
 * or as imported icon files. Nothing from a pack is executed.
 */
data class PackIcons(
    /** Package name of an installed Android icon pack, or empty when none is set. */
    val packPackage: String = "",
    /** App package name -> icon name. Points to an imported icon file or an icon pack drawable. */
    val icons: Map<String, String> = emptyMap(),
) {
    val isEmpty: Boolean
        get() = packPackage.isEmpty() && icons.isEmpty()

    companion object {
        const val MAX_ICONS = 100
        const val MAX_IMPORTED_FILES = 12
        const val MAX_ICON_FILE_BYTES = 256 * 1024
        val PACKAGE_NAME = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
        val ICON_NAME = Regex("^[a-z0-9_.-]{1,64}$")

        /** Cleans an icon pack package name. Returns empty when the text is not a valid package. */
        fun cleanPackage(raw: String?): String {
            val text = raw?.trim() ?: return ""
            return if (text.length <= 128 && PACKAGE_NAME.matches(text)) text else ""
        }

        /** Cleans one icon name. Returns null when the name is not safe. */
        fun cleanIconName(raw: String?): String? {
            val text = raw?.trim()?.lowercase() ?: return null
            return text.takeIf { ICON_NAME.matches(it) }
        }
    }
}

/** Active pack icon rules, read by the icon loader and shown in CONFIG. */
object PackIconRules {
    private val _icons = MutableStateFlow(PackIcons())
    val icons: StateFlow<PackIcons> = _icons.asStateFlow()

    /** Sets the active rules. Returns true when the value changed, so icon caches reload. */
    fun set(value: PackIcons): Boolean {
        if (_icons.value == value) return false
        _icons.value = value
        return true
    }
}
