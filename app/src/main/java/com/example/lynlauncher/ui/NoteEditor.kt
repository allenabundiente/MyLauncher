package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.NoteAligns
import com.example.lynlauncher.plugin.NoteColors
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.plugin.NoteFonts
import com.example.lynlauncher.plugin.NoteHeaders
import com.example.lynlauncher.plugin.NoteItem
import com.example.lynlauncher.plugin.NoteSpan
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

private data class CharStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
)

private fun expandSpans(spans: List<NoteSpan>): Pair<String, List<CharStyle>> {
    val text = StringBuilder()
    val styles = ArrayList<CharStyle>(spans.sumOf { it.text.length })
    spans.forEach { span ->
        val style = CharStyle(span.bold, span.italic, span.underline)
        span.text.forEach { ch ->
            text.append(ch)
            styles.add(style)
        }
    }
    if (styles.isEmpty()) {
        text.append(' ')
        styles.add(CharStyle())
        text.setLength(0)
    }
    return text.toString() to styles
}

private fun compressChars(text: String, styles: List<CharStyle>): List<NoteSpan> {
    if (text.isEmpty()) return listOf(NoteSpan(""))
    val out = ArrayList<NoteSpan>()
    val sb = StringBuilder()
    var current = styles.firstOrNull() ?: CharStyle()
    fun flush() {
        if (sb.isNotEmpty()) {
            out.add(NoteSpan(sb.toString(), current.bold, current.italic, current.underline))
            sb.setLength(0)
        }
    }
    for (i in text.indices) {
        val style = styles.getOrElse(i) { CharStyle() }
        if (style != current) {
            flush()
            current = style
        }
        sb.append(text[i])
    }
    flush()
    return out.ifEmpty { listOf(NoteSpan("")) }
}

/** Applies an edit (insert, delete, replace) and keeps styles of unchanged characters. */
private fun editChars(
    oldText: String,
    oldStyles: List<CharStyle>,
    newText: String,
    typing: CharStyle,
): Pair<String, List<CharStyle>> {
    if (newText == oldText) return oldText to oldStyles
    var prefix = 0
    while (prefix < oldText.length && prefix < newText.length && oldText[prefix] == newText[prefix]) prefix++
    var suffix = 0
    while (suffix < oldText.length - prefix && suffix < newText.length - prefix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) suffix++
    val oldEnd = oldText.length - suffix
    val insertedLen = newText.length - prefix - suffix
    val styles = ArrayList<CharStyle>(newText.length)
    for (i in 0 until prefix) styles.add(oldStyles.getOrElse(i) { CharStyle() })
    repeat(insertedLen.coerceAtLeast(0)) { styles.add(typing) }
    for (i in oldEnd until oldText.length) styles.add(oldStyles.getOrElse(i) { CharStyle() })
    while (styles.size < newText.length) styles.add(typing)
    while (styles.size > newText.length) styles.removeAt(styles.lastIndex)
    return newText.take(NoteDocs.MAX_CHARS) to styles.take(NoteDocs.MAX_CHARS)
}

private fun AnnotatedString.Builder.appendStyled(text: String, bold: Boolean, italic: Boolean, underline: Boolean) {
    if (text.isEmpty()) return
    withStyle(
        SpanStyle(
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (underline) TextDecoration.Underline else null,
        ),
    ) { append(text) }
}

fun noteBodyAnnotated(spans: List<NoteSpan>): AnnotatedString = buildAnnotatedString {
    spans.forEach { span -> appendStyled(span.text, span.bold, span.italic, span.underline) }
}

fun noteItemAnnotated(item: NoteItem): AnnotatedString = buildAnnotatedString {
    appendStyled(item.text, item.bold, item.italic, item.underline)
}

