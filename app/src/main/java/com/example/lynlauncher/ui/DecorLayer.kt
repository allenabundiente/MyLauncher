package com.example.lynlauncher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.R
import com.example.lynlauncher.data.DecorFiles
import com.example.lynlauncher.plugin.DecorFonts
import com.example.lynlauncher.plugin.DecorItem
import com.example.lynlauncher.plugin.DecorKinds
import com.example.lynlauncher.plugin.DecorStore
import com.example.lynlauncher.plugin.DecorTextColors
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Free-form decoration layer: borderless PNG images and free text in ONE shared ordered list.
 * List order is bottom to top, so an image can sit in front of or behind text.
 * Display mode has no touch handlers at all: taps always reach the apps and widgets underneath.
 * Edit mode draws selectable copies at the same screen-relative positions.
 */

internal fun decorFontFamily(id: String): FontFamily = when (DecorFonts.clean(id)) {
    DecorFonts.RAJDHANI -> FontFamily(Font(R.font.rajdhani))
    DecorFonts.CHAKRA_PETCH -> FontFamily(Font(R.font.chakra_petch))
    DecorFonts.AUDIOWIDE -> FontFamily(Font(R.font.audiowide))
    DecorFonts.SHARE_TECH_MONO -> FontFamily(Font(R.font.share_tech_mono))
    DecorFonts.DELA_GOTHIC_ONE -> FontFamily(Font(R.font.dela_gothic_one))
    else -> FontFamily(Font(R.font.orbitron))
}

/** Floating animation runs only while the app is visible and no battery saver, heat or performance cap is active. */
private fun floatAllowed(item: DecorItem, effects: com.example.lynlauncher.plugin.LynEffects): Boolean =
    item.floating && effects.visible && !effects.reducedMotion && !effects.performance &&
        !effects.superPerformance && effects.autoReason == null

@Composable
private fun rememberDecorFloat(active: Boolean, amplitudePx: Float, seed: Int): Float {
    if (!active) return 0f
    val transition = rememberInfiniteTransition(label = "decorFloat")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800 + (seed and 7) * 130, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "decorFloatPhase",
    )
    val angle = (phase.toDouble() + (seed and 15) * 0.07) * 2.0 * PI
    return (sin(angle) * amplitudePx).toFloat()
}

@Composable
private fun rememberDecorBitmap(file: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file) {
        value = if (file.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                DecorFiles.loadBitmap(context, file)?.asImageBitmap()
            }
        }
    }
    return bitmap
}

