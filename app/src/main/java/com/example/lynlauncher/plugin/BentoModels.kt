package com.example.lynlauncher.plugin

import com.example.lynlauncher.cyberglass.CyberWidgets
import org.json.JSONArray
import org.json.JSONObject

/** Card types that can sit on the bento HOME grid. */
object BentoCardTypes {
    const val MUSIC = "music"
    const val HERO = "hero"
    const val CLOCK = "clock"
    const val BATTERY = "battery"
    const val STORAGE = "storage"
    const val FOLDER = "folder"
    const val APP = "app"
    const val CALENDAR = "calendar"
    const val NOTES = "notes"
    const val MEMORY = "memory"
    const val UPTIME = "uptime"
    const val CONTROL_PANEL = "control"

    const val DEFAULT_VARIANT = "default"
    const val MUSIC_VINYL = "vinyl"
    const val MUSIC_BLOCKY = "blocky"
    const val MUSIC_WAVY = "wavy"
    const val CLOCK_ANALOG = "analog"

    const val MAX_NOTE_CHARS = 1200

    val ALL: List<String> = listOf(
        MUSIC,
        HERO,
        CLOCK,
        BATTERY,
        STORAGE,
        FOLDER,
        APP,
        CALENDAR,
        NOTES,
        MEMORY,
        UPTIME,
        CONTROL_PANEL,
    ) + CyberWidgets.TYPES

    fun label(type: String): String = when {
        CyberWidgets.isType(type) -> CyberWidgets.label(type)
        type == MUSIC -> "MUSIC"
        type == HERO -> "HERO IMAGE"
        type == CLOCK -> "CLOCK"
        type == BATTERY -> "BATTERY"
        type == STORAGE -> "STORAGE"
        type == FOLDER -> "FOLDER"
        type == APP -> "APP SHORTCUT"
        type == CALENDAR -> "CALENDAR"
        type == NOTES -> "TEXT NOTE"
        type == MEMORY -> "MEMORY"
        type == UPTIME -> "UPTIME"
        type == CONTROL_PANEL -> "CONTROL PANEL"
        else -> type.uppercase()
    }

    /** Style variants for a card type. More than one entry gives the card a STYLE option. */
    fun variants(type: String): List<String> = when {
        CyberWidgets.isType(type) -> CyberWidgets.variants(type)
        type == MUSIC -> listOf(DEFAULT_VARIANT, MUSIC_VINYL, MUSIC_BLOCKY, MUSIC_WAVY)
        type == CLOCK -> listOf(DEFAULT_VARIANT, CLOCK_ANALOG)
        else -> listOf(DEFAULT_VARIANT)
    }

    fun hasVariants(type: String): Boolean = variants(type).size > 1

