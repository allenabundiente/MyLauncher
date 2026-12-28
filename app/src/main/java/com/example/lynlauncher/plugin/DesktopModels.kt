package com.example.lynlauncher.plugin

import org.json.JSONArray
import org.json.JSONObject

/** One icon on the desktop grid: an app shortcut or a HOME folder. */
data class DesktopItem(
    val kind: String,
    val ref: String,
    val col: Int,
    val row: Int,
)

/** Search rules for the desktop search overlay. Pure text matching, so bad input is safe. */
object DesktopSearch {
    const val MAX_QUERY = 48
    private const val MAX_TOKENS = 6

    /** Removes control characters, trims and limits the length. */
    fun cleanQuery(raw: String): String =
        raw.filterNot { it.isISOControl() }.trim().take(MAX_QUERY)

    /** Lowercase search words. Empty words are dropped and repeats removed. */
    fun tokens(raw: String): List<String> =
        cleanQuery(raw).lowercase().split(' ').filter { it.isNotBlank() }.distinct().take(MAX_TOKENS)

    /** True when every search word is in [text]. Empty words never match. */
    fun matches(text: String, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return false
        val lower = text.lowercase()
        return tokens.all { lower.contains(it) }
    }
}

/**
 * Rules and JSON codec for Desktop Mode layout data.
 * Desktop data is user layout only. Bad keys, unknown kinds, duplicate refs and out-of-range
 * cells are dropped, so a damaged saved layout falls back to safe values and never crashes.
 */
object DesktopSettings {
    const val KIND_APP = "app"
    const val KIND_FOLDER = "folder"
    const val MAX_DOCK = 8
    const val MAX_GRID_ITEMS = 48
    const val MAX_COLS = 8
    const val MAX_ROWS = 6
    /** Kept below the 5.5 MB backup limit. */
    private const val MAX_KEY = AppOverrides.MAX_KEY

    /** App identity "package/activity", cleaned and checked. */
    fun cleanAppKey(raw: String?): String? {
        val key = raw?.filterNot { it.isISOControl() }?.trim() ?: return null
        if (key.isEmpty() || key.length > MAX_KEY || '/' !in key) return null
        if (key.substringBefore('/').isBlank()) return null
        return key
    }

    /** Ordered unique app keys, limited to [max]. Bad entries are dropped. */
    fun cleanKeyList(raw: List<String>, max: Int): List<String> {
        val out = ArrayList<String>()
        raw.forEach { key ->
            val clean = cleanAppKey(key) ?: return@forEach
            if (clean !in out && out.size < max) out.add(clean)
        }
        return out
    }

    /** Grid items with unique refs and unique cells. Columns and rows are clamped to the grid. */
    fun cleanGrid(raw: List<DesktopItem>): List<DesktopItem> {
        val out = ArrayList<DesktopItem>()
        val seenRefs = HashSet<String>()
        val seenCells = HashSet<Int>()
        raw.forEach { item ->
            if (out.size >= MAX_GRID_ITEMS) return@forEach
            val kind = item.kind.trim().lowercase()
            val ref = when (kind) {
                KIND_APP -> cleanAppKey(item.ref)
                KIND_FOLDER -> item.ref.filterNot { it.isISOControl() }.trim().take(80).ifEmpty { null }
                else -> null
            } ?: return@forEach
            val col = item.col.coerceIn(0, MAX_COLS - 1)
            val row = item.row.coerceIn(0, MAX_ROWS - 1)
            if (!seenRefs.add(kind + ":" + ref)) return@forEach
            if (!seenCells.add(row * MAX_COLS + col)) return@forEach
            out.add(DesktopItem(kind, ref, col, row))
        }
        return out
    }

    fun encodeKeyList(keys: List<String>): String {
        val arr = JSONArray()
        cleanKeyList(keys, maxOf(MAX_DOCK, 10)).forEach { arr.put(it) }
        return arr.toString()
    }

    /** Decodes a saved key list. Null means nothing valid was saved, so the default applies. */
    fun decodeKeyList(raw: String?, max: Int): List<String>? {
        if (raw == null) return null
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val keys = ArrayList<String>()
        for (i in 0 until minOf(arr.length(), max * 2)) {
            val value = arr.opt(i) as? String ?: continue
            keys.add(value)
        }
        return cleanKeyList(keys, max)
    }

    fun encodeGrid(items: List<DesktopItem>): String {
        val arr = JSONArray()
        cleanGrid(items).forEach { item ->
            val obj = JSONObject()
            obj.put("kind", item.kind)
            obj.put("ref", item.ref)
            obj.put("col", item.col)
            obj.put("row", item.row)
            arr.put(obj)
        }
        return arr.toString()
    }

    /** Decodes a saved grid. Null means nothing valid was saved, so the default grid applies. */
    fun decodeGrid(raw: String?): List<DesktopItem>? {
        if (raw == null) return null
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val items = ArrayList<DesktopItem>()
        for (i in 0 until minOf(arr.length(), MAX_GRID_ITEMS * 2)) {
            val obj = arr.optJSONObject(i) ?: continue
            val kind = obj.optString("kind", "")
            val ref = obj.optString("ref", "")
            val col = obj.optInt("col", -1)
            val row = obj.optInt("row", -1)
            if (col < 0 || row < 0) continue
            items.add(DesktopItem(kind, ref, col, row))
        }
        return cleanGrid(items)
    }
}
