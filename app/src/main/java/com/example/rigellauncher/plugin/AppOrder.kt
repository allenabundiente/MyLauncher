package com.example.rigellauncher.plugin

import org.json.JSONArray

/**
 * Saved order of app icons for the APPS grid.
 * Keys are app identities ("package/activity"). New apps are not in the list, so they go at the end.
 * Every read and write is cleaned and clamped, so bad data falls back to the alphabetical order.
 */
object AppOrder {
    const val PREFS_KEY = "app_order"
    const val MAX_ORDER = 500
    const val MAX_KEY = AppOverrides.MAX_KEY

    /** Keeps only valid keys, removes duplicates and caps the list. */
    fun sanitize(keys: List<String>): List<String> {
        val seen = HashSet<String>(keys.size)
        val result = ArrayList<String>(minOf(keys.size, MAX_ORDER))
        for (raw in keys) {
            if (result.size >= MAX_ORDER) break
            if (raw.length > MAX_KEY || '/' !in raw || raw.any { it.isISOControl() }) continue
            val key = raw.trim()
            if (key.isEmpty() || !seen.add(key)) continue
            result.add(key)
        }
        return result
    }

    /** Moves [fromKey] to the index of [toKey]. Returns null when nothing changes. */
    fun move(keys: List<String>, fromKey: String, toKey: String): List<String>? {
        val from = keys.indexOf(fromKey)
        val to = keys.indexOf(toKey)
        if (from < 0 || to < 0 || from == to) return null
        val next = keys.toMutableList()
        val item = next.removeAt(from)
        next.add(to, item)
        return next
    }

    fun encode(keys: List<String>): String = JSONArray(sanitize(keys)).toString()

    fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = ArrayList<String>(minOf(array.length(), MAX_ORDER))
        val limit = minOf(array.length(), MAX_ORDER)
        for (index in 0 until limit) {
            val value = array.opt(index) as? String ?: continue
            if (result.size >= MAX_ORDER) break
            if (value.length > MAX_KEY || '/' !in value || value.any { it.isISOControl() }) continue
            val key = value.trim()
            if (key.isNotEmpty() && key !in result) result.add(key)
        }
        return result
    }
}