    /** Returns a known variant for the type, or the default variant. */
    fun cleanVariant(type: String, raw: String?): String {
        if (CyberWidgets.isType(type)) return CyberWidgets.cleanVariant(type, raw)
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in variants(type)) value else DEFAULT_VARIANT
    }

    fun variantLabel(type: String, variant: String?): String {
        if (CyberWidgets.isType(type)) return CyberWidgets.variantLabel(type, variant)
        val clean = cleanVariant(type, variant)
        return when {
            type == MUSIC && clean == MUSIC_VINYL -> "SPINNING RECORD"
            type == MUSIC && clean == MUSIC_BLOCKY -> "BLOCKY SOUND WAVE"
            type == MUSIC && clean == MUSIC_WAVY -> "WAVY SOUND WAVE"
            type == CLOCK && clean == CLOCK_ANALOG -> "ANALOG DIAL"
            type == CLOCK -> "DIGITAL"
            type == MUSIC -> "CLASSIC"
            else -> "DEFAULT"
        }
    }

    fun variantHint(type: String, variant: String?): String {
        if (CyberWidgets.isType(type)) return CyberWidgets.variantHint(type, variant)
        val clean = cleanVariant(type, variant)
        return when {
            type == MUSIC && clean == MUSIC_VINYL -> "ALBUM COVER ON A SPINNING RECORD"
            type == MUSIC && clean == MUSIC_BLOCKY -> "STEPS OF SOUND BARS WHILE PLAYING"
            type == MUSIC && clean == MUSIC_WAVY -> "FLOWING SOUND WAVE WHILE PLAYING"
            type == CLOCK && clean == CLOCK_ANALOG -> "HANDS ON A ROUND DIAL"
            type == MUSIC -> "ART, TITLE AND CONTROLS"
            type == CLOCK -> "BIG DIGITAL TIME"
            else -> "STANDARD STYLE"
        }
    }

    fun minCol(type: String): Int = when (type) {
        APP -> 1
        CONTROL_PANEL -> 2
        else -> 2
    }

    fun minRow(type: String): Int = when (type) {
        MUSIC, HERO, CALENDAR, CONTROL_PANEL,
        CyberWidgets.CG_MUSIC, CyberWidgets.CG_NOTES, CyberWidgets.CG_ALARM, CyberWidgets.CG_HUD -> 2
        else -> 1
    }

    fun maxCol(type: String): Int = when (type) {
        MUSIC, HERO, STORAGE, CALENDAR, CyberWidgets.CG_MUSIC, CyberWidgets.CG_HUD -> 6
        CLOCK, BATTERY, FOLDER, APP, NOTES, MEMORY, UPTIME, CONTROL_PANEL,
        CyberWidgets.CG_NOTES, CyberWidgets.CG_CLOCK, CyberWidgets.CG_ALARM -> 4
        else -> 6
    }

    fun maxRow(type: String): Int = when (type) {
        MUSIC -> 4
        CyberWidgets.CG_MUSIC, CyberWidgets.CG_NOTES, CyberWidgets.CG_ALARM, CyberWidgets.CG_HUD -> 4
        HERO -> 6
        FOLDER -> 3
        CALENDAR, NOTES, CONTROL_PANEL -> 4
        CLOCK, BATTERY, STORAGE, APP, MEMORY, UPTIME, CyberWidgets.CG_CLOCK -> 2
        else -> 4
    }

    /** Size used when a new card is added. Fits inside [columns]. */
    fun defaultSize(type: String, columns: Int): Pair<Int, Int> {
        val wantedW = when (type) {
            APP -> 1
            STORAGE -> 4
            CyberWidgets.CG_HUD -> 4
            else -> 2
        }
        val wantedH = when (type) {
            CALENDAR, NOTES, CONTROL_PANEL -> 2
            else -> minRow(type)
        }
        val minW = minCol(type).coerceAtMost(columns)
        val maxW = maxCol(type).coerceIn(minW, columns)
        val minH = minRow(type)
        val maxH = maxRow(type).coerceAtLeast(minH)
        return wantedW.coerceIn(minW, maxW) to wantedH.coerceIn(minH, maxH)
    }
}

/**
 * One card on the HOME bento grid, measured in grid cells.
 * [borderEnabled], [borderOpacity] and [cornerRadiusDp] are the saved look of this card only.
 * [controls] holds the chosen tiles of a CONTROL PANEL card, [note] holds the rich text note.
 */
data class BentoCard(
    val id: String,
    val type: String,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val folderId: String? = null,
    val packageName: String? = null,
    val activityName: String? = null,
    val variant: String? = null,
    val text: String? = null,
    /** Base card opacity, 0 clear to 1 solid. Negative follows the default for this card type. */
    val backgroundOpacity: Float = BACKGROUND_AUTO,
    /** Base card tint id for the hologram look. See [WidgetTints]. Only the base card changes. */
    val tint: String = WidgetTints.NONE,
    val borderEnabled: Boolean = true,
    val borderOpacity: Float = 1f,
    val cornerRadiusDp: Float? = null,
    val controls: String? = null,
    val note: String? = null,
    /** Alarm time "HH:MM" for a Cyber Glass ALARM card. */
    val alarm: String? = null,
    /** Alarm on state for a Cyber Glass ALARM card. */
    val alarmOn: Boolean = false,
) {
    companion object {
        /** Follow the default: clear for widgets, solid for APP and FOLDER cards. */
        const val BACKGROUND_AUTO = -1f
    }
}

/**
 * Rules, defaults, checks and JSON codec for the bento HOME grid.
 * Layouts are saved per screen class and orientation: phone or tablet, portrait or landscape.
 * Every read and write is clamped, so cards can never overlap or leave the columns.
 */
object BentoLayouts {
    const val PHONE_PORTRAIT = "phone_portrait"
    const val PHONE_LANDSCAPE = "phone_landscape"
    const val TABLET_PORTRAIT = "tablet_portrait"
    const val TABLET_LANDSCAPE = "tablet_landscape"