/** Rich note editor: font, color, header, alignment, text styles and checklists. */
@Composable
fun NoteEditorDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onSave: (NoteDoc) -> Unit,
) {
    val palette = LocalLynPalette.current
    val dialogRadius = LocalLynGeometry.current.cardRadiusDp.dp
    val initial = remember(card.id, card.note, card.text) { NoteDocs.fromCard(card.text, card.note) }
    val initialChars = remember(initial) { expandSpans(initial.spans) }

    var font by remember(initial) { mutableStateOf(initial.font) }
    var colorHex by remember(initial) { mutableStateOf(initial.colorHex) }
    var header by remember(initial) { mutableStateOf(initial.header) }
    var headerText by remember(initial) { mutableStateOf(initial.headerText) }
    var align by remember(initial) { mutableStateOf(initial.align) }
    var bodyText by remember(initial) { mutableStateOf(initialChars.first) }
    var styles by remember(initial) { mutableStateOf(initialChars.second) }
    var selection by remember(initial) { mutableStateOf(androidx.compose.ui.text.TextRange(bodyText.length)) }
    var typing by remember(initial) { mutableStateOf(CharStyle()) }
    var items by remember(initial) { mutableStateOf(initial.items) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val initialDoc = remember(initial) { NoteDocs.normalize(initial) }
    val draftDoc = NoteDoc(
        font = font,
        colorHex = colorHex,
        header = header,
        headerText = headerText,
        align = align,
        spans = compressChars(bodyText, styles),
        items = items.map { it.copy(text = it.text.replace("\n", " ").take(120)) }
            .filter { it.text.isNotBlank() || it.checked },
    )
    val dirty = NoteDocs.normalize(draftDoc) != initialDoc
    // Closing with unsaved changes asks first, so edits are never dropped by accident.
    val requestClose: () -> Unit = { if (dirty) confirmDiscard = true else onDismiss() }
    val clearAll: () -> Unit = {
        bodyText = ""
        styles = emptyList()
        headerText = ""
        items = emptyList()
        typing = CharStyle()
    }

    val spans = remember(bodyText, styles) { compressChars(bodyText, styles) }
    val transformation = remember(spans) {
        VisualTransformation { _ ->
            TransformedText(noteBodyAnnotated(spans), OffsetMapping.Identity)
        }
    }
    val noteColor = colorHex?.let { ThemeProfiles.parseColor(it) } ?: palette.textOnDark

    Dialog(onDismissRequest = { requestClose() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog { requestClose() }
                .glass(palette.surfaceContrast, RoundedCornerShape(dialogRadius), blur = false)
                .padding(14.dp)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NOTE",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = requestClose)
            }
            Spacer(Modifier.height(10.dp))

            NoteLabel("FONT")
            NoteChipRow {
                NoteFonts.ALL.forEach { id ->
                    NoteChip(NoteFonts.label(id), selected = font == id, color = palette.accentCoral) { font = id }
                }
            }
            Spacer(Modifier.height(10.dp))

            NoteLabel("TEXT COLOR")
            NoteChipRow {
                NoteChip("AUTO", selected = colorHex == null, color = palette.accentCoral) { colorHex = null }
                NoteColors.ALL.forEach { hex ->
                    val swatch = ThemeProfiles.parseColor(hex) ?: Color.White
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .navFocus(CircleShape)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (colorHex?.uppercase() == hex.uppercase()) 2.dp else 1.dp,
                                color = if (colorHex?.uppercase() == hex.uppercase()) palette.accentAmber else palette.surfaceSecondary.copy(alpha = 0.5f),
                                shape = CircleShape,
                            )
                            .semantics {
                                contentDescription = "Text color $hex"
                                selected = colorHex?.uppercase() == hex.uppercase()
                            }
                            .navClickable(onClickLabel = "Text color $hex") { colorHex = hex },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            NoteLabel("HEADER")
            NoteChipRow {
                NoteHeaders.ALL.forEach { id ->
                    NoteChip(NoteHeaders.label(id), selected = header == id, color = palette.accentAmber) { header = id }
                }
            }
            if (header != NoteHeaders.NONE) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceSecondary.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (headerText.isEmpty()) {
                        Text(
                            text = "HEADER TEXT",
                            color = palette.surfaceSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        )
                    }
                    BasicTextField(
                        value = headerText,
                        onValueChange = { raw -> headerText = raw.replace("\n", " ").take(80) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = noteColor,
                            fontFamily = NoteFonts.family(font),
                            fontWeight = FontWeight.Bold,
                            fontSize = NoteHeaders.sizeSp(header).sp,
                        ),
                        cursorBrush = SolidColor(palette.accentAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Note header" },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            NoteLabel("ALIGNMENT")
            NoteChipRow {
                NoteAligns.ALL.forEach { id ->
                    NoteChip(NoteAligns.label(id), selected = align == id, color = palette.accentCoral) { align = id }
                }
            }
            Spacer(Modifier.height(10.dp))

            NoteLabel("TEXT STYLE (SELECT TEXT, THEN TAP)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NoteStyleChip("B", bold = true, active = typing.bold) {
                    if (selection.min == selection.max) {
                        typing = typing.copy(bold = !typing.bold)
                    } else {
                        val (nextText, nextStyles) = applyFlag(bodyText, styles, selection, { s -> s.bold }, { s, on -> s.copy(bold = on) })
                        bodyText = nextText
                        styles = nextStyles
                    }
                }
                NoteStyleChip("I", italic = true, active = typing.italic) {
                    if (selection.min == selection.max) {
                        typing = typing.copy(italic = !typing.italic)
                    } else {
                        val (nextText, nextStyles) = applyFlag(bodyText, styles, selection, { s -> s.italic }, { s, on -> s.copy(italic = on) })
                        bodyText = nextText
                        styles = nextStyles
                    }
                }
                NoteStyleChip("U", underline = true, active = typing.underline) {
                    if (selection.min == selection.max) {
                        typing = typing.copy(underline = !typing.underline)
                    } else {
                        val (nextText, nextStyles) = applyFlag(bodyText, styles, selection, { s -> s.underline }, { s, on -> s.copy(underline = on) })
                        bodyText = nextText
                        styles = nextStyles
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${bodyText.length}/${NoteDocs.MAX_CHARS}",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp, max = 170.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.16f))
                    .padding(12.dp),
            ) {
                if (bodyText.isEmpty()) {
                    Text(
                        text = "WRITE YOUR NOTE HERE",
                        color = palette.surfaceSecondary,
                        fontFamily = NoteFonts.family(font),
                        fontSize = 11.sp,
                    )
                }
                BasicTextField(
                    value = TextFieldValue(bodyText, selection),
                    onValueChange = { newValue ->
                        val (nextText, nextStyles) = editChars(bodyText, styles, newValue.text, typing)
                        bodyText = nextText
                        styles = nextStyles
                        val len = nextText.length
                        selection = androidx.compose.ui.text.TextRange(
                            newValue.selection.start.coerceIn(0, len),
                            newValue.selection.end.coerceIn(0, len),
                        )
                    },
                    visualTransformation = transformation,
                    textStyle = TextStyle(
                        color = noteColor,
                        fontFamily = NoteFonts.family(font),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = NoteAligns.align(align),
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .semantics { contentDescription = "Note text" },
                )
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoteLabel("CHECKLIST")
                NoteChip("+ ADD ITEM", selected = false, color = palette.accentCoral) {
                    if (items.size < NoteDocs.MAX_ITEMS) items = items + NoteItem("")
                }
            }
            Spacer(Modifier.height(4.dp))
            if (items.isEmpty()) {
                Text(
                    text = "NO CHECKLIST ITEMS.",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                )
            } else {
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .navFocus(RoundedCornerShape(6.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (item.checked) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f))
                                .semantics { contentDescription = if (item.checked) "Checked item" else "Unchecked item" }
                                .navClickable(onClickLabel = "Toggle item") {
                                    items = items.mapIndexed { i, old ->
                                        if (i == index) old.copy(checked = !old.checked) else old
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (item.checked) {
                                Text(
                                    text = "X",
                                    color = palette.bg,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceSecondary.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            if (item.text.isEmpty()) {
                                Text(
                                    text = "ITEM",
                                    color = palette.surfaceSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                )
                            }
                            BasicTextField(
                                value = item.text,
                                onValueChange = { raw ->
                                    val clean = raw.replace("\n", " ").take(120)
                                    items = items.mapIndexed { i, old -> if (i == index) old.copy(text = clean) else old }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = noteColor,
                                    fontFamily = NoteFonts.family(font),
                                    fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (item.italic) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = if (item.underline) TextDecoration.Underline else null,
                                    fontSize = 11.sp,
                                ),
                                cursorBrush = SolidColor(palette.accentAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = "Checklist item ${index + 1}" },
                            )
                        }
                        NoteMiniChip("UP", enabled = index > 0) {
                            if (index > 0) {
                                val list = items.toMutableList()
                                val moved = list.removeAt(index)
                                list.add(index - 1, moved)
                                items = list
                            }
                        }
                        NoteMiniChip("DOWN", enabled = index < items.lastIndex) {
                            if (index < items.lastIndex) {
                                val list = items.toMutableList()
                                val moved = list.removeAt(index)
                                list.add(index + 1, moved)
                                items = list
                            }
                        }
                        NoteMiniChip("X", enabled = true) {
                            items = items.filterIndexed { i, _ -> i != index }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CLEAR", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark) {
                    if (bodyText.isNotEmpty() || headerText.isNotEmpty() || items.isNotEmpty()) {
                        confirmClear = true
                    } else {
                        clearAll()
                    }
                }
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, requestClose)
                DialogChip("SAVE", palette.accentCoral, palette.bg) {
                    onSave(NoteDocs.normalize(draftDoc))
                }
            }
        }
    }

    if (confirmDiscard) {
        NoteConfirmDialog(
            title = "DISCARD CHANGES?",
            body = "This note has text that is not saved. Close the editor without saving?",
            confirmLabel = "DISCARD",
            onDismiss = { confirmDiscard = false },
            onConfirm = {
                confirmDiscard = false
                onDismiss()
            },
        )
    }
    if (confirmClear) {
        NoteConfirmDialog(
            title = "CLEAR NOTE?",
            body = "This removes the note text and checklist. The change is saved only when you press SAVE.",
            confirmLabel = "CLEAR",
            onDismiss = { confirmClear = false },
            onConfirm = {
                confirmClear = false
                clearAll()
            },
        )
    }
}

/** Confirmation dialog for note actions that drop unsaved text. */
@Composable
private fun NoteConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip(
                    label = "KEEP EDITING",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                DialogChip(
                    label = confirmLabel,
                    bg = palette.accentRose,
                    fg = palette.bg,
                    onClick = onConfirm,
                )
            }
        }
    }
}

/** Toggles the selected range: if the whole range has the style it is removed, else it is added. */
private fun applyFlag(
    text: String,
    styles: List<CharStyle>,
    selection: androidx.compose.ui.text.TextRange,
    getter: (CharStyle) -> Boolean,
    setter: (CharStyle, Boolean) -> CharStyle,
): Pair<String, List<CharStyle>> {
    val from = selection.min.coerceIn(0, text.length)
    val to = selection.max.coerceIn(0, text.length)
    if (from >= to) return text to styles
    val allSet = (from until to).all { getter(styles.getOrElse(it) { CharStyle() }) }
    val target = !allSet
    val next = styles.mapIndexed { index, style ->
        if (index in from until to) setter(style, target) else style
    }
    return text to next
}

@Composable
private fun NoteLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun NoteChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = { content() },
    )
}

@Composable
private fun NoteChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) color else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun NoteStyleChip(label: String, bold: Boolean = false, italic: Boolean = false, underline: Boolean = false, active: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .navFocus(RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = "Style $label"; selected = active }
            .navClickable(onClickLabel = "Style $label") { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Bold,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (underline) TextDecoration.Underline else null,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun NoteMiniChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceSecondary.copy(alpha = if (enabled) 0.22f else 0.10f))
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) palette.textOnDark else palette.surfaceSecondary.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            maxLines = 1,
        )
    }
}

