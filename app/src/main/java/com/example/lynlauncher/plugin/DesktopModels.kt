package com.example.lynlauncher.plugin

import androidx.compose.ui.graphics.Color
import com.example.lynlauncher.cyberglass.CyberAccents
import com.example.lynlauncher.cyberglass.CyberWidgets
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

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

/**
 * Base-card tint choices for widgets and the desktop dock. OFF keeps the theme fill. ACCENT
 * follows the palette. The preset ids reuse the Cyber Glass accent colors. A custom color is
 * saved as "custom:#RRGGBB".
 */
object WidgetTints {
    const val NONE = "none"
    const val ACCENT = "accent"
    const val CUSTOM_PREFIX = "custom:"
    const val DEFAULT_CUSTOM = "#39E6FF"
    val ALL: List<String> = listOf(NONE, ACCENT) + CyberAccents.ALL
    private val CUSTOM_HEX = Regex("^#[0-9A-Fa-f]{6}$")

    /** Keeps a preset id or a custom "custom:#RRGGBB" value. Bad values fall back to OFF. */
    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        if (value in ALL) return value
        val hex = customHex(value) ?: return NONE
        return CUSTOM_PREFIX + hex
    }

    /** Uppercase #RRGGBB hex for a custom tint id, or null when it is not a custom tint. */
    fun customHex(id: String?): String? {
        val value = id?.trim().orEmpty()
        val prefix = CUSTOM_PREFIX
        if (!value.lowercase().startsWith(prefix)) return null
        val hex = value.substring(prefix.length)
        if (!CUSTOM_HEX.matches(hex)) return null
        return hex.uppercase()
    }

    /** Saved id for a custom tint color. Bad input falls back to [DEFAULT_CUSTOM]. */
    fun custom(rawHex: String?): String =
        CUSTOM_PREFIX + (customHex(rawHex) ?: DEFAULT_CUSTOM)

    /** True when [id] is a custom tint color. */
    fun isCustom(id: String?): Boolean = customHex(id) != null

    /** Saved custom tint id from red, green and blue channels, each clamped to 0-255. */
    fun customFromChannels(red: Int, green: Int, blue: Int): String =
        CUSTOM_PREFIX + ThemeProfiles.hex(
            Color(red.coerceIn(0, 255), green.coerceIn(0, 255), blue.coerceIn(0, 255)),
        )

    /** Red, green and blue channels (0-255) of a custom tint id, or null for a preset. */
    fun customChannels(id: String?): Triple<Int, Int, Int>? {
        val color = customHex(id)?.let { ThemeProfiles.parseColor(it) } ?: return null
        return Triple(
            (color.red * 255f).roundToInt().coerceIn(0, 255),
            (color.green * 255f).roundToInt().coerceIn(0, 255),
            (color.blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    /** Resolved tint color for a base card. OFF returns null. ACCENT uses the palette accent. */
    fun color(id: String?, accent: Color): Color? {
        val clean = clean(id)
        return when {
            clean == NONE -> null
            clean == ACCENT -> accent
            clean.startsWith(CUSTOM_PREFIX) -> customHex(clean)?.let { ThemeProfiles.parseColor(it) }
            else -> CyberAccents.color(clean)
        }
    }

    fun label(id: String): String {
        val clean = clean(id)
        return when {
            clean == NONE -> "OFF"
            clean == ACCENT -> "ACCENT"
            clean.startsWith(CUSTOM_PREFIX) -> "CUSTOM"
            else -> CyberAccents.label(clean)
        }
    }
}

/** Ready card looks for widgets and the desktop dock: an opacity and a tint pair. */
data class CardLook(val id: String, val label: String, val opacity: Float, val tint: String)

object CardLooks {
    val ALL: List<CardLook> = listOf(
        CardLook("clear", "CLEAR", 0f, WidgetTints.NONE),
        CardLook("glass", "GLASS", 0.6f, WidgetTints.NONE),
        CardLook("solid", "SOLID", 1f, WidgetTints.NONE),
        CardLook("holo", "HOLO", 1f, WidgetTints.ACCENT),
    )

    /** Returns the preset that matches the opacity and tint, or null for a custom look. */
    fun match(opacity: Float, tint: String): CardLook? {
        val cleanTint = WidgetTints.clean(tint)
        val cleanOpacity = opacity.coerceIn(0f, 1f)
        return ALL.firstOrNull { look ->
            kotlin.math.abs(look.opacity - cleanOpacity) < 0.005f && look.tint == cleanTint
        }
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
    /** Base card opacity, 0 clear to 1 solid. The default 1 keeps the solid glass window. */
    val backgroundOpacity: Float = 1f,
    /** Base card tint id for the hologram look. See [WidgetTints]. Only the base card changes. */
    val tint: String = WidgetTints.NONE,
    val borderEnabled: Boolean = true,
    val borderOpacity: Float = 1f,
    /** Custom corner radius in dp, or null for [DesktopWindows.DEFAULT_RADIUS_DP]. */
    val cornerRadiusDp: Float? = null,
)

/** Validation and JSON codec for desktop windows. Bad values fall back to safe clamped values. */
object DesktopWindows {
    const val MIN_SIZE = 0.28f
    const val MAX_Z = 99
    const val DEFAULT_RADIUS_DP = 18f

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
            backgroundOpacity = if (raw.backgroundOpacity.isFinite()) {
                raw.backgroundOpacity.coerceIn(0f, 1f)
            } else {
                1f
            },
            tint = WidgetTints.clean(raw.tint),
            borderEnabled = raw.borderEnabled,
            borderOpacity = raw.borderOpacity.takeIf { it.isFinite() }?.coerceIn(0.05f, 1f) ?: 1f,
            cornerRadiusDp = raw.cornerRadiusDp?.takeIf { it.isFinite() }?.coerceIn(0f, 40f),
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
            obj.put("backgroundOpacity", win.backgroundOpacity.toDouble())
            obj.put("tint", win.tint)
            obj.put("borderEnabled", win.borderEnabled)
            obj.put("borderOpacity", win.borderOpacity.toDouble())
            if (win.cornerRadiusDp != null) obj.put("cornerRadiusDp", win.cornerRadiusDp.toDouble())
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
            val radius = obj.optDouble("cornerRadiusDp", Double.NaN).toFloat()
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
                    backgroundOpacity = (obj.opt("backgroundOpacity") as? Number)
                        ?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f,
                    tint = obj.optString("tint", WidgetTints.NONE),
                    borderEnabled = obj.optBoolean("borderEnabled", true),
                    borderOpacity = obj.optDouble("borderOpacity", 1.0).toFloat(),
                    cornerRadiusDp = radius.takeIf { it.isFinite() },
                ),
            )
        }
        return clean(items)
    }
}