    val VARIANTS: List<String> = listOf(PHONE_PORTRAIT, PHONE_LANDSCAPE, TABLET_PORTRAIT, TABLET_LANDSCAPE)

    const val MIN_ROWS = 6
    const val MAX_ROWS = 24
    const val MAX_CARDS = 24

    fun variantFor(isTablet: Boolean, portrait: Boolean): String = when {
        isTablet && portrait -> TABLET_PORTRAIT
        isTablet -> TABLET_LANDSCAPE
        portrait -> PHONE_PORTRAIT
        else -> PHONE_LANDSCAPE
    }

    /** Phone gets 4 columns. Tablet gets 8 in portrait and 12 in landscape. */
    fun columns(variant: String): Int = when (variant) {
        TABLET_PORTRAIT -> 8
        TABLET_LANDSCAPE -> 12
        else -> 4
    }

    /** Default layout for a variant. Folder cards use the first two folders that exist. */
    fun defaults(variant: String, folders: List<FolderSpec>): List<BentoCard> {
        val folderIds = folders.map { it.id }.take(2)
        val list = ArrayList<BentoCard>()
        fun add(
            id: String,
            type: String,
            col: Int,
            row: Int,
            colSpan: Int,
            rowSpan: Int,
            folderId: String? = null,
        ) {
            list.add(
                BentoCard(
                    id = id,
                    type = type,
                    col = col,
                    row = row,
                    colSpan = colSpan,
                    rowSpan = rowSpan,
                    folderId = folderId,
                ),
            )
        }
        when (variant) {
            PHONE_LANDSCAPE -> {
                add("music", BentoCardTypes.MUSIC, 0, 0, 2, 2)
                add("hero", BentoCardTypes.HERO, 2, 0, 2, 2)
                add("clock", BentoCardTypes.CLOCK, 0, 2, 2, 1)
                add("battery", BentoCardTypes.BATTERY, 2, 2, 2, 1)
                add("storage", BentoCardTypes.STORAGE, 0, 3, 4, 1)
                add("folder_0", BentoCardTypes.FOLDER, 0, 4, 2, 1, folderIds.getOrNull(0))
                add("folder_1", BentoCardTypes.FOLDER, 2, 4, 2, 1, folderIds.getOrNull(1))
            }
            TABLET_PORTRAIT -> {
                add("music", BentoCardTypes.MUSIC, 0, 0, 4, 2)
                add("hero", BentoCardTypes.HERO, 4, 0, 4, 2)
                add("clock", BentoCardTypes.CLOCK, 0, 2, 2, 1)
                add("battery", BentoCardTypes.BATTERY, 2, 2, 2, 1)
                add("storage", BentoCardTypes.STORAGE, 4, 2, 4, 1)
                add("folder_0", BentoCardTypes.FOLDER, 0, 3, 4, 1, folderIds.getOrNull(0))
                add("folder_1", BentoCardTypes.FOLDER, 4, 3, 4, 1, folderIds.getOrNull(1))
            }
            TABLET_LANDSCAPE -> {
                add("music", BentoCardTypes.MUSIC, 0, 0, 4, 2)
                add("hero", BentoCardTypes.HERO, 4, 0, 4, 2)
                add("clock", BentoCardTypes.CLOCK, 8, 0, 2, 1)
                add("battery", BentoCardTypes.BATTERY, 10, 0, 2, 1)
                add("storage", BentoCardTypes.STORAGE, 8, 1, 4, 1)
                add("folder_0", BentoCardTypes.FOLDER, 0, 2, 6, 1, folderIds.getOrNull(0))
                add("folder_1", BentoCardTypes.FOLDER, 6, 2, 6, 1, folderIds.getOrNull(1))
            }
            else -> {
                add("music", BentoCardTypes.MUSIC, 0, 0, 4, 2)
                add("hero", BentoCardTypes.HERO, 0, 2, 2, 2)
                add("clock", BentoCardTypes.CLOCK, 2, 2, 2, 1)
                add("battery", BentoCardTypes.BATTERY, 2, 3, 2, 1)
                add("storage", BentoCardTypes.STORAGE, 0, 4, 4, 1)
                add("folder_0", BentoCardTypes.FOLDER, 0, 5, 2, 1, folderIds.getOrNull(0))
                add("folder_1", BentoCardTypes.FOLDER, 2, 5, 2, 1, folderIds.getOrNull(1))
            }
        }
        return normalize(list, columns(variant))
    }

