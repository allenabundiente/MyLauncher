package com.example.lynlauncher.plugin

import org.json.JSONObject

/** Local per-app icon choices: hidden from lists, custom label, game mark and favorite mark. */
data class AppOverride(
    /** True hides the app, false shows it even when the layout pack hides it, null keeps the pack rule. */
    val hidden: Boolean? = null,
    val label: String? = null,
    val name: String? = null,
    /** True when the user added this app to the GAME arcade deck by hand. */
    val game: Boolean = false,
    /** True when the user marked this app as a favorite in the GAME arcade deck. */
    val favorite: Boolean = false,
) {
    /** True when this override changes nothing and can be dropped. */
    fun isDefault(): Boolean =
        hidden == null && label == null && name == null && !game && !favorite
}

/**
 * Rules and JSON codec for app overrides.
 * Overrides are user settings, not pack data. Every key and text is clamped and cleaned on read.
 */
object AppOverrides {
    const val MAX_ENTRIES = 300
    const val MAX_LABEL = 24
    const val MAX_NAME = 48
    const val MAX_KEY = 450

    /** Identity of an app icon: package and activity, joined by a slash. */
    fun key(packageName: String, activityName: String): String = "$packageName/$activityName"

    fun keyPackage(key: String): String = key.substringBefore('/')

    fun keyActivity(key: String): String = key.substringAfter('/', "")

    fun clean(raw: String?, max: Int): String? =
        raw?.filterNot { it.isISOControl() }?.trim()?.take(max)?.ifEmpty { null }

    fun sanitizeLabel(raw: String?): String? = clean(raw, MAX_LABEL)

    fun sanitizeName(raw: String?): String? = clean(raw, MAX_NAME)

    fun encode(overrides: Map<String, AppOverride>): JSONObject {
        val root = JSONObject()
        for ((key, override) in overrides) {
            if (key.isBlank() || '/' !in key) continue
            val obj = JSONObject()
            if (override.hidden == true) obj.put("hidden", true)
            if (override.hidden == false) obj.put("hidden", false)
            override.label?.let { obj.put("label", it) }
            override.name?.let { obj.put("name", it) }
            if (override.game) obj.put("game", true)
            if (override.favorite) obj.put("favorite", true)
            if (obj.length() == 0) continue
            root.put(key, obj)
        }
        return root
    }

    fun decode(root: JSONObject?): Map<String, AppOverride> {
        if (root == null) return emptyMap()
        val result = LinkedHashMap<String, AppOverride>()
        val keys = root.keys()
        while (keys.hasNext() && result.size < MAX_ENTRIES) {
            val rawKey = keys.next()
            if (rawKey.any { it.isISOControl() }) continue
            val key = rawKey.trim()
            if (key.isEmpty() || key.length > MAX_KEY || '/' !in key) continue
            val obj = root.optJSONObject(key) ?: continue
            val hidden = if (obj.has("hidden")) obj.optBoolean("hidden", false) else null
            val label = sanitizeLabel(obj.optString("label", ""))
            val name = sanitizeName(obj.optString("name", ""))
            val game = obj.optBoolean("game", false)
            val favorite = obj.optBoolean("favorite", false)
            if (hidden == null && label == null && name == null && !game && !favorite) continue
            result[key] = AppOverride(
                hidden = hidden,
                label = label,
                name = name,
                game = game,
                favorite = favorite,
            )
        }
        return result
    }

    fun decodePrefs(raw: String?): Map<String, AppOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decode(root)
    }
}
