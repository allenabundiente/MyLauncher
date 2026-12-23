package com.example.rigellauncher.plugin

import org.json.JSONObject

/** Local per-app icon choices: hidden from lists, custom label and the last shown name. */
data class AppOverride(
    val hidden: Boolean = false,
    val label: String? = null,
    val name: String? = null,
)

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
            if (override.hidden) obj.put("hidden", true)
            override.label?.let { obj.put("label", it) }
            override.name?.let { obj.put("name", it) }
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
            val hidden = obj.optBoolean("hidden", false)
            val label = sanitizeLabel(obj.optString("label", ""))
            val name = sanitizeName(obj.optString("name", ""))
            if (!hidden && label == null && name == null) continue
            result[key] = AppOverride(hidden = hidden, label = label, name = name)
        }
        return result
    }

    fun decodePrefs(raw: String?): Map<String, AppOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decode(root)
    }
}