    private fun cleanId(raw: String): String? {
        val clean = raw.trim()
            .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .take(32)
        return clean.ifEmpty { null }
    }

    /** Clamps type, spans, column and row. Returns null for a card with missing required data. */
    fun clamp(card: BentoCard, columns: Int): BentoCard? {
        if (card.type !in BentoCardTypes.ALL) return null
        if (card.type == BentoCardTypes.FOLDER && card.folderId.isNullOrBlank()) return null
        if (card.type == BentoCardTypes.APP && card.packageName.isNullOrBlank()) return null
        val minW = BentoCardTypes.minCol(card.type).coerceAtMost(columns)
        val maxW = BentoCardTypes.maxCol(card.type).coerceIn(minW, columns)
        val minH = BentoCardTypes.minRow(card.type)
        val maxH = BentoCardTypes.maxRow(card.type).coerceAtLeast(minH)
        val colSpan = card.colSpan.coerceIn(minW, maxW)
        val rowSpan = card.rowSpan.coerceIn(minH, maxH)
        val col = card.col.coerceIn(0, (columns - colSpan).coerceAtLeast(0))
        val row = card.row.coerceIn(0, (MAX_ROWS - rowSpan).coerceAtLeast(0))
        val variant = BentoCardTypes.cleanVariant(card.type, card.variant)
            .takeIf { it != BentoCardTypes.DEFAULT_VARIANT }
        val isNote = card.type == BentoCardTypes.NOTES || card.type == CyberWidgets.CG_NOTES
        val text = if (isNote) {
            cleanText(card.text.orEmpty().filterNot { it == '\r' }, BentoCardTypes.MAX_NOTE_CHARS)
        } else {
            null
        }
        val radius = card.cornerRadiusDp?.let { if (it.isFinite()) it.coerceIn(0f, 40f) else null }
        val borderOpacity = if (card.borderOpacity.isFinite()) card.borderOpacity.coerceIn(0f, 1f) else 1f
        val backgroundOpacity = if (card.backgroundOpacity.isFinite() && card.backgroundOpacity >= 0f) {
            card.backgroundOpacity.coerceIn(0f, 1f)
        } else {
            BentoCard.BACKGROUND_AUTO
        }
        val tint = WidgetTints.clean(card.tint)
        val controls = if (card.type == BentoCardTypes.CONTROL_PANEL) {
            ControlTiles.encodeList(ControlTiles.decodeList(card.controls)).ifEmpty { null }
        } else {
            null
        }
        val note = if (isNote) cleanNoteJson(card.note) else null
        val alarm = if (card.type == CyberWidgets.CG_ALARM) CyberWidgets.cleanAlarm(card.alarm) else null
        val alarmOn = card.type == CyberWidgets.CG_ALARM && card.alarmOn
        return card.copy(
            col = col,
            row = row,
            colSpan = colSpan,
            rowSpan = rowSpan,
            variant = variant,
            text = text,
            borderOpacity = borderOpacity,
            backgroundOpacity = backgroundOpacity,
            tint = tint,
            cornerRadiusDp = radius,
            controls = controls,
            note = note,
            alarm = alarm,
            alarmOn = alarmOn,
        )
    }

    fun overlaps(a: BentoCard, b: BentoCard): Boolean {
        if (a.id == b.id) return false
        return a.col < b.col + b.colSpan && b.col < a.col + a.colSpan &&
            a.row < b.row + b.rowSpan && b.row < a.row + a.rowSpan
    }

    fun overlapsAny(cards: List<BentoCard>, candidate: BentoCard): Boolean =
        cards.any { overlaps(it, candidate) }

    /** Clamps every card, makes ids unique and drops cards that overlap an earlier card. */
    fun normalize(input: List<BentoCard>, columns: Int): List<BentoCard> {
        val accepted = ArrayList<BentoCard>()
        val ids = HashSet<String>()
        for (raw in input) {
            if (accepted.size >= MAX_CARDS) break
            val base = clamp(raw, columns) ?: continue
            val stem = cleanId(base.id) ?: "card_${base.type}"
            var id = stem
            var n = 2
            while (!ids.add(id)) {
                id = "${stem}_$n"
                n += 1
                if (n > 999) break
            }
            val card = base.copy(id = id)
            if (overlapsAny(accepted, card)) continue
            accepted.add(card)
        }
        return accepted
    }