/** Locked display layer. No pointer input: taps pass through to widgets, apps and folders. */
@Composable
internal fun DecorDisplayLayer(
    items: List<DecorItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        if (widthPx <= 0f || heightPx <= 0f) return@BoxWithConstraints
        val density = LocalDensity.current
        items.forEachIndexed { index, item ->
            if (item.opacity <= 0.01f) return@forEachIndexed
            key(item.id) {
                val itemW = item.w * widthPx
                val itemH = item.h * heightPx
                val wDp = with(density) { itemW.coerceAtLeast(1f).toDp() }
                val hDp = with(density) { itemH.coerceAtLeast(1f).toDp() }
                val active = floatAllowed(item, effects)
                val amplitude = with(density) { 6.dp.toPx() }
                val floatY = rememberDecorFloat(active, amplitude, index)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (item.x * widthPx - itemW / 2f).roundToInt(),
                                (item.y * heightPx - itemH / 2f).roundToInt(),
                            )
                        }
                        .size(wDp, hDp)
                        .graphicsLayer {
                            rotationZ = item.rotation
                            alpha = item.opacity
                            translationY = floatY
                        },
                ) {
                    DecorVisual(
                        item = item,
                        boxW = itemW,
                        boxH = itemH,
                        palette = palette,
                        glowColor = palette.accentAmber,
                        editing = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun DecorVisual(
    item: DecorItem,
    boxW: Float,
    boxH: Float,
    palette: LynPalette,
    glowColor: Color,
    editing: Boolean,
) {
    when (item.kind) {
        DecorKinds.IMAGE -> {
            val bitmap = rememberDecorBitmap(item.file)
            if (bitmap == null) {
                if (editing) MissingPngPlaceholder(palette, Modifier.fillMaxSize())
                return
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (item.glow) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(glowColor),
                        modifier = Modifier
                            .matchParentSize()
                            .blur(14.dp, BlurredEdgeTreatment.Unbounded)
                            .graphicsLayer { alpha = 0.70f },
                    )
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        else -> DecorTextVisual(item, boxW, boxH, palette, glowColor)
    }
}

@Composable
private fun MissingPngPlaceholder(palette: LynPalette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(palette.surfaceSecondary.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .border(1.dp, palette.accentRose, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "MISSING PNG\nSELECT TO DELETE",
            color = palette.accentRose,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            lineHeight = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DecorTextGlyphs(
    text: String,
    color: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    maxLines: Int,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        lineHeight = lineHeight,
        textAlign = TextAlign.Center,
        maxLines = maxLines,
        softWrap = !vertical,
        overflow = TextOverflow.Clip,
        modifier = modifier,
    )
}

@Composable
private fun DecorTextVisual(
    item: DecorItem,
    boxW: Float,
    boxH: Float,
    palette: LynPalette,
    glowColor: Color,
) {
    val density = LocalDensity.current
    val vertical = item.vertical
    val raw = item.text.ifBlank { "TEXT" }.trim()
    val glyphText = if (vertical) {
        raw.replace(" ", "").ifEmpty { "TEXT" }.toCharArray().joinToString("\n")
    } else {
        raw
    }
    val textColor = DecorTextColors.resolve(item.colorRole, item.colorCustom, palette)
    val outlineColor = if (textColor.luminance() < 0.35f) palette.textOnDark else Color.Black
    val count = if (vertical) glyphText.count { it != '\n' }.coerceAtLeast(1) else raw.length.coerceAtLeast(1)
    val basePx = if (vertical) {
        min(boxH / count * 0.94f, boxW * 0.88f)
    } else {
        val byHeight = boxH * 0.72f
        val byWidth = boxW * 2f / (count * 0.60f)
        min(byHeight, byWidth)
    }.coerceIn(6f, 340f)
    val fontSize = with(density) { basePx.toSp() }
    val lineHeight = with(density) { (basePx * if (vertical) 0.98f else 1.04f).toSp() }
    val font = DecorFonts.clean(item.font)
    val family = decorFontFamily(font)
    val weight = if (font == DecorFonts.DELA_GOTHIC_ONE) FontWeight.Normal else FontWeight.Bold
    val maxLines = if (vertical) count + 1 else 2
    val outlineStep = if (textColor.luminance() < 0.35f) 1.6.dp else 1.4.dp
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (item.glow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(12.dp, BlurredEdgeTreatment.Unbounded),
                contentAlignment = Alignment.Center,
            ) {
                DecorTextGlyphs(
                    text = glyphText,
                    color = glowColor.copy(alpha = 0.85f),
                    fontFamily = family,
                    fontWeight = weight,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    maxLines = maxLines,
                    vertical = vertical,
                )
            }
        }
        if (item.outline) {
            DecorTextGlyphs(
                text = glyphText,
                color = outlineColor,
                fontFamily = family,
                fontWeight = weight,
                fontSize = fontSize,
                lineHeight = lineHeight,
                maxLines = maxLines,
                vertical = vertical,
                modifier = Modifier.offset(x = -outlineStep, y = -outlineStep),
            )
            DecorTextGlyphs(
                text = glyphText,
                color = outlineColor,
                fontFamily = family,
                fontWeight = weight,
                fontSize = fontSize,
                lineHeight = lineHeight,
                maxLines = maxLines,
                vertical = vertical,
                modifier = Modifier.offset(x = outlineStep, y = -outlineStep),
            )
            DecorTextGlyphs(
                text = glyphText,
                color = outlineColor,
                fontFamily = family,
                fontWeight = weight,
                fontSize = fontSize,
                lineHeight = lineHeight,
                maxLines = maxLines,
                vertical = vertical,
                modifier = Modifier.offset(x = -outlineStep, y = outlineStep),
            )
            DecorTextGlyphs(
                text = glyphText,
                color = outlineColor,
                fontFamily = family,
                fontWeight = weight,
                fontSize = fontSize,
                lineHeight = lineHeight,
                maxLines = maxLines,
                vertical = vertical,
                modifier = Modifier.offset(x = outlineStep, y = outlineStep),
            )
        }
        DecorTextGlyphs(
            text = glyphText,
            color = textColor,
            fontFamily = family,
            fontWeight = weight,
            fontSize = fontSize,
            lineHeight = lineHeight,
            maxLines = maxLines,
            vertical = vertical,
        )
    }
}

/**
 * Shared editor overlay for HOME pages and desktop mode.
 * Positions and sizes use the same screen-relative coordinates as the locked display layer.
 */
@Composable
internal fun DecorEditorLayer(
    layoutKey: String,
    label: String,
    items: List<DecorItem>,
    selectedId: String?,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    var containerAspect by remember { mutableFloatStateOf(1f) }
    var showLayers by remember { mutableStateOf(false) }
    var editTextId by remember { mutableStateOf<String?>(null) }
    var colorPickId by remember { mutableStateOf<String?>(null) }
    val launcherState by viewModel.uiState.collectAsStateWithLifecycle()
    val canUndo = layoutKey in launcherState.decorUndoKeys
    val keyState = rememberUpdatedState(layoutKey)
    val aspectState = rememberUpdatedState(containerAspect)
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importDecorImage(keyState.value, uri, aspectState.value)
    }
    val selected = items.firstOrNull { it.id == selectedId }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(layoutKey) {
                detectTapGestures(onTap = { viewModel.setDecorSelected(null) })
            },
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        SideEffect {
            if (widthPx > 0f && heightPx > 0f) containerAspect = widthPx / heightPx
        }
        // Subtle scrim helps the editor controls read over any wallpaper without hiding app cards.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(palette.bg.copy(alpha = 0.18f)),
        )
        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .glass(palette.surfaceContrast, RoundedCornerShape(18.dp), elevation = 10.dp, blur = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "NO DECORATIONS ON THIS LAYOUT",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ADD A BORDERLESS PNG OR FREE TEXT. APPS AND WIDGETS ARE DISABLED WHILE EDITING.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (widthPx > 0f && heightPx > 0f) {
            items.forEach { item ->
                key(item.id) {
                    DecorEditorItem(
                        item = item,
                        selected = item.id == selectedId,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        palette = palette,
                        glowColor = palette.accentAmber,
                        onSelect = { viewModel.setDecorSelected(item.id) },
                        onUpdate = { updated -> viewModel.updateDecorItem(layoutKey, updated) },
                        onGestureStart = { viewModel.beginDecorGesture(layoutKey) },
                        onGestureUpdate = { updated ->
                            viewModel.updateDecorItem(layoutKey, updated, recordHistory = false)
                        },
                        onGestureEnd = { viewModel.endDecorGesture(layoutKey) },
                    )
                }
            }
            // Center alignment guides show while the selected item is snapped to a center line.
            if (selected != null) {
                if (abs(selected.x - 0.5f) <= 0.021f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxHeight()
                            .width(1.5.dp)
                            .background(palette.accentAmber.copy(alpha = 0.85f)),
                    )
                }
                if (abs(selected.y - 0.5f) <= 0.021f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(palette.accentAmber.copy(alpha = 0.85f)),
                    )
                }
            }
        }
        DecorEditorToolbar(
            label = label,
            count = items.size,
            canUndo = canUndo,
            onUndo = { viewModel.undoDecor(layoutKey) },
            onPickImage = { pickImage.launch(arrayOf("image/*")) },
            onAddText = { viewModel.addDecorText(layoutKey) },
            onLayers = { showLayers = true },
            onDone = { viewModel.setDecorEditMode(false) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(6.dp)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
        )
        if (selected != null) {
            DecorPropertiesPanel(
                item = selected,
                palette = palette,
                onUpdate = { updated -> viewModel.updateDecorItem(layoutKey, updated) },
                onMoveUp = { viewModel.moveDecorItem(layoutKey, selected.id, 1) },
                onMoveDown = { viewModel.moveDecorItem(layoutKey, selected.id, -1) },
                onDuplicate = { viewModel.duplicateDecorItem(layoutKey, selected.id) },
                onDelete = { viewModel.removeDecorItem(layoutKey, selected.id) },
                onEditText = { editTextId = selected.id },
                onPickCustomColor = { colorPickId = selected.id },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
            )
        }
    }

    if (showLayers) {
        DecorLayersDialog(
            items = items,
            selectedId = selectedId,
            onSelect = { id -> viewModel.setDecorSelected(id) },
            onMoveUp = { id -> viewModel.moveDecorItem(layoutKey, id, 1) },
            onMoveDown = { id -> viewModel.moveDecorItem(layoutKey, id, -1) },
            onDismiss = { showLayers = false },
        )
    }
    editTextId?.let { id ->
        val item = items.firstOrNull { it.id == id }
        if (item != null) {
            DecorTextDialog(
                initial = item.text,
                font = item.font,
                onDismiss = { editTextId = null },
                onConfirm = { next ->
                    viewModel.updateDecorItem(layoutKey, item.copy(text = next))
                },
            )
        } else {
            editTextId = null
        }
    }
    colorPickId?.let { id ->
        val item = items.firstOrNull { it.id == id }
        if (item != null) {
            DecorColorDialog(
                initial = DecorStore.parseColor(item.colorCustom) ?: Color.White,
                onDismiss = { colorPickId = null },
                onPick = { color ->
                    viewModel.updateDecorItem(
                        layoutKey,
                        item.copy(colorRole = DecorTextColors.CUSTOM, colorCustom = DecorStore.formatColor(color)),
                    )
                },
            )
        } else {
            colorPickId = null
        }
    }
}