/**
 * One LYN widget placed on the desktop (Dex) surface. Position and size are fractions of the
 * desktop area, so a layout stays inside the screen after a rotation or a size change.
 * [variant] is a style for MUSIC or CLOCK; [text], [note] and [controls] hold the widget data;
 * [folderId], [packageName] and [activityName] pick the folder or app of a FOLDER or APP widget.
 */
data class DesktopWidget(
    val id: String,
    val type: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val variant: String? = null,
    val folderId: String? = null,
    val packageName: String? = null,
    val activityName: String? = null,
    val text: String? = null,
    val note: String? = null,
    val controls: String? = null,
    /** Alarm time "HH:MM" for a Cyber Glass ALARM widget. */
    val alarm: String? = null,
    /** Alarm on state for a Cyber Glass ALARM widget. */
    val alarmOn: Boolean = false,
    /** Locked widgets stay in place in desktop widget edit mode. */
    val locked: Boolean = false,
    /** Base card opacity, 0 clear to 1 solid. The default 0 keeps the widget clear. */
    val backgroundOpacity: Float = 0f,
    /** Base card tint id for the hologram look. See [WidgetTints]. Only the base card changes. */
    val tint: String = WidgetTints.NONE,
    val borderEnabled: Boolean = true,
    val borderOpacity: Float = 1f,
    val cornerRadiusDp: Float? = null,
)

/**
 * Rules and JSON codec for desktop widgets. A desktop widget is one of LYN's own HOME widget
 * types. APP SHORTCUT and FOLDER hold a picked app or HOME folder; HERO IMAGE stays on HOME.
 * Bad ids, unknown types, missing picks and out-of-range bounds are dropped or clamped, so
 * damaged saved data falls back to safe values and never crashes.
 */
object DesktopWidgets {
    const val MAX_WIDGETS = 8
    const val MIN_W = 0.16f
    const val MIN_H = 0.14f
    private const val MAX_ID = 40

    /** Types a desktop widget can use. HERO IMAGE needs HOME image data and stays there. */
    val TYPES: List<String> = listOf(
        BentoCardTypes.CLOCK,
        BentoCardTypes.BATTERY,
        BentoCardTypes.STORAGE,
        BentoCardTypes.MEMORY,
        BentoCardTypes.UPTIME,
        BentoCardTypes.CALENDAR,
        BentoCardTypes.NOTES,
        BentoCardTypes.CONTROL_PANEL,
        BentoCardTypes.MUSIC,
        BentoCardTypes.FOLDER,
        BentoCardTypes.APP,
    )

