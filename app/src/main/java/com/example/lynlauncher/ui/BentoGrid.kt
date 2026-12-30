package com.example.lynlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlin.math.roundToInt

/**
 * Snap-to-grid bento board.
 * Cards sit on fixed cells: 4 columns on phones, 8 to 12 on tablets.
 * In edit mode a card drags to a new cell on release. The selected card has a remove
 * button and a corner handle that resizes it in whole cells.
 */
@Composable
fun BentoGrid(
    cards: List<BentoCard>,
    columns: Int,
    fillHeight: Dp = 0.dp,
    editMode: Boolean,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onEnterEdit: (String) -> Unit,
    onMove: (String, Int, Int) -> Unit,
    onResize: (String, Int, Int) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    optionsLabel: (BentoCard) -> String? = { null },
    onOptions: ((BentoCard) -> Unit)? = null,
    onCardFocus: (String?) -> Unit = {},
    cyberKey: (BentoCard) -> String? = { null },
    /** Locked decoration display layer: above widget cards, below app and folder cards. */
    decorBetween: @Composable BoxScope.() -> Unit = {},
    /** Decoration edit overlay: above every card and blocks app and widget touches while editing. */
    decorEditor: @Composable BoxScope.() -> Unit = {},
    content: @Composable (BentoCard) -> Unit,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val gap = geometry.gridGapDp.coerceIn(0f, 28f).dp
    val density = LocalDensity.current

    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnEnterEdit by rememberUpdatedState(onEnterEdit)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnResize by rememberUpdatedState(onResize)
    val currentOnRemove by rememberUpdatedState(onRemove)
    val currentOnOptions by rememberUpdatedState(onOptions)
    val currentOnFocus by rememberUpdatedState(onCardFocus)
    val mappings = LocalKeyMappings.current
    val bridge = LocalControllerBridge.current

    var focusFocusedCardId by remember { mutableStateOf<String?>(null) }
    var dragCardId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var resizeCardId by remember { mutableStateOf<String?>(null) }
    var resizeSpans by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val available = maxWidth
        val cellW = ((available - gap * (columns - 1)) / columns).coerceAtLeast(1.dp)
        val rowH = cellW.coerceIn(56.dp, 108.dp)
        val maxCardRow = cards.maxOfOrNull { it.row + it.rowSpan } ?: 0
        // The grid fills the open area under the saved cards. Cards are only saved when the
        // user moves or adds one, so the saved layout stays as it is.
        val visibleRows = if (fillHeight > 0.dp) {
            ((fillHeight + gap) / (rowH + gap)).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val totalRows = maxOf(
            maxCardRow + if (editMode) 2 else 0,
            if (editMode) BentoLayouts.MIN_ROWS else 0,
            visibleRows,
            1,
        ).coerceAtMost(BentoLayouts.MAX_ROWS)
        val gridHeight: Dp = rowH * totalRows + gap * (totalRows - 1).coerceAtLeast(0)
        val cellWPx = with(density) { cellW.toPx() }
        val rowHPx = with(density) { rowH.toPx() }
        val gapPx = with(density) { gap.toPx() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gridHeight),
        ) {
            // Empty-space gestures: long press starts edit mode, tap clears the selection in edit mode.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(editMode, cards, columns) {
                        if (editMode) {
                            detectTapGestures(onTap = { currentOnSelect(null) })
                        } else {
                            detectTapGestures(onLongPress = { currentOnEnterEdit("") })
                        }
                    },
            )

            if (editMode) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 1.dp.toPx()
                    val r = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val fill = Color.White.copy(alpha = 0.03f)
                    val line = Color.White.copy(alpha = 0.12f)
                    for (row in 0 until totalRows) {
                        for (col in 0 until columns) {
                            val topLeft = Offset(col * (cellWPx + gapPx), row * (rowHPx + gapPx))
                            val cellSize = Size(cellWPx, rowHPx)
                            drawRoundRect(color = fill, topLeft = topLeft, size = cellSize, cornerRadius = r)
                            drawRoundRect(color = line, topLeft = topLeft, size = cellSize, cornerRadius = r, style = Stroke(stroke))
                        }
                    }
                }
            }

            // Decorations sit above widget cards (z 1) and below app/folder cards (z 2.2).
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(1.5f),
            ) {
                decorBetween()
            }

            cards.forEach { card ->
                val isDragging = dragCardId == card.id
                val preview = if (resizeCardId == card.id) resizeSpans else null
                val colSpan = (preview?.first ?: card.colSpan).coerceAtLeast(1)
                val rowSpan = (preview?.second ?: card.rowSpan).coerceAtLeast(1)
                val cardW = cellW * colSpan + gap * (colSpan - 1)
                val cardH = rowH * rowSpan + gap * (rowSpan - 1)
                val x = cellW * card.col + gap * card.col
                val y = rowH * card.row + gap * card.row
                val selected = editMode && selectedId == card.id
                val radius = (card.cornerRadiusDp ?: geometry.cardRadiusDp).coerceIn(0f, 40f)
                val shape = RoundedCornerShape(radius.dp)
                val fill = bentoCardFill(card)

                val editGestures = if (!editMode) {
                    Modifier
                } else {
                    Modifier
                        .navFocus(shape)
                        .onFocusChanged { state ->
                            if (state.isFocused) currentOnFocus(card.id)
                            else if (state.hasFocus) currentOnFocus(card.id)
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val repeat = event.nativeKeyEvent.repeatCount
                            val code = event.nativeKeyEvent.keyCode
                            // SELECT, including the shell's center-key click, selects the focused card.
                            if (mappings.actionFor(code) == ControlActions.CONFIRM ||
                                code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                code == android.view.KeyEvent.KEYCODE_ENTER ||
                                code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                            ) {
                                if (repeat == 0) currentOnSelect(card.id)
                                return@onPreviewKeyEvent true
                            }
                            when (mappings.actionFor(code)) {
                                ControlActions.MOVE_LEFT -> {
                                    currentOnMove(card.id, card.col - 1, card.row); true
                                }
                                ControlActions.MOVE_RIGHT -> {
                                    currentOnMove(card.id, card.col + 1, card.row); true
                                }
                                ControlActions.MOVE_UP -> {
                                    currentOnMove(card.id, card.col, card.row - 1); true
                                }
                                ControlActions.MOVE_DOWN -> {
                                    currentOnMove(card.id, card.col, card.row + 1); true
                                }
                                ControlActions.CONTEXT -> {
                                    if (repeat == 0) currentOnOptions?.invoke(card)
                                    true
                                }
                                ControlActions.PREV_PAGE -> {
                                    if (repeat == 0) currentOnResize(card.id, card.colSpan - 1, card.rowSpan)
                                    true
                                }
                                ControlActions.NEXT_PAGE -> {
                                    if (repeat == 0) currentOnResize(card.id, card.colSpan + 1, card.rowSpan)
                                    true
                                }
                                else -> {
                                    when (event.nativeKeyEvent.keyCode) {
                                        android.view.KeyEvent.KEYCODE_BUTTON_L2 -> {
                                            if (repeat == 0) currentOnResize(card.id, card.colSpan, card.rowSpan - 1)
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_BUTTON_R2 -> {
                                            if (repeat == 0) currentOnResize(card.id, card.colSpan, card.rowSpan + 1)
                                            true
                                        }
                                        else -> false
                                    }
                                }
                            }
                        }
                        .focusable()
                        .pointerInput(card.id, editMode) {
                            detectTapGestures(onTap = { currentOnSelect(card.id) })
                        }
                        .pointerInput(card, columns, cellWPx, rowHPx, gapPx, totalRows) {
                            detectDragGestures(
                                onDragStart = {
                                    if (resizeCardId == null) {
                                        currentOnSelect(card.id)
                                        dragCardId = card.id
                                        dragOffset = Offset.Zero
                                    }
                                },
                                onDragCancel = {
                                    if (dragCardId == card.id) {
                                        dragCardId = null
                                        dragOffset = Offset.Zero
                                    }
                                },
                                onDragEnd = {
                                    if (dragCardId == card.id) {
                                        val stepX = cellWPx + gapPx
                                        val stepY = rowHPx + gapPx
                                        val dCol = if (stepX > 0f) (dragOffset.x / stepX).roundToInt() else 0
                                        val dRow = if (stepY > 0f) (dragOffset.y / stepY).roundToInt() else 0
                                        val maxCol = (columns - card.colSpan).coerceAtLeast(0)
                                        val maxRow = (totalRows - card.rowSpan).coerceAtLeast(0)
                                        val targetCol = (card.col + dCol).coerceIn(0, maxCol)
                                        val targetRow = (card.row + dRow).coerceIn(0, maxRow)
                                        dragCardId = null
                                        dragOffset = Offset.Zero
                                        if (targetCol != card.col || targetRow != card.row) {
                                            currentOnMove(card.id, targetCol, targetRow)
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (dragCardId == card.id) {
                                        change.consume()
                                        dragOffset += dragAmount
                                    }
                                },
                            )
                        }
                }

                val isAppCard = card.type == BentoCardTypes.APP || card.type == BentoCardTypes.FOLDER
                val baseLayer = if (isAppCard) 2.2f else 1f
                val selectedLayer = if (isAppCard) 2.4f else 1.8f
                Box(
                    modifier = Modifier
                        .offset(x = x, y = y)
                        .size(cardW, cardH)
                        .zIndex(if (isDragging) 3.2f else if (selected) selectedLayer else baseLayer)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.03f
                                scaleY = 1.03f
                            }
                        }
                        .onFocusChanged { state -> if (state.hasFocus) currentOnFocus(card.id) }
                        .glass(
                            fill = fill,
                            shape = shape,
                            elevation = if (isDragging) 20.dp else 8.dp,
                            showBorder = card.borderEnabled,
                            borderOpacity = card.borderOpacity,
                            cyberKey = cyberKey(card),
                            opacityScale = bentoCardBackgroundOpacity(card),
                            holoTint = widgetTintColor(card.tint, palette),
                        )
                        .then(editGestures),
                ) {
                    CompositionLocalProvider(
                        LocalBentoCardId provides card.id,
                        LocalBentoCardFocus provides focus@ { id, gained ->
                            if (gained) {
                                focusFocusedCardId = id
                                currentOnFocus(id)
                            } else if (focusFocusedCardId == id) {
                                focusFocusedCardId = null
                                currentOnFocus(null)
                            }
                        },
                    ) {
                        content(card)
                    }

                    if (editMode && selected) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .border(2.dp, palette.accentCoral, shape),
                        )
                        val optionLabel = optionsLabel(card)
                        if (optionLabel != null && currentOnOptions != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .navFocus(RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentAmber)
                                    .semantics { contentDescription = optionLabel }
                                    .navClickable(onClickLabel = optionLabel) { currentOnOptions?.invoke(card) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = optionLabel,
                                    color = palette.bg,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .navFocus(CircleShape)
                                .clip(CircleShape)
                                .background(palette.accentRose)
                                .semantics { contentDescription = "Remove card" }
                                .navClickable(onClickLabel = "Remove card") { currentOnRemove(card.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            CloseGlyph(tint = palette.bg, iconSize = 13.dp)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.accentCoral)
                                .semantics { contentDescription = "Resize card" }
                                .pointerInput(card, columns, cellW, rowH, gap, cellWPx, rowHPx, gapPx) {
                                    var accX = 0f
                                    var accY = 0f
                                    detectDragGestures(
                                        onDragStart = {
                                            accX = 0f
                                            accY = 0f
                                            currentOnSelect(card.id)
                                            resizeCardId = card.id
                                            resizeSpans = card.colSpan to card.rowSpan
                                        },
                                        onDragCancel = {
                                            resizeCardId = null
                                            resizeSpans = null
                                        },
                                        onDragEnd = {
                                            val spans = resizeSpans
                                            resizeCardId = null
                                            resizeSpans = null
                                            if (spans != null && (spans.first != card.colSpan || spans.second != card.rowSpan)) {
                                                currentOnResize(card.id, spans.first, spans.second)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            accX += dragAmount.x
                                            accY += dragAmount.y
                                            val maxW = (columns - card.col).coerceAtLeast(1)
                                            val maxH = (BentoLayouts.MAX_ROWS - card.row).coerceAtLeast(1)
                                            val minW = BentoCardTypes.minCol(card.type).coerceAtMost(maxW)
                                            val maxW2 = BentoCardTypes.maxCol(card.type).coerceIn(minW, maxW)
                                            val minH = BentoCardTypes.minRow(card.type).coerceAtMost(maxH)
                                            val maxH2 = BentoCardTypes.maxRow(card.type).coerceIn(minH, maxH)
                                            val stepX = cellWPx + gapPx
                                            val stepY = rowHPx + gapPx
                                            val newCs = (card.colSpan + if (stepX > 0f) (accX / stepX).roundToInt() else 0)
                                                .coerceIn(minW, maxW2)
                                            val newRs = (card.rowSpan + if (stepY > 0f) (accY / stepY).roundToInt() else 0)
                                                .coerceIn(minH, maxH2)
                                            resizeSpans = newCs to newRs
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            ResizeGlyph(tint = palette.bg, iconSize = 16.dp)
                        }
                    }
                }
            }
            // Edit overlay sits above every card, so apps and widgets are disabled while editing decorations.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(4f),
            ) {
                decorEditor()
            }
        }
    }
}