    fun newCardId(type: String, existing: List<BentoCard>): String {
        val used = existing.map { it.id }.toSet()
        var n = 1
        while (true) {
            val id = "${type}_$n"
            if (id !in used) return id
            n += 1
        }
    }

    /** First free rectangle, scanning row by row from the top. */
    fun findFreeSpot(cards: List<BentoCard>, colSpan: Int, rowSpan: Int, columns: Int): Pair<Int, Int>? {
        val probe = BentoCard(
            id = "__probe__",
            type = BentoCardTypes.CLOCK,
            col = 0,
            row = 0,
            colSpan = colSpan,
            rowSpan = rowSpan,
        )
        for (row in 0..(MAX_ROWS - rowSpan)) {
            for (col in 0..(columns - colSpan)) {
                if (cards.none { overlaps(it, probe.copy(col = col, row = row)) }) return col to row
            }
        }
        return null
    }

    fun encodeCard(card: BentoCard): JSONObject {
        val obj = JSONObject()
            .put("id", card.id)
            .put("type", card.type)
            .put("col", card.col)
            .put("row", card.row)
            .put("colSpan", card.colSpan)
            .put("rowSpan", card.rowSpan)
        card.folderId?.let { obj.put("folderId", it) }
        card.packageName?.let { obj.put("packageName", it) }
        card.activityName?.let { obj.put("activityName", it) }
        card.variant?.let { obj.put("variant", it) }
        card.text?.let { obj.put("text", it) }
        if (!card.borderEnabled) obj.put("border", false)
        if (card.borderOpacity != 1f) obj.put("borderOpacity", card.borderOpacity.toDouble())
        if (card.backgroundOpacity >= 0f) obj.put("backgroundOpacity", card.backgroundOpacity.toDouble())
        if (card.tint != WidgetTints.NONE) obj.put("tint", card.tint)
        card.cornerRadiusDp?.let { obj.put("cornerRadiusDp", it.toDouble()) }
        card.controls?.let { obj.put("controls", it) }
        card.note?.let { obj.put("note", it) }
        card.alarm?.let { obj.put("alarm", it) }
        if (card.alarmOn) obj.put("alarmOn", true)
        return obj
    }

    fun decodeCard(obj: JSONObject): BentoCard? {
        val type = obj.optString("type", "").lowercase()
        if (type !in BentoCardTypes.ALL) return null
        val folderId = cleanText(obj.optString("folderId", ""), 64)
        val packageName = cleanText(obj.optString("packageName", ""), 200)
        val activityName = cleanText(obj.optString("activityName", ""), 240)
        val variant = cleanText(obj.optString("variant", ""), 20)
        val text = cleanText(obj.optString("text", "").filterNot { it == '\r' }, BentoCardTypes.MAX_NOTE_CHARS)
        val borderEnabled = obj.optBoolean("border", true)
        val borderOpacity = (obj.opt("borderOpacity") as? Number)?.toFloat()?.takeIf { it.isFinite() }
            ?.coerceIn(0f, 1f) ?: 1f
        val backgroundOpacity = (obj.opt("backgroundOpacity") as? Number)?.toFloat()
            ?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: BentoCard.BACKGROUND_AUTO
        val tint = WidgetTints.clean(obj.optString("tint", WidgetTints.NONE))
        val cornerRadiusDp = (obj.opt("cornerRadiusDp") as? Number)?.toFloat()?.takeIf { it.isFinite() }
            ?.coerceIn(0f, 40f)
        val controls = if (type == BentoCardTypes.CONTROL_PANEL) {
            ControlTiles.encodeList(ControlTiles.decodeList(obj.optString("controls", ""))).ifEmpty { null }
        } else {
            null
        }
        val isNote = type == BentoCardTypes.NOTES || type == CyberWidgets.CG_NOTES
        val note = if (isNote) cleanNoteJson(obj.optString("note", "")) else null
        val alarm = obj.optString("alarm", "").ifBlank { null }
        val alarmOn = obj.optBoolean("alarmOn", false)
        return BentoCard(
            id = obj.optString("id", ""),
            type = type,
            col = obj.optInt("col", 0),
            row = obj.optInt("row", 0),
            colSpan = obj.optInt("colSpan", 1),
            rowSpan = obj.optInt("rowSpan", 1),
            folderId = folderId,
            packageName = packageName,
            activityName = activityName,
            variant = variant,
            text = text,
            backgroundOpacity = backgroundOpacity,
            tint = tint,
            borderEnabled = borderEnabled,
            borderOpacity = borderOpacity,
            cornerRadiusDp = cornerRadiusDp,
            controls = controls,
            note = note,
            alarm = alarm,
            alarmOn = alarmOn,
        )
    }