@Composable
private fun DecorEditorItem(
    item: DecorItem,
    selected: Boolean,
    widthPx: Float,
    heightPx: Float,
    palette: LynPalette,
    glowColor: Color,
    onSelect: () -> Unit,
    onUpdate: (DecorItem) -> Unit,
    onGestureStart: () -> Unit,
    onGestureUpdate: (DecorItem) -> Unit,
    onGestureEnd: () -> Unit,
) {
    val density = LocalDensity.current
    val itemW = (item.w * widthPx).coerceAtLeast(1f)
    val itemH = (item.h * heightPx).coerceAtLeast(1f)
    val wDp = with(density) { itemW.toDp() }
    val hDp = with(density) { itemH.toDp() }
    val itemState = rememberUpdatedState(item)
    val widthState = rememberUpdatedState(widthPx)
    val heightState = rememberUpdatedState(heightPx)
    val selectState = rememberUpdatedState(onSelect)
    val gestureStartState = rememberUpdatedState(onGestureStart)
    val gestureUpdateState = rememberUpdatedState(onGestureUpdate)
    val gestureEndState = rememberUpdatedState(onGestureEnd)
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (item.x * widthPx - itemW / 2f).roundToInt(),
                    (item.y * heightPx - itemH / 2f).roundToInt(),
                )
            }
            .size(wDp, hDp)
            .graphicsLayer {
                rotationZ = item.rotation
                alpha = item.opacity
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    selectState.value()
                    val start = itemState.value
                    if (start.locked) return@awaitEachGesture
                    val canvasW = widthState.value.coerceAtLeast(1f)
                    val canvasH = heightState.value.coerceAtLeast(1f)
                    var active = false
                    var gestureStarted = false
                    var panAcc = androidx.compose.ui.geometry.Offset.Zero
                    var zoomAcc = 1f
                    var rotAcc = 0f
                    do {
                        val event = awaitPointerEvent()
                        val zoom = event.calculateZoom()
                        val rotation = event.calculateRotation()
                        val pan = event.calculatePan()
                        panAcc += pan
                        zoomAcc = (zoomAcc * zoom).coerceIn(0.12f, 6f)
                        rotAcc += rotation
                        if (!active) {
                            // Compare accumulated movement to the touch slop, not a single frame.
                            if (panAcc.getDistance() > viewConfiguration.touchSlop ||
                                abs(zoomAcc - 1f) > 0.015f ||
                                abs(rotAcc) > 1.5f
                            ) {
                                active = true
                            }
                        }
                        if (active) {
                            if (!gestureStarted) {
                                gestureStarted = true
                                gestureStartState.value()
                            }
                            var nx = (start.x + panAcc.x / canvasW).coerceIn(0f, 1f)
                            var ny = (start.y + panAcc.y / canvasH).coerceIn(0f, 1f)
                            // Snap the item center to the canvas center line while it is close.
                            if (abs(nx - 0.5f) <= 0.02f) nx = 0.5f
                            if (abs(ny - 0.5f) <= 0.02f) ny = 0.5f
                            val nw = (start.w * zoomAcc).coerceIn(0.03f, 2.2f)
                            val nh = (start.h * zoomAcc).coerceIn(0.03f, 2.2f)
                            gestureUpdateState.value(
                                start.copy(
                                    x = nx,
                                    y = ny,
                                    w = nw,
                                    h = nh,
                                    rotation = DecorStore.clampRotation(start.rotation + rotAcc),
                                ),
                            )
                            event.changes.forEach { change ->
                                if (change.pressed || change.previousPressed) change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    if (gestureStarted) gestureEndState.value()
                }
            },
    ) {
        DecorVisual(
            item = item,
            boxW = itemW,
            boxH = itemH,
            palette = palette,
            glowColor = glowColor,
            editing = true,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(2.dp, palette.accentAmber, RectangleShape),
            )
        }
        if (item.locked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.accentAmber)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "LOCKED",
                    color = palette.bg,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.sp,
                    letterSpacing = 0.4.sp,
                )
            }
        }
    }
}