    fun cleanType(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf { it in TYPES || CyberWidgets.isType(it) }

    /** Default size in desktop fractions for a new widget of [type]. */
    fun defaultSize(type: String): Pair<Float, Float> {
        val clean = cleanType(type)
        if (clean != null && CyberWidgets.isType(clean)) return CyberWidgets.defaultSize(clean)
        return when (clean) {
            BentoCardTypes.MUSIC -> 0.32f to 0.34f
            BentoCardTypes.CALENDAR -> 0.30f to 0.42f
            BentoCardTypes.NOTES -> 0.28f to 0.28f
            BentoCardTypes.CONTROL_PANEL -> 0.34f to 0.32f
            BentoCardTypes.STORAGE -> 0.30f to 0.20f
            BentoCardTypes.CLOCK -> 0.26f to 0.24f
            BentoCardTypes.FOLDER -> 0.28f to 0.24f
            BentoCardTypes.APP -> 0.16f to 0.16f
            else -> 0.24f to 0.18f
        }
    }

    private fun cleanId(raw: String?): String? {
        val id = raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_ID } ?: return null
        if (!id.all { it.isLetterOrDigit() || it == '_' || it == '-' }) return null
        return id
    }

    private fun cleanPackage(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= 120 } ?: return null
        if (!value.all { it.isLetterOrDigit() || it == '.' || it == '_' }) return null
        return value
    }

    private fun cleanActivity(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= 200 } ?: return null
        if (value.any { it.isISOControl() }) return null
        return value
    }

    private fun cleanFolderId(raw: String?): String? =
        raw?.filterNot { it.isISOControl() }?.trim()?.take(80)?.ifEmpty { null }

    /** Desktop widgets with unique ids, known types and clamped bounds. Extras are dropped. */
    fun clean(raw: List<DesktopWidget>): List<DesktopWidget> {
        val out = ArrayList<DesktopWidget>()
        val seen = HashSet<String>()
        raw.take(MAX_WIDGETS * 2).forEach { item ->
            if (out.size >= MAX_WIDGETS) return@forEach
            val type = cleanType(item.type) ?: return@forEach
            var id = cleanId(item.id)
            if (id == null || id in seen) {
                var n = 1
                while (true) {
                    val candidate = "${type}_$n"
                    if (candidate !in seen) {
                        id = candidate
                        break
                    }
                    n += 1
                }
            }
            seen.add(id)
            val size = defaultSize(type)
            val w = item.w.takeIf { it.isFinite() }?.coerceIn(MIN_W, 0.9f) ?: size.first
            val h = item.h.takeIf { it.isFinite() }?.coerceIn(MIN_H, 0.9f) ?: size.second
            val maxX = (1f - w).coerceAtLeast(0f)
            val maxY = (1f - h).coerceAtLeast(0f)
            val x = item.x.takeIf { it.isFinite() }?.coerceIn(0f, maxX) ?: 0.03f.coerceAtMost(maxX)
            val y = item.y.takeIf { it.isFinite() }?.coerceIn(0f, maxY) ?: 0.03f.coerceAtMost(maxY)
            val folderId = if (type == BentoCardTypes.FOLDER) cleanFolderId(item.folderId) else null
            if (type == BentoCardTypes.FOLDER && folderId == null) return@forEach
            val packageName = if (type == BentoCardTypes.APP) cleanPackage(item.packageName) else null
            val activityName = if (type == BentoCardTypes.APP) cleanActivity(item.activityName) else null
            if (type == BentoCardTypes.APP && (packageName == null || activityName == null)) return@forEach
            val cyberType = CyberWidgets.isType(type)
            val variant = if (cyberType) {
                CyberWidgets.cleanVariant(type, item.variant)
            } else {
                BentoCardTypes.cleanVariant(type, item.variant)
                    .takeIf { it != BentoCardTypes.DEFAULT_VARIANT }
            }
            val alarm = if (type == CyberWidgets.CG_ALARM) CyberWidgets.cleanAlarm(item.alarm) else null
            val alarmOn = type == CyberWidgets.CG_ALARM && item.alarmOn
            out.add(
                DesktopWidget(
                    id = id,
                    type = type,
                    x = x,
                    y = y,
                    w = w,
                    h = h,
                    variant = variant,
                    folderId = folderId,
                    packageName = packageName,
                    activityName = activityName,
                    text = BentoLayouts.cleanNote(item.text),
                    note = BentoLayouts.cleanNoteJson(item.note),
                    controls = if (type == BentoCardTypes.CONTROL_PANEL) {
                        ControlTiles.encodeList(ControlTiles.decodeList(item.controls)).ifEmpty { null }
                    } else {
                        null
                    },
                    alarm = alarm,
                    alarmOn = alarmOn,
                    locked = item.locked,
                    backgroundOpacity = if (item.backgroundOpacity.isFinite()) {
                        item.backgroundOpacity.coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                    tint = WidgetTints.clean(item.tint),
                    borderEnabled = item.borderEnabled,
                    borderOpacity = item.borderOpacity.takeIf { it.isFinite() }?.coerceIn(0.05f, 1f) ?: 1f,
                    cornerRadiusDp = item.cornerRadiusDp?.takeIf { it.isFinite() }?.coerceIn(0f, 40f),
                ),
            )
        }
        return out
    }

    /** The same widget as a HOME bento card, so the HOME card views and dialogs can draw it. */
    fun toCard(widget: DesktopWidget): BentoCard = BentoCard(
        id = widget.id,
        type = widget.type,
        col = 0,
        row = 0,
        colSpan = 1,
        rowSpan = 1,
        variant = widget.variant,
        folderId = widget.folderId,
        packageName = widget.packageName,
        activityName = widget.activityName,
        text = widget.text,
        backgroundOpacity = widget.backgroundOpacity,
        tint = widget.tint,
        borderEnabled = widget.borderEnabled,
        borderOpacity = widget.borderOpacity,
        cornerRadiusDp = widget.cornerRadiusDp,
        controls = widget.controls,
        note = widget.note,
        alarm = widget.alarm,
        alarmOn = widget.alarmOn,
    )

    /**
     * Adds one widget of [type] at the first free spot on a coarse step grid. A FOLDER widget
     * needs [folderId]; an APP widget needs [packageName] and [activityName]. Returns null when
     * the list is full, the type or pick is bad, or no free spot is left.
     */
    fun added(
        current: List<DesktopWidget>,
        type: String,
        folderId: String? = null,
        packageName: String? = null,
        activityName: String? = null,
    ): List<DesktopWidget>? {
        val cleanType = cleanType(type) ?: return null
        val folder = if (cleanType == BentoCardTypes.FOLDER) cleanFolderId(folderId) ?: return null else null
        val pkg = if (cleanType == BentoCardTypes.APP) cleanPackage(packageName) ?: return null else null
        val act = if (cleanType == BentoCardTypes.APP) cleanActivity(activityName) ?: return null else null
        val base = clean(current)
        if (base.size >= MAX_WIDGETS) return null
        val (w, h) = defaultSize(cleanType)
        val spot = findSpot(base, w, h) ?: return null
        val used = base.map { it.id }.toHashSet()
        var n = 1
        var id = "${cleanType}_$n"
        while (id in used) {
            n += 1
            id = "${cleanType}_$n"
        }
        val widget = DesktopWidget(
            id = id,
            type = cleanType,
            x = spot.first,
            y = spot.second,
            w = w,
            h = h,
            variant = if (CyberWidgets.isType(cleanType)) CyberWidgets.defaultVariant(cleanType) else null,
            folderId = folder,
            packageName = pkg,
            activityName = act,
            text = if (cleanType == BentoCardTypes.NOTES || cleanType == CyberWidgets.CG_NOTES) "NEW NOTE" else null,
            controls = if (cleanType == BentoCardTypes.CONTROL_PANEL) {
                ControlTiles.encodeList(ControlTiles.DEFAULT)
            } else {
                null
            },
            alarm = if (cleanType == CyberWidgets.CG_ALARM) CyberWidgets.DEFAULT_ALARM else null,
            alarmOn = cleanType == CyberWidgets.CG_ALARM,
        )
        return base + widget
    }

    /** Copies the widget with [id] a little lower and to the right. Returns null when full or missing. */
    fun duplicate(current: List<DesktopWidget>, id: String): List<DesktopWidget>? {
        val base = clean(current)
        if (base.size >= MAX_WIDGETS) return null
        val source = base.firstOrNull { it.id == id } ?: return null
        val used = base.map { it.id }.toHashSet()
        var n = 1
        var newId = "${source.type}_$n"
        while (newId in used) {
            n += 1
            newId = "${source.type}_$n"
        }
        val x = (source.x + 0.04f).coerceIn(0f, (1f - source.w).coerceAtLeast(0f))
        val y = (source.y + 0.04f).coerceIn(0f, (1f - source.h).coerceAtLeast(0f))
        return clean(base + source.copy(id = newId, x = x, y = y, locked = false))
    }

    private fun findSpot(widgets: List<DesktopWidget>, w: Float, h: Float): Pair<Float, Float>? {
        for (row in 0..20) {
            for (col in 0..24) {
                val x = (0.03f + col * 0.04f).coerceAtMost(1f - w)
                val y = (0.03f + row * 0.04f).coerceAtMost(1f - h)
                val free = widgets.none { o ->
                    !(x + w <= o.x + 0.01f || o.x + o.w + 0.01f <= x ||
                        y + h <= o.y + 0.01f || o.y + o.h + 0.01f <= y)
                }
                if (free) return x to y
            }
        }
        return null
    }

    fun encode(widgets: List<DesktopWidget>): String {
        val arr = JSONArray()
        clean(widgets).forEach { win ->
            val obj = JSONObject()
            obj.put("id", win.id)
            obj.put("type", win.type)
            obj.put("x", win.x.toDouble())
            obj.put("y", win.y.toDouble())
            obj.put("w", win.w.toDouble())
            obj.put("h", win.h.toDouble())
            if (win.variant != null) obj.put("variant", win.variant)
            if (win.folderId != null) obj.put("folderId", win.folderId)
            if (win.packageName != null) obj.put("packageName", win.packageName)
            if (win.activityName != null) obj.put("activityName", win.activityName)
            if (win.text != null) obj.put("text", win.text)
            if (win.note != null) obj.put("note", win.note)
            if (win.controls != null) obj.put("controls", win.controls)
            if (win.alarm != null) obj.put("alarm", win.alarm)
            if (win.alarmOn) obj.put("alarmOn", true)
            if (win.locked) obj.put("locked", true)
            obj.put("backgroundOpacity", win.backgroundOpacity.toDouble())
            obj.put("tint", win.tint)
            obj.put("borderEnabled", win.borderEnabled)
            obj.put("borderOpacity", win.borderOpacity.toDouble())
            if (win.cornerRadiusDp != null) obj.put("cornerRadiusDp", win.cornerRadiusDp.toDouble())
            arr.put(obj)
        }
        return arr.toString()
    }

    /** Decodes saved desktop widgets. Missing or broken data falls back to no widgets. */
    fun decode(raw: String?): List<DesktopWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val items = ArrayList<DesktopWidget>()
        for (i in 0 until minOf(arr.length(), MAX_WIDGETS * 2)) {
            val obj = arr.optJSONObject(i) ?: continue
            val radius = obj.optDouble("cornerRadiusDp", Double.NaN).toFloat()
            items.add(
                DesktopWidget(
                    id = obj.optString("id", ""),
                    type = obj.optString("type", ""),
                    x = obj.optDouble("x", Double.NaN).toFloat(),
                    y = obj.optDouble("y", Double.NaN).toFloat(),
                    w = obj.optDouble("w", Double.NaN).toFloat(),
                    h = obj.optDouble("h", Double.NaN).toFloat(),
                    variant = obj.optString("variant", "").ifBlank { null },
                    folderId = obj.optString("folderId", "").ifBlank { null },
                    packageName = obj.optString("packageName", "").ifBlank { null },
                    activityName = obj.optString("activityName", "").ifBlank { null },
                    text = obj.optString("text", "").ifBlank { null },
                    note = obj.optString("note", "").ifBlank { null },
                    controls = obj.optString("controls", "").ifBlank { null },
                    alarm = obj.optString("alarm", "").ifBlank { null },
                    alarmOn = obj.optBoolean("alarmOn", false),
                    locked = obj.optBoolean("locked", false),
                    backgroundOpacity = (obj.opt("backgroundOpacity") as? Number)
                        ?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                        ?: if (obj.optBoolean("backgroundEnabled", false)) 1f else 0f,
                    tint = obj.optString("tint", WidgetTints.NONE),
                    borderEnabled = obj.optBoolean("borderEnabled", true),
                    borderOpacity = obj.optDouble("borderOpacity", 1.0).toFloat(),
                    cornerRadiusDp = radius.takeIf { it.isFinite() },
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
    /** Auto grid density: columns fit the screen width. */
    const val AUTO_GRID_COLUMNS = 0
    const val MIN_GRID_COLUMNS = 4
    /** Grid density choices: AUTO or a fixed column count. */
    val GRID_COLUMN_OPTIONS: List<Int> = listOf(AUTO_GRID_COLUMNS, 4, 5, 6, 7, MAX_COLS)

    /** Keeps AUTO or clamps a chosen column count to the supported range. */
    fun cleanGridColumns(value: Int): Int =
        if (value == AUTO_GRID_COLUMNS) AUTO_GRID_COLUMNS else value.coerceIn(MIN_GRID_COLUMNS, MAX_COLS)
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
