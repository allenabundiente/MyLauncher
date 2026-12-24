package com.example.lynlauncher.plugin

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import org.json.JSONArray
import org.json.JSONObject

/** Font choices for a rich text note. */
object NoteFonts {
    const val MONO = "mono"
    const val SERIF = "serif"
    const val SANS = "sans"

    val ALL: List<String> = listOf(MONO, SERIF, SANS)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: MONO

    fun label(id: String): String = when (clean(id)) {
        SERIF -> "SERIF"
        SANS -> "SANS"
        else -> "MONO"
    }

    fun family(id: String): FontFamily = when (clean(id)) {
        SERIF -> FontFamily.Serif
        SANS -> FontFamily.SansSerif
        else -> FontFamily.Monospace
    }
}

/** Text alignment of a rich note. */
object NoteAligns {
    const val LEFT = "left"
    const val CENTER = "center"
    const val RIGHT = "right"
    const val JUSTIFY = "justify"

    val ALL: List<String> = listOf(LEFT, CENTER, RIGHT, JUSTIFY)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: LEFT

    fun label(id: String): String = when (clean(id)) {
        CENTER -> "CENTER"
        RIGHT -> "RIGHT"
        JUSTIFY -> "JUSTIFY"
        else -> "LEFT"
    }

    fun align(id: String): TextAlign = when (clean(id)) {
        CENTER -> TextAlign.Center
        RIGHT -> TextAlign.End
        JUSTIFY -> TextAlign.Justify
        else -> TextAlign.Start
    }
}

/** Optional header style of a rich note. */
object NoteHeaders {
    const val NONE = "none"
    const val H1 = "h1"
    const val H2 = "h2"
    const val H3 = "h3"

    val ALL: List<String> = listOf(NONE, H1, H2, H3)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: NONE

    fun label(id: String): String = when (clean(id)) {
        H1 -> "H1"
        H2 -> "H2"
        H3 -> "H3"
        else -> "NONE"
    }

    /** Font size in sp for the chosen header type. */
    fun sizeSp(id: String): Float = when (clean(id)) {
        H1 -> 21f
        H2 -> 17f
        H3 -> 14f
        else -> 0f
    }
}

/** Text color choices for a rich note. */
object NoteColors {
    const val DEFAULT: String = "#00000000"

    val ALL: List<String> = listOf(
        "#F4EFE4",
        "#1A1715",
        "#F5BE6B",
        "#E57E57",
        "#EC5E68",
        "#8BE9FF",
        "#B4FF5C",
        "#B36BFF",
    )
}

/** One run of body text with its style. */
data class NoteSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
)

/** One checklist line. */
data class NoteItem(
    val text: String,
    val checked: Boolean = false,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
)

/** Full content and style of a rich text note. */
data class NoteDoc(
    val font: String = NoteFonts.MONO,
    val colorHex: String? = null,
    val header: String = NoteHeaders.NONE,
    val headerText: String = "",
    val align: String = NoteAligns.LEFT,
    val spans: List<NoteSpan> = listOf(NoteSpan("")),
    val items: List<NoteItem> = emptyList(),
) {
    val isEmpty: Boolean
        get() = headerText.isBlank() && spans.all { it.text.isEmpty() } && items.isEmpty()
}

/** JSON codec and limits for rich notes. Every read is clamped, so bad data falls back safely. */
object NoteDocs {
    const val MAX_CHARS = 1200
    const val MAX_ITEMS = 24
    const val MAX_JSON = 16_000
    private val HEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

    fun cleanColor(raw: String?): String? {
        val value = raw?.trim() ?: return null
        if (!HEX.matches(value)) return null
        return value.uppercase()
    }

    fun cleanText(raw: String, max: Int): String =
        raw.filterNot { it.isISOControl() && it != '\n' }.take(max)

    /** Merges neighbor spans that share the same style and drops empty ones. */
    fun normalize(doc: NoteDoc): NoteDoc {
        val spans = ArrayList<NoteSpan>()
        var budget = MAX_CHARS
        for (span in doc.spans) {
            if (budget <= 0) break
            val text = cleanText(span.text, budget)
            if (text.isEmpty()) continue
            budget -= text.length
            val last = spans.lastOrNull()
            if (last != null && last.bold == span.bold && last.italic == span.italic && last.underline == span.underline) {
                spans[spans.lastIndex] = last.copy(text = last.text + text)
            } else {
                spans.add(NoteSpan(text, span.bold, span.italic, span.underline))
            }
        }
        if (spans.isEmpty()) spans.add(NoteSpan(""))
        val items = doc.items.take(MAX_ITEMS).map { item ->
            item.copy(text = cleanText(item.text, 120))
        }
        return doc.copy(
            font = NoteFonts.clean(doc.font),
            colorHex = cleanColor(doc.colorHex),
            header = NoteHeaders.clean(doc.header),
            headerText = cleanText(doc.headerText, 80).replace('\n', ' '),
            align = NoteAligns.clean(doc.align),
            spans = spans,
            items = items,
        )
    }