@Composable
private fun DecorChip(
    label: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    bg: Color? = null,
    fg: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val background = when {
        !enabled -> palette.surfaceSecondary.copy(alpha = 0.10f)
        bg != null -> bg
        selected -> palette.accentCoral
        else -> palette.surfaceSecondary.copy(alpha = 0.24f)
    }
    val foreground = when {
        !enabled -> palette.mutedText.copy(alpha = 0.45f)
        fg != null -> fg
        selected -> palette.bg
        else -> palette.textOnDark
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .clickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = foreground,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun DecorEditorToolbar(
    label: String,
    count: Int,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onPickImage: () -> Unit,
    onAddText: () -> Unit,
    onLayers: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(16.dp), elevation = 14.dp, blur = false)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DECOR EDIT · $label",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$count LAYERS · DRAG · PINCH RESIZE · TWIST ROTATE",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DecorChip("DONE", bg = palette.accentCoral, fg = palette.bg, onClick = onDone)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DecorChip("+ PNG", bg = palette.accentAmber, fg = palette.bg, onClick = onPickImage)
            DecorChip("+ TEXT", bg = palette.accentAmber, fg = palette.bg, onClick = onAddText)
            DecorChip("UNDO", enabled = canUndo, bg = palette.surfaceSecondary.copy(alpha = 0.34f), onClick = onUndo)
            DecorChip("LAYERS", bg = palette.surfaceSecondary.copy(alpha = 0.34f), onClick = onLayers)
            Text(
                text = "APPS DISABLED WHILE EDITING",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                letterSpacing = 0.4.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DecorPropertiesPanel(
    item: DecorItem,
    palette: LynPalette,
    onUpdate: (DecorItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEditText: () -> Unit,
    onPickCustomColor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(16.dp), elevation = 14.dp, blur = false)
            .padding(10.dp)
            .heightIn(max = 226.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (item.kind == DecorKinds.IMAGE) "PNG LAYER" else "TEXT LAYER",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
            )
            DecorChip("UP", onClick = onMoveUp)
            DecorChip("DOWN", onClick = onMoveDown)
            DecorChip("DUP", onClick = onDuplicate)
            DecorChip(
                label = if (item.locked) "UNLOCK" else "LOCK",
                selected = item.locked,
                onClick = { onUpdate(item.copy(locked = !item.locked)) },
            )
            DecorChip("DELETE", bg = palette.accentRose, fg = palette.bg, onClick = onDelete)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "OPACITY ${(item.opacity * 100f).roundToInt()}%",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.4.sp,
                modifier = Modifier.width(96.dp),
            )
            Slider(
                value = item.opacity.coerceIn(0.05f, 1f),
                onValueChange = { value -> onUpdate(item.copy(opacity = value.coerceIn(0.05f, 1f))) },
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accentCoral,
                    activeTrackColor = palette.accentCoral,
                    inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
                ),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DecorChip(
                label = "FLOAT",
                selected = item.floating,
                onClick = { onUpdate(item.copy(floating = !item.floating)) },
            )
            DecorChip(
                label = "GLOW",
                selected = item.glow,
                onClick = { onUpdate(item.copy(glow = !item.glow)) },
            )
            if (item.kind == DecorKinds.TEXT) {
                DecorChip("EDIT TEXT", bg = palette.accentAmber, fg = palette.bg, onClick = onEditText)
                DecorChip(
                    label = "OUTLINE",
                    selected = item.outline,
                    onClick = { onUpdate(item.copy(outline = !item.outline)) },
                )
                DecorChip(
                    label = "VERTICAL",
                    selected = item.vertical,
                    onClick = { onUpdate(item.copy(vertical = !item.vertical)) },
                )
            }
        }
        if (item.kind == DecorKinds.TEXT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "FONT",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.4.sp,
                )
                DecorFonts.ALL.forEach { font ->
                    DecorChip(
                        label = DecorFonts.label(font),
                        selected = DecorFonts.clean(item.font) == font,
                        onClick = { onUpdate(item.copy(font = font)) },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "COLOR",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.4.sp,
                )
                DecorTextColors.ALL.forEach { role ->
                    DecorChip(
                        label = DecorTextColors.label(role),
                        selected = DecorTextColors.clean(item.colorRole) == role,
                        onClick = {
                            if (role == DecorTextColors.CUSTOM) {
                                onPickCustomColor()
                            } else {
                                onUpdate(item.copy(colorRole = role))
                            }
                        },
                    )
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(DecorTextColors.resolve(item.colorRole, item.colorCustom, palette))
                        .border(1.dp, palette.textOnDark.copy(alpha = 0.6f), RoundedCornerShape(5.dp)),
                )
            }
        }
    }
}