    fun encode(layouts: Map<String, List<BentoCard>>): JSONObject {
        val root = JSONObject()
        for (variant in VARIANTS) {
            val cards = layouts[variant] ?: continue
            val arr = JSONArray()
            for (card in cards) {
                arr.put(encodeCard(card))
            }
            root.put(variant, arr)
        }
        return root
    }

    fun decode(root: JSONObject?): Map<String, List<BentoCard>> {
        if (root == null) return emptyMap()
        val result = LinkedHashMap<String, List<BentoCard>>()
        for (variant in VARIANTS) {
            val arr = root.optJSONArray(variant) ?: continue
            val raw = ArrayList<BentoCard>()
            val count = minOf(arr.length(), MAX_CARDS * 2)
            for (i in 0 until count) {
                val obj = arr.optJSONObject(i) ?: continue
                raw.add(decodeCard(obj) ?: continue)
            }
            result[variant] = normalize(raw, columns(variant))
        }
        return result
    }

    fun decodePrefs(raw: String?): Map<String, List<BentoCard>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decode(root)
    }

    private fun cleanText(raw: String, max: Int): String? =
        raw.filterNot { it.isISOControl() }.trim().take(max).ifEmpty { null }

    /** Note text from a card, cleaned and clamped. */
    fun cleanNote(raw: String?): String? = cleanText((raw ?: "").filterNot { it == '\r' }, BentoCardTypes.MAX_NOTE_CHARS)

    /** Rich note JSON from a card, cleaned and clamped. Bad data becomes null. */
    fun cleanNoteJson(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || !text.startsWith("{")) return null
        return NoteDocs.normalize(NoteDocs.decode(text) ?: return null).let { NoteDocs.encode(it) }
            .take(NoteDocs.MAX_JSON)
    }
}

/** One HOME page. Each page keeps its own cards, so apps, folder cards and widgets stay on it. */
data class HomePage(
    val id: String,
    val cards: List<BentoCard>,
)

/** HOME page swipe direction. */
object HomeOrientations {
    const val HORIZONTAL = "horizontal"
    const val VERTICAL = "vertical"

    val ALL: List<String> = listOf(HORIZONTAL, VERTICAL)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: HORIZONTAL

    fun label(id: String): String = if (clean(id) == VERTICAL) "VERTICAL" else "HORIZONTAL"
}

/**
 * Saved HOME pages per layout variant, with legacy migration.
 * Old single-page layouts (`bento` / prefs `bento_layouts`) load as page 1, so saved layouts keep working.
 */
object BentoPages {
    const val MAX_PAGES = 8
    const val FIRST_PAGE_ID = "page_1"
    private val PAGE_ID = Regex("^[a-z0-9_]{1,16}$")

    fun defaultPages(variant: String, folders: List<FolderSpec>): List<HomePage> =
        listOf(HomePage(FIRST_PAGE_ID, BentoLayouts.defaults(variant, folders)))

    fun cleanPageId(raw: String?): String? = raw?.trim()?.takeIf { PAGE_ID.matches(it) }

    fun newPageId(existing: List<HomePage>): String {
        val used = existing.map { it.id }.toSet()
        var n = 1
        while (n <= MAX_PAGES * 2) {
            val id = "page_$n"
            if (id !in used) return id
            n += 1
        }
        return "page_${System.currentTimeMillis() % 100000}"
    }

    fun encode(pages: Map<String, List<HomePage>>): JSONObject {
        val root = JSONObject()
        for (variant in BentoLayouts.VARIANTS) {
            val list = pages[variant] ?: continue
            val arr = JSONArray()
            list.take(MAX_PAGES).forEach { page ->
                val obj = JSONObject()
                obj.put("id", page.id)
                val cards = JSONArray()
                page.cards.forEach { cards.put(BentoLayouts.encodeCard(it)) }
                obj.put("cards", cards)
                arr.put(obj)
            }
            root.put(variant, arr)
        }
        return root
    }

