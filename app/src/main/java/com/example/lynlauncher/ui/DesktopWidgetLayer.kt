package com.example.lynlauncher.ui

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.lynlauncher.cyberglass.CyberAccents
import com.example.lynlauncher.cyberglass.LocalCyberAutoAccent
import com.example.lynlauncher.cyberglass.CyberWidgetCard
import com.example.lynlauncher.cyberglass.CyberWidgets
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.ControlTiles
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** The widget with a saved rich note. Same rules as the HOME note editor. */
internal fun widgetWithNote(widget: DesktopWidget, doc: NoteDoc): DesktopWidget {
    val clean = NoteDocs.normalize(doc)
    val plain = BentoLayouts.cleanNote(NoteDocs.plain(clean))
    val encoded = if (clean.isEmpty) null else BentoLayouts.cleanNoteJson(NoteDocs.encode(clean))
    return widget.copy(text = plain, note = encoded)
}

/** The widget with saved control tiles. */
internal fun widgetWithControls(widget: DesktopWidget, tiles: List<String>): DesktopWidget =
    widget.copy(controls = ControlTiles.encodeList(tiles).ifEmpty { null })

/**
 * Desktop (Dex) widget layer. It sits on the desktop surface under the icon grid, windows,
 * dock and overlays. In normal mode the icon grid draws above the widgets, so icons stay
 * visible and reachable, and the grid takes touches only on its icons. Widgets stay interactive
 * where no icon covers them. Long press a widget, or right-click it, for its options. On the
 * Cyber desktop the corner resize grip stays hidden until a widget is long pressed or
 * right-clicked. In edit mode the layer rises above the grid: a drag moves a widget, the corner
 * grip resizes it, and the DONE chip leaves edit mode. Bounds are fractions of the desktop
 * area, so they fit any size.
 */
@Composable
internal fun DesktopWidgetLayer(
    widgets: List<DesktopWidget>,
    editMode: Boolean,
    layoutLocked: Boolean = false,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    musicState: NowPlayingState,
    onMove: (DesktopWidget, Float, Float) -> Unit,
    onResize: (DesktopWidget, Float, Float) -> Unit,
    onUpdate: (DesktopWidget) -> Unit,
    onOptions: (DesktopWidget) -> Unit,
    onNote: (DesktopWidget) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // The widget whose resize grip was revealed by a long press or a right click.
    var promptedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(editMode) { if (editMode) promptedId = null }
    LaunchedEffect(widgets) {
        if (promptedId != null && widgets.none { it.id == promptedId }) promptedId = null
    }
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        widgets.forEach { widget ->
            key(widget.id) {
                DesktopWidgetItem(
                    widget = widget,
                    editMode = editMode,
                    layoutLocked = layoutLocked,
                    prompted = promptedId == widget.id,
                    onPrompt = { promptedId = widget.id },
                    onPromptClear = { if (promptedId == widget.id) promptedId = null },
                    areaW = widthPx,
                    areaH = heightPx,
                    apps = apps,
                    folders = folders,
                    musicState = musicState,
                    onMove = { nx, ny -> onMove(widget, nx, ny) },
                    onResize = { nw, nh -> onResize(widget, nw, nh) },
                    onUpdate = { updated -> onUpdate(updated) },
                    onOptions = { onOptions(widget) },
                    onNote = { onNote(widget) },
                    onLaunch = onLaunch,
                    onOpenFolder = onOpenFolder,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    onSeek = onSeek,
                )
            }
        }
    }
}