@Composable
private fun DecorLayersDialog(
    items: List<DecorItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(20.dp), elevation = 18.dp, blur = false)
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DECOR LAYERS · ${items.size}",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        text = "TOP ITEMS DRAW IN FRONT. IMAGES AND TEXT SHARE ONE REORDERABLE LIST.",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.sp,
                        lineHeight = 10.sp,
                    )
                }
                DecorChip("DONE", bg = palette.accentCoral, fg = palette.bg, onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items.withIndex().reversed().forEach { (index, item) ->
                    val isTop = index == items.lastIndex
                    val isBottom = index == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (item.id == selectedId) {
                                    palette.accentCoral.copy(alpha = 0.16f)
                                } else {
                                    palette.surfaceSecondary.copy(alpha = 0.11f)
                                },
                            )
                            .clickable {
                                onSelect(item.id)
                                onDismiss()
                            }
                            .padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${items.size - index}",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            modifier = Modifier.width(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = decorLayerTitle(item),
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    if (item.locked) append("LOCKED · ")
                                    append(if (item.kind == DecorKinds.IMAGE) "PNG" else DecorFonts.label(item.font))
                                    append(" · ${(item.opacity * 100f).roundToInt()}%")
                                    append(if (item.floating) " · FLOAT" else "")
                                    append(if (item.glow) " · GLOW" else "")
                                },
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DecorChip("UP", enabled = !isTop, onClick = { onMoveUp(item.id) })
                        DecorChip("DOWN", enabled = !isBottom, onClick = { onMoveDown(item.id) })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "UP MOVES FORWARD (CLOSER TO APPS). DOWN MOVES BEHIND OTHER DECORATIONS. " +
                    "APPS AND FOLDERS ALWAYS STAY ABOVE DECORATIONS.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                lineHeight = 10.sp,
            )
        }
    }
}