    fun decode(
        root: JSONObject?,
        legacy: Map<String, List<BentoCard>> = emptyMap(),
    ): Map<String, List<HomePage>> {
        val result = LinkedHashMap<String, List<HomePage>>()
        if (root != null) {
            for (variant in BentoLayouts.VARIANTS) {
                val arr = root.optJSONArray(variant) ?: continue
                val columns = BentoLayouts.columns(variant)
                val pages = ArrayList<HomePage>()
                val usedIds = HashSet<String>()
                val usedCards = HashSet<String>()
                for (i in 0 until minOf(arr.length(), MAX_PAGES)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    var id = cleanPageId(obj.optString("id", "")) ?: "page_${i + 1}"
                    var n = 2
                    while (!usedIds.add(id)) {
                        id = "page_${i + 1}_$n"
                        n += 1
                    }
                    val raw = ArrayList<BentoCard>()
                    val cards = obj.optJSONArray("cards")
                    if (cards != null) {
                        for (j in 0 until minOf(cards.length(), BentoLayouts.MAX_CARDS * 2)) {
                            val cardObj = cards.optJSONObject(j) ?: continue
                            raw.add(BentoLayouts.decodeCard(cardObj) ?: continue)
                        }
                    }
                    // Card ids must stay unique across pages, so hero images and edits stay on the right card.
                    val clean = BentoLayouts.normalize(raw, columns).map { card ->
                        var cardId = card.id
                        var c = 2
                        while (!usedCards.add(cardId)) {
                            cardId = "${card.id}_$c"
                            c += 1
                        }
                        if (cardId == card.id) card else card.copy(id = cardId)
                    }
                    pages.add(HomePage(id, clean))
                }
                if (pages.isNotEmpty()) result[variant] = pages
            }
        }
        // Migrate old single-page layouts for variants with no saved pages yet.
        for (variant in BentoLayouts.VARIANTS) {
            if (result.containsKey(variant)) continue
            val old = legacy[variant] ?: continue
            result[variant] = listOf(HomePage(FIRST_PAGE_ID, old))
        }
        return result
    }

    fun decodePrefs(raw: String?): Map<String, List<HomePage>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decode(root)
    }

    /** First page of each variant, encoded in the old layout format for older backups. */
    fun firstPages(pages: Map<String, List<HomePage>>): Map<String, List<BentoCard>> {
        val out = LinkedHashMap<String, List<BentoCard>>()
        pages.forEach { (variant, list) ->
            list.firstOrNull()?.let { out[variant] = it.cards }
        }
        return out
    }

    fun allCards(pages: List<HomePage>): List<BentoCard> = pages.flatMap { it.cards }
}

/**
 * Hero card images, keyed by "layoutVariant:cardId". Each HERO card has its own file,
 * so two hero cards on the same layout can show different images.
 */
object HeroArts {
    private val KEY_PATTERN = Regex("^[a-z_]{1,24}:[A-Za-z0-9_-]{1,32}$")

    /** Returns the key when it is safe for a card, otherwise null. */
    fun cleanKey(raw: String?): String? = raw?.trim()?.takeIf { KEY_PATTERN.matches(it) }

    fun key(layoutVariant: String, cardId: String): String = "$layoutVariant:$cardId"

    /** File name inside app storage for one hero card. */
    fun fileName(key: String): String = "hero_" + key.replace(':', '_')

    fun encode(arts: Map<String, String>): JSONObject {
        val root = JSONObject()
        for ((key, path) in arts) {
            val safeKey = cleanKey(key) ?: continue
            val safePath = cleanPath(path) ?: continue
            root.put(safeKey, safePath)
        }
        return root
    }

    fun decode(root: JSONObject?): Map<String, String> {
        if (root == null) return emptyMap()
        val result = LinkedHashMap<String, String>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = cleanKey(keys.next()) ?: continue
            val path = cleanPath(root.optString(key, "")) ?: continue
            result[key] = path
        }
        return result
    }

    fun decodePrefs(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return decode(root)
    }

    private fun cleanPath(raw: String): String? =
        raw.filterNot { it.isISOControl() }.trim().take(400).ifEmpty { null }
}