    /** Plain text saved in the card text field, so older app versions can still show the note. */
    fun plain(doc: NoteDoc): String {
        val clean = normalize(doc)
        val out = StringBuilder()
        if (clean.header != NoteHeaders.NONE && clean.headerText.isNotBlank()) {
            out.append(clean.headerText.uppercase()).append('\n')
        }
        val body = clean.spans.joinToString("") { it.text }
        if (body.isNotBlank()) out.append(body).append('\n')
        clean.items.forEach { item ->
            out.append(if (item.checked) "[x] " else "[ ] ").append(item.text).append('\n')
        }
        return out.toString().trim().take(BentoCardTypes.MAX_NOTE_CHARS)
    }

    /** Reads the rich note from the card. Old cards with plain text become one body paragraph. */
    fun fromCard(plainText: String?, noteJson: String?): NoteDoc {
        val decoded = decode(noteJson)
        if (decoded != null) return decoded
        val body = BentoLayouts.cleanNote(plainText).orEmpty()
        return NoteDoc(spans = listOf(NoteSpan(body)))
    }

    fun encode(doc: NoteDoc): String {
        val clean = normalize(doc)
        val root = JSONObject()
        root.put("font", clean.font)
        clean.colorHex?.let { root.put("color", it) }
        root.put("header", clean.header)
        if (clean.headerText.isNotBlank()) root.put("headerText", clean.headerText)
        root.put("align", clean.align)
        val spanArr = JSONArray()
        clean.spans.forEach { span ->
            val obj = JSONObject()
            obj.put("t", span.text)
            if (span.bold) obj.put("b", true)
            if (span.italic) obj.put("i", true)
            if (span.underline) obj.put("u", true)
            spanArr.put(obj)
        }
        root.put("spans", spanArr)
        val itemArr = JSONArray()
        clean.items.forEach { item ->
            val obj = JSONObject()
            obj.put("t", item.text)
            if (item.checked) obj.put("c", true)
            if (item.bold) obj.put("b", true)
            if (item.italic) obj.put("i", true)
            if (item.underline) obj.put("u", true)
            itemArr.put(obj)
        }
        root.put("items", itemArr)
        return root.toString().take(MAX_JSON)
    }

    fun decode(raw: String?): NoteDoc? {
        if (raw.isNullOrBlank()) return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val spans = ArrayList<NoteSpan>()
        val spanArr = root.optJSONArray("spans")
        if (spanArr != null) {
            for (i in 0 until minOf(spanArr.length(), 200)) {
                val obj = spanArr.optJSONObject(i) ?: continue
                spans.add(
                    NoteSpan(
                        text = obj.optString("t", ""),
                        bold = obj.optBoolean("b", false),
                        italic = obj.optBoolean("i", false),
                        underline = obj.optBoolean("u", false),
                    ),
                )
            }
        }
        val items = ArrayList<NoteItem>()
        val itemArr = root.optJSONArray("items")
        if (itemArr != null) {
            for (i in 0 until minOf(itemArr.length(), MAX_ITEMS)) {
                val obj = itemArr.optJSONObject(i) ?: continue
                items.add(
                    NoteItem(
                        text = obj.optString("t", ""),
                        checked = obj.optBoolean("c", false),
                        bold = obj.optBoolean("b", false),
                        italic = obj.optBoolean("i", false),
                        underline = obj.optBoolean("u", false),
                    ),
                )
            }
        }
        val doc = NoteDoc(
            font = NoteFonts.clean(root.optString("font", NoteFonts.MONO)),
            colorHex = cleanColor(root.optString("color", "")),
            header = NoteHeaders.clean(root.optString("header", NoteHeaders.NONE)),
            headerText = root.optString("headerText", ""),
            align = NoteAligns.clean(root.optString("align", NoteAligns.LEFT)),
            spans = spans.ifEmpty { listOf(NoteSpan("")) },
            items = items,
        )
        return normalize(doc)
    }
}