private fun decorLayerTitle(item: DecorItem): String = when (item.kind) {
    DecorKinds.IMAGE -> "PNG · ${item.file.ifEmpty { "IMAGE" }}"
    else -> "TEXT · \"${item.text.take(24)}\""
}

@Composable
private fun DecorTextDialog(
    initial: String,
    font: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    var value by remember(initial) { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(20.dp), elevation = 18.dp, blur = false)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "EDIT TEXT",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.9.sp,
            )
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    value = next.replace('\n', ' ').take(DecorStore.MAX_TEXT)
                },
                singleLine = true,
                textStyle = TextStyle(
                    color = palette.textOnDark,
                    fontFamily = decorFontFamily(font),
                    fontWeight = if (DecorFonts.clean(font) == DecorFonts.DELA_GOTHIC_ONE) {
                        FontWeight.Normal
                    } else {
                        FontWeight.Bold
                    },
                    fontSize = 16.sp,
                ),
                cursorBrush = SolidColor(palette.accentCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSecondary.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
            Text(
                text = "UP TO ${DecorStore.MAX_TEXT} CHARACTERS. THE TEXT LAYER CAN BE RESIZED, ROTATED AND LAYERED BEHIND OR IN FRONT OF PNG IMAGES.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                lineHeight = 10.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            ) {
                DecorChip("CANCEL", onClick = onDismiss)
                DecorChip(
                    label = "APPLY",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = {
                        val clean = value.trim().take(DecorStore.MAX_TEXT).ifEmpty { "TEXT" }
                        onConfirm(clean)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun DecorColorDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onPick: (Color) -> Unit,
) {
    val palette = LocalLynPalette.current
    var red by remember(initial) { mutableFloatStateOf(initial.red.coerceIn(0f, 1f)) }
    var green by remember(initial) { mutableFloatStateOf(initial.green.coerceIn(0f, 1f)) }
    var blue by remember(initial) { mutableFloatStateOf(initial.blue.coerceIn(0f, 1f)) }
    val picked = Color(red = red, green = green, blue = blue, alpha = 1f)
    val swatches = listOf(
        Color.White, Color.Black, Color(0xFFFF3B30), Color(0xFFFF7A18), Color(0xFFFFD60A),
        Color(0xFFF4F000), Color(0xFF34C759), Color(0xFF32ADE6), Color(0xFF0A84FF),
        Color(0xFFBF5AF2), Color(0xFFFF375F), Color(0xFF8E8E93),
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(20.dp), elevation = 18.dp, blur = false)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CUSTOM TEXT COLOR",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        text = DecorStore.formatColor(picked).uppercase(),
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(picked)
                        .border(1.dp, palette.textOnDark.copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(swatch)
                            .border(1.dp, palette.textOnDark.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .clickable {
                                red = swatch.red
                                green = swatch.green
                                blue = swatch.blue
                            },
                    )
                }
            }
            DecorColorChannel("R", red, palette) { red = it }
            DecorColorChannel("G", green, palette) { green = it }
            DecorColorChannel("B", blue, palette) { blue = it }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            ) {
                DecorChip("CANCEL", onClick = onDismiss)
                DecorChip(
                    label = "USE COLOR",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = {
                        onPick(picked)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun DecorColorChannel(
    label: String,
    value: Float,
    palette: LynPalette,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.width(14.dp),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentCoral,
                activeTrackColor = palette.accentCoral,
                inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
            ),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${(value * 255f).roundToInt()}",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End,
        )
    }
}
