package com.example.lynlauncher.plugin

import org.json.JSONArray
import org.json.JSONObject

/** Desktop Mode (Dex) theme choice. FOLLOW uses the active launcher theme. */
object DesktopTheme {
    const val FOLLOW = "follow"

    /** Returns a valid theme id, or [FOLLOW] when the value is empty, bad or unknown. */
    fun clean(raw: String?, themes: List<CustomTheme>): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value == FOLLOW) return FOLLOW
        return ThemeProfiles.cleanSelectedId(value, themes, fallback = FOLLOW)
    }
}

/** How the recent-app pile in the desktop dock pops open. */
object RecentPileStyles {
    const val FAN = "fan"
    const val COLUMN = "column"
    const val ROW = "row"

    val ALL: List<String> = listOf(FAN, COLUMN, ROW)

    /** Returns a valid style id, or [FAN] when the value is empty, bad or unknown. */
    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: FAN

    fun label(id: String): String = when (clean(id)) {
        COLUMN -> "COLUMN"
        ROW -> "ROW"
        else -> "FAN"
    }
}

/** One icon on the desktop grid: an app shortcut or a HOME folder. */
data class DesktopItem(
    val kind: String,
    val ref: String,
    val col: Int,
    val row: Int,
)

/**
 * A pinned dock app that holds extra apps: drop an app onto a pinned dock icon to add it here.
 * [anchor] is the pinned app shown on the dock. [apps] holds the extra apps inside the folder.
 */