/** Read-only rich note preview used on the HOME note card. */
@Composable
fun NotePreview(
    doc: NoteDoc,
    fallbackColor: Color,
    accent: Color,
    lineBudget: Int,
    modifier: Modifier = Modifier,
) {
    val noteColor = doc.colorHex?.let { ThemeProfiles.parseColor(it) } ?: fallbackColor
    val family = NoteFonts.family(doc.font)
    val align = NoteAligns.align(doc.align)
    val body = remember(doc.spans) { noteBodyAnnotated(doc.spans) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        var used = 0
        if (doc.header != NoteHeaders.NONE && doc.headerText.isNotBlank()) {
            Text(
                text = doc.headerText.uppercase(),
                color = noteColor,
                fontFamily = family,
                fontWeight = FontWeight.Bold,
                fontSize = NoteHeaders.sizeSp(doc.header).coerceAtMost(20f).sp,
                lineHeight = (NoteHeaders.sizeSp(doc.header) * 1.15f).coerceAtMost(23f).sp,
                textAlign = align,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
            used += 1
        }
        if (body.isNotBlank() && used < lineBudget) {
            val remaining = lineBudget - used
            val reserve = if (doc.items.isEmpty()) 0 else minOf(doc.items.size, maxOf(1, remaining / 2))
            val bodyLines = (remaining - reserve).coerceAtLeast(1)
            Text(
                text = body,
                color = noteColor,
                fontFamily = family,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = align,
                maxLines = bodyLines,
                modifier = Modifier.fillMaxWidth(),
            )
            used += bodyLines
        }
        val remaining = lineBudget - used
        if (remaining > 0 && doc.items.isNotEmpty()) {
            doc.items.take(remaining).forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (item.checked) accent else Color.Transparent)
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                    )
                    Text(
                        text = remember(item) { noteItemAnnotated(item) },
                        color = if (item.checked) noteColor.copy(alpha = 0.65f) else noteColor,
                        fontFamily = family,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
