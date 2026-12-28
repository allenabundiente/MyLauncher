package com.example.lynlauncher.plugin

import android.view.KeyEvent
import org.json.JSONObject

/** Every controller action the user can bind to a button. */
object ControlActions {
    const val CONFIRM = "confirm"
    const val BACK = "back"
    const val CONTEXT = "context"
    const val SEARCH = "search"
    const val PREV_PAGE = "prev_page"
    const val NEXT_PAGE = "next_page"
    const val SETTINGS = "settings"
    const val MOVE_UP = "move_up"
    const val MOVE_DOWN = "move_down"
    const val MOVE_LEFT = "move_left"
    const val MOVE_RIGHT = "move_right"
    const val DESKTOP = "desktop"
    const val RADIAL = "radial"

    val ALL: List<String> = listOf(
        CONFIRM,
        BACK,
        CONTEXT,
        SEARCH,
        PREV_PAGE,
        NEXT_PAGE,
        SETTINGS,
        MOVE_UP,
        MOVE_DOWN,
        MOVE_LEFT,
        MOVE_RIGHT,
        DESKTOP,
        RADIAL,
    )

    fun label(action: String): String = when (action) {
        CONFIRM -> "CONFIRM"
        BACK -> "BACK"
        CONTEXT -> "CONTEXT MENU"
        SEARCH -> "SEARCH"
        PREV_PAGE -> "PREVIOUS PAGE"
        NEXT_PAGE -> "NEXT PAGE"
        SETTINGS -> "SETTINGS"
        MOVE_UP -> "MOVE UP"
        MOVE_DOWN -> "MOVE DOWN"
        MOVE_LEFT -> "MOVE LEFT"
        MOVE_RIGHT -> "MOVE RIGHT"
        DESKTOP -> "DESKTOP MODE"
        RADIAL -> "RADIAL MENU"
        else -> action.uppercase()
    }

    fun hint(action: String): String = when (action) {
        CONFIRM -> "Open the focused item or press the focused button"
        BACK -> "Close a dialog, leave edit mode or go back one page"
        CONTEXT -> "Open the context menu of the focused item"
        SEARCH -> "Open APPS and focus the search field"
        PREV_PAGE, NEXT_PAGE -> "Change HOME page"
        SETTINGS -> "Open the CONFIG tab"
        DESKTOP -> "Switch between desktop mode and the normal launcher"
        RADIAL -> "Open or close the desktop radial menu (desktop mode with the Cyber Glass desktop add-on)"
        else -> "Move focus or the selected card"
    }

    fun defaultKey(action: String): Int = when (action) {
        CONFIRM -> KeyEvent.KEYCODE_BUTTON_A
        BACK -> KeyEvent.KEYCODE_BUTTON_B
        CONTEXT -> KeyEvent.KEYCODE_BUTTON_X
        SEARCH -> KeyEvent.KEYCODE_BUTTON_Y
        PREV_PAGE -> KeyEvent.KEYCODE_BUTTON_L1
        NEXT_PAGE -> KeyEvent.KEYCODE_BUTTON_R1
        SETTINGS -> KeyEvent.KEYCODE_BUTTON_START
        MOVE_UP -> KeyEvent.KEYCODE_DPAD_UP
        MOVE_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        MOVE_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
        MOVE_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        DESKTOP -> KeyEvent.KEYCODE_BUTTON_SELECT
        RADIAL -> KeyEvent.KEYCODE_BUTTON_THUMBR
        else -> KeyEvent.KEYCODE_UNKNOWN
    }

    fun defaultBindings(): Map<String, Int> = ALL.associateWith { defaultKey(it) }

    /** Keys that may be assigned. Power, volume and system keys are rejected. */
    fun isAssignable(keyCode: Int): Boolean {
        if (keyCode <= 0) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_HOME,
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE,
            KeyEvent.KEYCODE_POWER,
            KeyEvent.KEYCODE_CAMERA,
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_UNKNOWN -> false
            else -> keyCode in 1..KeyEvent.getMaxKeyCode()
        }
    }
}