@Composable
private fun DesktopWidgetItem(
    widget: DesktopWidget,
    editMode: Boolean,
    layoutLocked: Boolean,
    prompted: Boolean,
    onPrompt: () -> Unit,
    onPromptClear: () -> Unit,
    areaW: Float,
    areaH: Float,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    musicState: NowPlayingState,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onUpdate: (DesktopWidget) -> Unit,
    onOptions: () -> Unit,
    onNote: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val density = LocalDensity.current
    val card = remember(widget) { DesktopWidgets.toCard(widget) }
    val folder = remember(widget.folderId, folders) { folders.firstOrNull { it.id == widget.folderId } }
    val baseW = (widget.w * areaW).coerceAtLeast(1f)
    val baseH = (widget.h * areaH).coerceAtLeast(1f)
    val minW = DesktopWidgets.MIN_W * areaW
    val minH = DesktopWidgets.MIN_H * areaH
    var dragX by remember(widget.id) { mutableFloatStateOf(0f) }
    var dragY by remember(widget.id) { mutableFloatStateOf(0f) }
    var growW by remember(widget.id) { mutableFloatStateOf(0f) }
    var growH by remember(widget.id) { mutableFloatStateOf(0f) }
    val curW = (baseW + growW).coerceIn(minW.coerceAtMost(areaW), areaW)
    val curH = (baseH + growH).coerceIn(minH.coerceAtMost(areaH), areaH)
    val maxGrowW = (areaW * (1f - widget.x) - baseW).coerceAtLeast(0f)
    val maxGrowH = (areaH * (1f - widget.y) - baseH).coerceAtLeast(0f)
    val frameW = with(density) { curW.toDp() }
    val frameH = with(density) { curH.toDp() }
    val radius = (widget.cornerRadiusDp ?: geometry.cardRadiusDp).coerceIn(0f, 40f)
    val shape = RoundedCornerShape(radius.dp)
    val fill = bentoCardFill(card)
    val cyber = LocalCyberGlass.current
    val cyberDesktop = cyber.desktopOn
    // On the Cyber desktop an unlocked widget moves by hold-and-drag without edit mode.
    val directMove = cyberDesktop && !editMode && !widget.locked && !layoutLocked
    // The corner resize grip stays hidden until the widget is long pressed or right-clicked.
    val showGrip = !widget.locked && !layoutLocked && (editMode || (cyberDesktop && prompted))
    val currentPrompt by rememberUpdatedState(prompted)
    val currentOnPrompt by rememberUpdatedState(onPrompt)
    val currentOnPromptClear by rememberUpdatedState(onPromptClear)
    var directDragging by remember(widget.id) { mutableStateOf(false) }
    val gripSize = 44.dp
    val gripPadding = 4.dp
    val gripBlockPx = with(density) { (gripSize + gripPadding + gripPadding).toPx() }
    // A long press on a child control and on the card root can land together. Open options once.
    var lastLongPressAt by remember(widget.id) { mutableLongStateOf(0L) }
    val longPress: () -> Unit = {
        // In direct move mode the outer hold gesture opens options on release, so child long
        // presses stay quiet and never fire a control or open options a second time.
        if (!editMode && !directMove) {
            val now = SystemClock.uptimeMillis()
            if (now - lastLongPressAt > 350L) {
                lastLongPressAt = now
                onOptions()
            }
        }
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (widget.x * areaW + dragX).roundToInt(),
                    (widget.y * areaH + dragY).roundToInt(),
                )
            }
            .size(frameW, frameH)
            .zIndex(if (editMode || directDragging) 5f else 1f)
            .glass(
                fill = fill,
                shape = shape,
                elevation = if (editMode || directDragging) 18.dp else 10.dp,
                showBorder = widget.borderEnabled,
                borderOpacity = widget.borderOpacity,
                cyberKey = widget.id,
                opacityScale = widget.backgroundOpacity.coerceIn(0f, 1f),
                holoTint = widgetTintColor(widget.tint, palette),
            )
            .onSecondaryClick {
                if (!editMode) {
                    if (cyberDesktop && !widget.locked) onPrompt()
                    onOptions()
                }
            }
            .then(
                if (editMode) {
                    Modifier
                        .border(2.dp, palette.accentCoral, shape)
                        .then(
                            if (widget.locked || layoutLocked) {
                                Modifier
                            } else {
                                Modifier.pointerInput(widget.id, widget.x, widget.y, widget.w, widget.h, areaW, areaH) {
                                    detectDragGestures(
                                        onDrag = { change, delta ->
                                            change.consume()
                                            dragX += delta.x
                                            dragY += delta.y
                                        },
                                        onDragCancel = {
                                            dragX = 0f
                                            dragY = 0f
                                        },
                                        onDragEnd = {
                                            val maxX = (areaW - curW).coerceAtLeast(0f)
                                            val maxY = (areaH - curH).coerceAtLeast(0f)
                                            val nx = (widget.x * areaW + dragX).coerceIn(0f, maxX) / areaW
                                            val ny = (widget.y * areaH + dragY).coerceIn(0f, maxY) / areaH
                                            dragX = 0f
                                            dragY = 0f
                                            onMove(nx, ny)
                                        },
                                    )
                                }
                            },
                        )
                } else if (directMove) {
                    Modifier.pointerInput(widget.id, widget.x, widget.y, widget.w, widget.h, areaW, areaH, gripBlockPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            // Right click opens options, and the corner grip owns its resize drag.
                            if (currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture
                            if (currentPrompt && down.position.x >= size.width - gripBlockPx && down.position.y >= size.height - gripBlockPx) {
                                return@awaitEachGesture
                            }
                            val slop = viewConfiguration.touchSlop
                            val holdMs = viewConfiguration.longPressTimeoutMillis
                            // Wait for the hold. A quick tap or a drag before the hold goes to the
                            // widget controls, so normal taps and the seek bar keep working.
                            val endedEarly = withTimeoutOrNull(holdMs) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    if ((change.position - down.position).getDistance() > slop) break
                                }
                                true
                            }
                            if (endedEarly != null) {
                                currentOnPromptClear()
                                return@awaitEachGesture
                            }
                            // The widget was held: show its resize grip while it stays pressed.
                            currentOnPrompt()
                            var dragging = false
                            var last = down.position
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (dragging) {
                                        change.consume()
                                        val maxX = (areaW - curW).coerceAtLeast(0f)
                                        val maxY = (areaH - curH).coerceAtLeast(0f)
                                        val nx = (widget.x * areaW + dragX).coerceIn(0f, maxX) / areaW
                                        val ny = (widget.y * areaH + dragY).coerceIn(0f, maxY) / areaH
                                        dragX = 0f
                                        dragY = 0f
                                        directDragging = false
                                        onMove(nx, ny)
                                        currentOnPromptClear()
                                    } else {
                                        onOptions()
                                    }
                                    break
                                }
                                if (!dragging && (change.position - down.position).getDistance() > slop) {
                                    dragging = true
                                    directDragging = true
                                }
                                if (dragging) {
                                    val delta = change.position - last
                                    dragX += delta.x
                                    dragY += delta.y
                                    change.consume()
                                }
                                last = change.position
                            }
                            if (dragging) {
                                // The gesture was cancelled: drop the preview without moving.
                                dragX = 0f
                                dragY = 0f
                                directDragging = false
                                currentOnPromptClear()
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        if (editMode) {
            // Edit mode shows a simple placeholder so drags never touch the widget controls.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = CyberWidgets.displayName(widget.type),
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        layoutLocked -> "LAYOUT LOCKED · UNLOCK IN DESKTOP MENU"
                        widget.locked -> "LOCKED · UNLOCK IN OPTIONS"
                        else -> "DRAG TO MOVE · CORNER TO RESIZE"
                    },
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            DesktopTextChip(
                label = "OPTIONS",
                enabled = true,
                onClick = onOptions,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // Classic Bento controls read this to turn a long press into widget options.
                CompositionLocalProvider(LocalBentoDesktopLongPress provides longPress) {
                when (widget.type) {
                    BentoCardTypes.MUSIC -> BentoMusicCard(
                        state = musicState,
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        onPrev = onPrev,
                        onTogglePlay = onTogglePlay,
                        onNext = onNext,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.CLOCK -> BentoClockCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.BATTERY -> BentoBatteryCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.STORAGE -> BentoStorageCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.MEMORY -> BentoMemoryCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.UPTIME -> BentoUptimeCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.CALENDAR -> BentoCalendarCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.NOTES -> BentoNotesCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        onOpen = onNote,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.CONTROL_PANEL -> BentoControlPanelCard(
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.FOLDER -> BentoFolderCard(
                        folder = folder,
                        apps = apps,
                        card = card,
                        editMode = false,
                        onLongPress = longPress,
                        onOpen = onOpenFolder,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BentoCardTypes.APP -> BentoAppCard(
                        card = card,
                        apps = apps,
                        editMode = false,
                        onLongPress = longPress,
                        onLaunch = onLaunch,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> if (CyberWidgets.isType(widget.type)) {
                        CyberWidgetCard(
                            widget = widget,
                            musicState = musicState,
                            onLongPress = longPress,
                            onNote = onNote,
                            onPrev = onPrev,
                            onTogglePlay = onTogglePlay,
                            onNext = onNext,
                            onSeek = onSeek,
                            onAlarm = { time, on -> onUpdate(widget.copy(alarm = time, alarmOn = on)) },
                            onToggleNoteItem = { index ->
                                CyberWidgets.toggleNoteItem(widget.note, index)?.let { updated ->
                                    onUpdate(widget.copy(note = updated))
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                }
            }
        }
        if (directDragging) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(2.dp, palette.accentCoral, shape),
            )
        }
        if (showGrip) {
            val gripShape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(gripPadding)
                    .size(gripSize)
                    .navFocus(gripShape)
                    .clip(gripShape)
                    .background(palette.surfaceSecondary.copy(alpha = 0.62f))
                    .border(1.dp, palette.accentCoral.copy(alpha = 0.65f), gripShape)
                    .pointerInput(widget.id, widget.x, widget.y, widget.w, widget.h, areaW, areaH, maxGrowW, maxGrowH) {
                        detectDragGestures(
                            onDrag = { change, delta ->
                                change.consume()
                                growW = (growW + delta.x).coerceIn(-(baseW - minW), maxGrowW)
                                growH = (growH + delta.y).coerceIn(-(baseH - minH), maxGrowH)
                            },
                            onDragCancel = {
                                growW = 0f
                                growH = 0f
                            },
                            onDragEnd = {
                                val nw = ((baseW + growW) / areaW).coerceIn(DesktopWidgets.MIN_W, 0.9f)
                                val nh = ((baseH + growH) / areaH).coerceIn(DesktopWidgets.MIN_H, 0.9f)
                                growW = 0f
                                growH = 0f
                                onResize(nw, nh)
                                currentOnPromptClear()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                ResizeGlyph(tint = palette.textOnDark, iconSize = 18.dp)
            }
        }
    }
}

/**
 * Picker for a new desktop widget. APP SHORTCUT and FOLDER first ask for an app or a HOME folder.
 * Shows a note when the desktop has no room left.
 */
@Composable
internal fun DesktopWidgetAddDialog(
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    onAdd: (String) -> Boolean,
    onAddApp: (AppEntry) -> Boolean,
    onAddFolder: (FolderSpec) -> Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    var note by remember { mutableStateOf<String?>(null) }
    var pick by remember { mutableStateOf<String?>(null) }
    val cyber = LocalCyberGlass.current
    val types = remember(cyber.desktopOn) {
        if (cyber.desktopOn) DesktopWidgets.TYPES + CyberWidgets.TYPES else DesktopWidgets.TYPES
    }
    val title = when (pick) {
        "app" -> "APP SHORTCUT"
        "folder" -> "FOLDER"
        else -> "ADD WIDGET"
    }
    val subtitle = when (pick) {
        "app" -> "PICK AN APP FOR THIS SHORTCUT. THE SHORTCUT OPENS THE APP."
        "folder" -> "PICK A HOME FOLDER FOR THIS WIDGET. THE WIDGET OPENS THE FOLDER APPS."
        else -> "PICK A LYN WIDGET FOR THE DESKTOP. YOU CAN MOVE, RESIZE AND CHANGE ITS LOOK AFTER YOU ADD IT. UP TO ${DesktopWidgets.MAX_WIDGETS} WIDGETS."
    }
    val noRoom = "NO ROOM FOR ANOTHER WIDGET. MOVE OR REMOVE ONE FIRST."
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (pick != null) {
                    WidgetDialogChip("BACK") {
                        note = null
                        pick = null
                    }
                }
                WidgetDialogChip("CLOSE", onDismiss)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                lineHeight = 13.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (pick) {
                    "app" -> WidgetAppPicker(
                        apps = apps,
                        action = "Add",
                        onPick = { app -> if (onAddApp(app)) onDismiss() else note = noRoom },
                    )
                    "folder" -> WidgetFolderPicker(
                        folders = folders,
                        action = "Add",
                        onPick = { folder -> if (onAddFolder(folder)) onDismiss() else note = noRoom },
                    )
                    else -> types.forEach { type ->
                        val isCyber = CyberWidgets.isType(type)
                        WidgetOptionRow(
                            title = if (isCyber) CyberWidgets.label(type) else BentoCardTypes.label(type),
                            subtitle = if (isCyber) CyberWidgets.hint(type) else cardTypeHint(type, 4),
                            accent = if (isCyber) {
                                CyberAccents.resolvedColor(cyber.accent, LocalCyberAutoAccent.current)
                            } else {
                                palette.accentCoral
                            },
                            symbol = "+",
                        ) {
                            note = null
                            when (type) {
                                BentoCardTypes.APP -> pick = "app"
                                BentoCardTypes.FOLDER -> pick = "folder"
                                else -> if (onAdd(type)) onDismiss() else note = noRoom
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Options for one desktop widget: look, style, note, tiles, move and resize, remove. */
@Composable
internal fun DesktopWidgetOptionsDialog(
    widget: DesktopWidget,
    onDismiss: () -> Unit,
    onLook: () -> Unit,
    onStyle: (() -> Unit)?,
    onNote: (() -> Unit)?,
    onControls: (() -> Unit)?,
    onPick: (() -> Unit)? = null,
    onCyberStyle: (() -> Unit)? = null,
    locked: Boolean = false,
    onLock: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onMoveResize: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "DESKTOP WIDGET · ${CyberWidgets.displayName(widget.type)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                WidgetDialogChip("CLOSE", onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            WidgetOptionRow(
                title = "WIDGET LOOK",
                subtitle = "Card opacity, tint, border and corner radius",
                accent = palette.accentAmber,
            ) {
                onDismiss()
                onLook()
            }
            if (onPick != null) {
                val changingApp = widget.type == BentoCardTypes.APP
                WidgetOptionRow(
                    title = if (changingApp) "CHANGE APP" else "CHANGE FOLDER",
                    subtitle = if (changingApp) {
                        "Pick a different app for this shortcut"
                    } else {
                        "Pick a different HOME folder for this widget"
                    },
                    accent = palette.accentAmber,
                ) {
                    onDismiss()
                    onPick()
                }
            }
            if (onCyberStyle != null) {
                WidgetOptionRow(
                    title = "CYBER STYLE",
                    subtitle = "Accent, corner, border, blur and opacity for this widget",
                    accent = palette.accentCoral,
                ) {
                    onDismiss()
                    onCyberStyle()
                }
            }
            if (onStyle != null) {
                WidgetOptionRow(
                    title = "STYLE",
                    subtitle = "Change the style of this widget",
                    accent = palette.accentCoral,
                ) {
                    onDismiss()
                    onStyle()
                }
            }
            if (onNote != null) {
                WidgetOptionRow(
                    title = "EDIT NOTE",
                    subtitle = "Text, header, formatting and checklist",
                    accent = palette.accentRose,
                ) {
                    onDismiss()
                    onNote()
                }
            }
            if (onControls != null) {
                WidgetOptionRow(
                    title = "EDIT TILES",
                    subtitle = "Choose and reorder the control tiles",
                    accent = palette.accentCoral,
                ) {
                    onDismiss()
                    onControls()
                }
            }
            WidgetOptionRow(
                title = "DUPLICATE",
                subtitle = "Make a copy of this widget",
                accent = palette.accentCoral,
            ) {
                onDismiss()
                onDuplicate()
            }
            WidgetOptionRow(
                title = if (locked) "UNLOCK WIDGET" else "LOCK WIDGET",
                subtitle = if (locked) "Allow move and resize again" else "Stop move and resize in edit mode",
                accent = palette.accentAmber,
            ) {
                onDismiss()
                onLock()
            }
            WidgetOptionRow(
                title = "MOVE & RESIZE",
                subtitle = "Drag the widget and its corner grip on the desktop",
                accent = palette.accentAmber,
            ) {
                onDismiss()
                onMoveResize()
            }
            WidgetOptionRow(
                title = "REMOVE WIDGET",
                subtitle = "Delete it from the desktop",
                accent = palette.accentRose,
            ) {
                onDismiss()
                onRemove()
            }
        }
    }
}

/**
 * Picker to change the app or HOME folder of an existing APP SHORTCUT or FOLDER desktop widget.
 * The widget keeps its place, size and look.
 */
@Composable
internal fun DesktopWidgetPickDialog(
    widget: DesktopWidget,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    onPickApp: (AppEntry) -> Unit,
    onPickFolder: (FolderSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val changingApp = widget.type == BentoCardTypes.APP
    val title = if (changingApp) "CHANGE APP" else "CHANGE FOLDER"
    val subtitle = if (changingApp) {
        "PICK A DIFFERENT APP FOR THIS SHORTCUT. THE WIDGET KEEPS ITS PLACE, SIZE AND LOOK."
    } else {
        "PICK A DIFFERENT HOME FOLDER FOR THIS WIDGET. THE WIDGET KEEPS ITS PLACE, SIZE AND LOOK."
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                WidgetDialogChip("CLOSE", onDismiss)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                lineHeight = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (changingApp) {
                    WidgetAppPicker(apps = apps, action = "Change to", onPick = onPickApp)
                } else {
                    WidgetFolderPicker(folders = folders, action = "Change to", onPick = onPickFolder)
                }
            }
        }
    }
}

/** Scrollable app list shared by the add widget picker and the change app picker. */
@Composable
private fun WidgetAppPicker(
    apps: List<AppEntry>,
    action: String,
    onPick: (AppEntry) -> Unit,
) {
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    if (apps.isEmpty()) {
        Text(
            text = "NO APPS FOUND.",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
    apps.forEach { app ->
        val shape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(shape)
                .clip(shape)
                .navClickable(onClickLabel = "$action ${app.label}") { onPick(app) }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            val icon = rememberAppIcon(app)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(iconShape)
                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(iconShape),
                    )
                } else {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                }
            }
            Text(
                text = app.label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Scrollable HOME folder list shared by the add widget picker and the change folder picker. */
@Composable
private fun WidgetFolderPicker(
    folders: List<FolderSpec>,
    action: String,
    onPick: (FolderSpec) -> Unit,
) {
    val palette = LocalLynPalette.current
    val iconShape = rememberIconShape()
    if (folders.isEmpty()) {
        Text(
            text = "NO HOME FOLDERS. MAKE A FOLDER ON HOME FIRST.",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
    folders.forEach { folder ->
        val shape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(shape)
                .clip(shape)
                .navClickable(onClickLabel = "$action ${folder.title}") { onPick(folder) }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(iconShape)
                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = folder.title.take(1).uppercase(),
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.title,
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${folder.packages.size} APPS",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}

@Composable
private fun WidgetOptionRow(
    title: String,
    subtitle: String,
    accent: Color,
    symbol: String = ">",
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navClickable(onClickLabel = title) { onClick() }
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accent),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = symbol,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun WidgetDialogChip(label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
        )
    }
}
