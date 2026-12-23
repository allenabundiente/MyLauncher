package com.example.rigellauncher.plugin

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

    const val DEFAULT_VARIANT = "default"
    const val MUSIC_VINYL = "vinyl"
    const val MUSIC_BLOCKY = "blocky"
    const val MUSIC_WAVY = "wavy"
    const val CLOCK_ANALOG = "analog"

    const val MAX_NOTE_CHARS = 600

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
    )

    fun label(type: String): String = when (type) {
        MUSIC -> "MUSIC"
        HERO -> "HERO IMAGE"
        CLOCK -> "CLOCK"
        BATTERY -> "BATTERY"
        STORAGE -> "STORAGE"
        FOLDER -> "FOLDER"
        APP -> "APP SHORTCUT"
        CALENDAR -> "CALENDAR"
        NOTES -> "TEXT NOTE"
        MEMORY -> "MEMORY"
        UPTIME -> "UPTIME"
        else -> type.uppercase()
    }

    /** Style variants for a card type. More than one entry gives the card a STYLE option. */
    fun variants(type: String): List<String> = when (type) {
        MUSIC -> listOf(DEFAULT_VARIANT, MUSIC_VINYL, MUSIC_BLOCKY, MUSIC_WAVY)
        CLOCK -> listOf(DEFAULT_VARIANT, CLOCK_ANALOG)
        else -> listOf(DEFAULT_VARIANT)
    }

    fun hasVariants(type: String): Boolean = variants(type).size > 1

    /** Returns a known variant for the type, or the default variant. */
    fun cleanVariant(type: String, raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in variants(type)) value else DEFAULT_VARIANT
    }

    fun variantLabel(type: String, variant: String?): String {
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
        else -> 2
    }

    fun minRow(type: String): Int = when (type) {
        MUSIC, HERO, CALENDAR -> 2
        else -> 1
    }

    fun maxCol(type: String): Int = when (type) {
        MUSIC, HERO, STORAGE, CALENDAR -> 6
        CLOCK, BATTERY, FOLDER, APP, NOTES, MEMORY, UPTIME -> 4
        else -> 6
    }

    fun maxRow(type: String): Int = when (type) {
        MUSIC -> 4
        HERO -> 6
        FOLDER -> 3
        CALENDAR, NOTES -> 4
        CLOCK, BATTERY, STORAGE, APP, MEMORY, UPTIME -> 2
        else -> 4
    }

    /** Size used when a new card is added. Fits inside [columns]. */
    fun defaultSize(type: String, columns: Int): Pair<Int, Int> {
        val wantedW = when (type) {
            APP -> 1
            STORAGE -> 4
            else -> 2
        }
        val wantedH = when (type) {
            CALENDAR, NOTES -> 2
            else -> minRow(type)
        }
        val minW = minCol(type).coerceAtMost(columns)
        val maxW = maxCol(type).coerceIn(minW, columns)
        val minH = minRow(type)
        val maxH = maxRow(type).coerceAtLeast(minH)
        return wantedW.coerceIn(minW, maxW) to wantedH.coerceIn(minH, maxH)
    }
}

/** One card on the HOME bento grid, measured in grid cells. */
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
)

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
        val text = if (card.type == BentoCardTypes.NOTES) {
            cleanText(card.text.orEmpty().filterNot { it == '\r' }, BentoCardTypes.MAX_NOTE_CHARS)
        } else {
            null
        }
        return card.copy(
            col = col,
            row = row,
            colSpan = colSpan,
            rowSpan = rowSpan,
            variant = variant,
            text = text,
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

    fun encode(layouts: Map<String, List<BentoCard>>): JSONObject {
        val root = JSONObject()
        for (variant in VARIANTS) {
            val cards = layouts[variant] ?: continue
            val arr = JSONArray()
            for (card in cards) {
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
                arr.put(obj)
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
                val type = obj.optString("type", "").lowercase()
                if (type !in BentoCardTypes.ALL) continue
                val folderId = cleanText(obj.optString("folderId", ""), 64)
                val packageName = cleanText(obj.optString("packageName", ""), 200)
                val activityName = cleanText(obj.optString("activityName", ""), 240)
                val variant = cleanText(obj.optString("variant", ""), 20)
                val text = cleanText(obj.optString("text", "").filterNot { it == '\r' }, BentoCardTypes.MAX_NOTE_CHARS)
                raw.add(
                    BentoCard(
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
                    ),
                )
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