/** Short readable names for controller and keyboard keys. */
object KeyNames {
    fun label(keyCode: Int): String = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "A"
        KeyEvent.KEYCODE_BUTTON_B -> "B"
        KeyEvent.KEYCODE_BUTTON_X -> "X"
        KeyEvent.KEYCODE_BUTTON_Y -> "Y"
        KeyEvent.KEYCODE_BUTTON_L1 -> "LB"
        KeyEvent.KEYCODE_BUTTON_R1 -> "RB"
        KeyEvent.KEYCODE_BUTTON_L2 -> "LT"
        KeyEvent.KEYCODE_BUTTON_R2 -> "RT"
        KeyEvent.KEYCODE_BUTTON_START -> "START"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
        KeyEvent.KEYCODE_BUTTON_MODE -> "MODE"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
        KeyEvent.KEYCODE_DPAD_UP -> "D-UP"
        KeyEvent.KEYCODE_DPAD_DOWN -> "D-DOWN"
        KeyEvent.KEYCODE_DPAD_LEFT -> "D-LEFT"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "D-RIGHT"
        KeyEvent.KEYCODE_DPAD_CENTER -> "D-CENTER"
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER"
        KeyEvent.KEYCODE_ESCAPE -> "ESC"
        KeyEvent.KEYCODE_DEL -> "DEL"
        KeyEvent.KEYCODE_SPACE -> "SPACE"
        KeyEvent.KEYCODE_TAB -> "TAB"
        KeyEvent.KEYCODE_UNKNOWN -> "NONE"
        else -> runCatching {
            KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_").replace('_', ' ')
        }.getOrDefault("KEY $keyCode")
    }
}

/**
 * Saved button bindings for the controller actions.
 * Every action keeps a valid key. Unknown action names and invalid keys fall back to defaults.
 */
data class KeyMappings(
    val bindings: Map<String, Int> = ControlActions.defaultBindings(),
) {
    fun keyFor(action: String): Int =
        bindings[action] ?: ControlActions.defaultKey(action)

    /** Action bound to a pressed key, or null when the key has no action. */
    fun actionFor(keyCode: Int): String? {
        if (keyCode <= 0) return null
        ControlActions.ALL.forEach { action ->
            if (keyFor(action) == keyCode) return action
        }
        return null
    }

    fun actionLabel(action: String): String = KeyNames.label(keyFor(action))

    /**
     * Binds [keyCode] to [action]. When another action already uses that key, the two actions
     * swap keys, so no action is left without a binding. Returns the new map and a note.
     */
    fun assign(action: String, keyCode: Int): Pair<KeyMappings, String?> {
        if (action !in ControlActions.ALL) return this to null
        if (!ControlActions.isAssignable(keyCode)) return this to "KEY NOT ALLOWED"
        val current = keyFor(action)
        if (current == keyCode) return this to null
        val next = bindings.toMutableMap()
        val holder = actionFor(keyCode)
        if (holder != null && holder != action) {
            next[holder] = current
        }
        next[action] = keyCode
        val note = if (holder != null && holder != action) {
            "SWAPPED WITH ${ControlActions.label(holder)}"
        } else {
            "BOUND ${ControlActions.label(action)} TO ${KeyNames.label(keyCode)}"
        }
        return KeyMappings(ControlActions.ALL.associateWith { next[it] ?: ControlActions.defaultKey(it) }) to note
    }

    companion object {
        val DEFAULT = KeyMappings()

        fun sanitize(raw: Map<String, Int>?): KeyMappings {
            if (raw == null) return DEFAULT
            val next = LinkedHashMap<String, Int>()
            ControlActions.ALL.forEach { action ->
                val code = raw[action]
                next[action] = if (code != null && ControlActions.isAssignable(code)) code else ControlActions.defaultKey(action)
            }
            // Resolve duplicate keys by keeping the first action and resetting later ones.
            val used = HashSet<Int>()
            ControlActions.ALL.forEach { action ->
                val code = next[action] ?: ControlActions.defaultKey(action)
                if (used.add(code)) {
                    next[action] = code
                } else {
                    var fallback = ControlActions.defaultKey(action)
                    if (!used.add(fallback)) {
                        fallback = ControlActions.defaultKey(action)
                        if (!used.add(fallback)) fallback = code
                    }
                    next[action] = fallback
                }
            }
            return KeyMappings(next)
        }
    }
}

object KeyMappingsCodec {
    fun encode(mappings: KeyMappings): JSONObject {
        val root = JSONObject()
        ControlActions.ALL.forEach { action ->
            root.put(action, mappings.keyFor(action))
        }
        return root
    }

    fun decode(root: JSONObject?): KeyMappings {
        if (root == null) return KeyMappings.DEFAULT
        val raw = LinkedHashMap<String, Int>()
        ControlActions.ALL.forEach { action ->
            if (root.has(action)) raw[action] = root.optInt(action, ControlActions.defaultKey(action))
        }
        return KeyMappings.sanitize(raw)
    }

    fun encodePrefsRaw(mappings: KeyMappings): String = encode(mappings).toString()

    fun decodePrefs(raw: String?): KeyMappings {
        if (raw.isNullOrBlank()) return KeyMappings.DEFAULT
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return KeyMappings.DEFAULT
        return decode(obj)
    }
}