data class DockFolder(
    val anchor: String,
    val apps: List<String>,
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

/** Panels that can open inside LYN as desktop windows. */
object DesktopPanels {
    const val SETTINGS = "settings"
    const val MEDIA = "media"
    const val WIDGETS = "widgets"
    const val GAMES = "games"

    val ALL: List<String> = listOf(SETTINGS, MEDIA, WIDGETS, GAMES)

    fun label(id: String): String = when (id) {
        SETTINGS -> "SETTINGS"
        MEDIA -> "MEDIA"
        WIDGETS -> "WIDGETS"
        GAMES -> "GAMES"
        else -> id.uppercase()
    }

    fun clean(id: String?): String? = id?.trim()?.lowercase()?.takeIf { it in ALL }
}

/**
 * One desktop window. Position and size are fractions of the desktop window area, so a layout
 * stays inside the screen after a rotation or a size change. [z] is the focus order.
 */
data class DesktopWindow(
    val panel: String,
    val open: Boolean = false,
    val minimized: Boolean = false,
    val maximized: Boolean = false,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val z: Int = 0,
)

/** Validation and JSON codec for desktop windows. Bad values fall back to safe clamped values. */
object DesktopWindows {
    const val MIN_SIZE = 0.28f
    const val MAX_Z = 99

    /** Default layout and bounds for every panel. All windows start closed. */
    fun defaults(): List<DesktopWindow> = listOf(
        DesktopWindow(DesktopPanels.WIDGETS, x = 0.08f, y = 0.08f, w = 0.62f, h = 0.80f, z = 1),
        DesktopWindow(DesktopPanels.SETTINGS, x = 0.14f, y = 0.06f, w = 0.56f, h = 0.78f, z = 2),
        DesktopWindow(DesktopPanels.MEDIA, x = 0.30f, y = 0.10f, w = 0.52f, h = 0.70f, z = 3),
        DesktopWindow(DesktopPanels.GAMES, x = 0.24f, y = 0.06f, w = 0.58f, h = 0.80f, z = 4),
    )

    fun defaultFor(panel: String): DesktopWindow =
        defaults().firstOrNull { it.panel == panel } ?: defaults().first()

    /** One window with a known panel and clamped bounds. Unknown panels return null. */
    fun cleanWindow(raw: DesktopWindow): DesktopWindow? {
        val panel = DesktopPanels.clean(raw.panel) ?: return null
        val base = defaultFor(panel)
        val w = raw.w.takeIf { it.isFinite() }?.coerceIn(MIN_SIZE, 1f) ?: base.w
        val h = raw.h.takeIf { it.isFinite() }?.coerceIn(MIN_SIZE, 1f) ?: base.h
        val x = raw.x.takeIf { it.isFinite() }?.coerceIn(0f, 1f - w) ?: base.x.coerceIn(0f, 1f - w)
        val y = raw.y.takeIf { it.isFinite() }?.coerceIn(0f, 1f - h) ?: base.y.coerceIn(0f, 1f - h)
        return DesktopWindow(
            panel = panel,
            open = raw.open,
            minimized = raw.minimized && raw.open,
            maximized = raw.maximized,
            x = x,
            y = y,
            w = w,
            h = h,
            z = raw.z.coerceIn(0, MAX_Z),
        )
    }

    /** Full list in panel order, with unique panels and a default for each missing one. */
    fun clean(raw: List<DesktopWindow>): List<DesktopWindow> {
        val byPanel = HashMap<String, DesktopWindow>()
        raw.take(DesktopPanels.ALL.size * 3).forEach { item ->
            val clean = cleanWindow(item) ?: return@forEach
            if (clean.panel !in byPanel) byPanel[clean.panel] = clean
        }
        return defaults().map { base -> byPanel[base.panel] ?: base }
    }

    fun encode(windows: List<DesktopWindow>): String {
        val arr = JSONArray()
        clean(windows).forEach { win ->
            val obj = JSONObject()
            obj.put("panel", win.panel)
            obj.put("open", win.open)
            obj.put("minimized", win.minimized)
            obj.put("maximized", win.maximized)
            obj.put("x", win.x.toDouble())
            obj.put("y", win.y.toDouble())
            obj.put("w", win.w.toDouble())
            obj.put("h", win.h.toDouble())
            obj.put("z", win.z)
            arr.put(obj)
        }
        return arr.toString()
    }

    /** Decodes saved windows. Missing or broken data falls back to the default closed layout. */
    fun decode(raw: String?): List<DesktopWindow> {
        if (raw.isNullOrBlank()) return defaults()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return defaults()
        val items = ArrayList<DesktopWindow>()
        for (i in 0 until minOf(arr.length(), DesktopPanels.ALL.size * 3)) {
            val obj = arr.optJSONObject(i) ?: continue
            items.add(
                DesktopWindow(
                    panel = obj.optString("panel", ""),
                    open = obj.optBoolean("open", false),
                    minimized = obj.optBoolean("minimized", false),
                    maximized = obj.optBoolean("maximized", false),
                    x = obj.optDouble("x", Double.NaN).toFloat(),
                    y = obj.optDouble("y", Double.NaN).toFloat(),
                    w = obj.optDouble("w", Double.NaN).toFloat(),
                    h = obj.optDouble("h", Double.NaN).toFloat(),
                    z = obj.optInt("z", 0),
                ),
            )
        }
        return clean(items)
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
    /** Recent apps shown straight in the dock. Older recents sit in the pile. */
    const val MIN_DOCK_RECENT_ICONS = 1
    const val MAX_DOCK_RECENT_ICONS = 5
    const val DEFAULT_DOCK_RECENT_ICONS = 3

    /** Clamps the count of recent apps shown straight in the dock. */
    fun cleanRecentCount(value: Int): Int = value.coerceIn(MIN_DOCK_RECENT_ICONS, MAX_DOCK_RECENT_ICONS)
    /** Extra apps inside one dock folder, not counting the anchor app. */
    const val MAX_DOCK_FOLDER_APPS = 7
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

    /**
     * Dock folders with valid anchor keys and unique entries. An app is in one place only: an
     * anchor app or an app already used elsewhere is dropped, and an empty folder is removed.
     */
    fun cleanDockFolders(raw: List<DockFolder>): List<DockFolder> {
        val anchors = raw.take(MAX_DOCK * 2)
            .mapNotNull { cleanAppKey(it.anchor) }
            .distinct()
            .take(MAX_DOCK)
        if (anchors.isEmpty()) return emptyList()
        val anchorSet = anchors.toHashSet()
        val firstByAnchor = HashMap<String, DockFolder>()
        raw.forEach { folder ->
            val anchor = cleanAppKey(folder.anchor) ?: return@forEach
            if (anchor in anchorSet && anchor !in firstByAnchor) firstByAnchor[anchor] = folder
        }
        val usedApps = HashSet<String>()
        val out = ArrayList<DockFolder>()
        anchors.forEach { anchor ->
            val apps = ArrayList<String>()
            firstByAnchor[anchor]?.apps?.forEach { rawKey ->
                val key = cleanAppKey(rawKey) ?: return@forEach
                if (key == anchor || key in anchorSet || key in usedApps) return@forEach
                if (apps.size < MAX_DOCK_FOLDER_APPS) {
                    apps.add(key)
                    usedApps.add(key)
                }
            }
            if (apps.isNotEmpty()) out.add(DockFolder(anchor, apps))
        }
        return out
    }

    fun encodeDockFolders(folders: List<DockFolder>): String {
        val arr = JSONArray()
        cleanDockFolders(folders).forEach { folder ->
            val obj = JSONObject()
            obj.put("anchor", folder.anchor)
            val apps = JSONArray()
            folder.apps.forEach { apps.put(it) }
            obj.put("apps", apps)
            arr.put(obj)
        }
        return arr.toString()
    }

    /** Decodes saved dock folders. Missing or broken data falls back to no folders. */
    fun decodeDockFolders(raw: String?): List<DockFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val items = ArrayList<DockFolder>()
        for (i in 0 until minOf(arr.length(), MAX_DOCK * 2)) {
            val obj = arr.optJSONObject(i) ?: continue
            val anchor = obj.optString("anchor", "")
            val appsArr = obj.optJSONArray("apps") ?: continue
            val apps = ArrayList<String>()
            for (j in 0 until minOf(appsArr.length(), MAX_DOCK_FOLDER_APPS * 2)) {
                val key = appsArr.opt(j) as? String ?: continue
                apps.add(key)
            }
            items.add(DockFolder(anchor, apps))
        }
        return cleanDockFolders(items)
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
