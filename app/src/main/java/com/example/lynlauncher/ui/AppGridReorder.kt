package com.example.lynlauncher.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.AppOverrides
import kotlinx.coroutines.withTimeoutOrNull

/** Identity of an app icon, shared with the saved order. */
fun appKey(app: AppEntry): String = AppOverrides.key(app.packageName, app.activityName)

/** Grid layout offsets are integer pixels. Drag state uses float offsets for smooth motion. */
fun IntOffset.toViewportOffset(): Offset = Offset(x.toFloat(), y.toFloat())

/**
 * Drag state of the APPS grid.
 * [topLeft] and [grab] are in grid viewport pixels.
 * [workingApps] is the live list during a drag, so reorders never wait for a data refresh.
 */
@Stable
class AppGridDragState {
    var key: String? by mutableStateOf(null)
        private set
    var tileSize by mutableStateOf(IntSize.Zero)
        private set
    var grab by mutableStateOf(Offset.Zero)
        private set
    var topLeft by mutableStateOf(Offset.Zero)
    var slotTopLeft by mutableStateOf(Offset.Zero)
    var settling: Boolean = false
    var movedDistance: Float = 0f
        private set
    var didReorder: Boolean = false
    var initialApps: List<AppEntry> = emptyList()
        private set
    var workingApps: List<AppEntry> = emptyList()

    val active: Boolean get() = key != null

    /** Center of the lifted tile in grid viewport pixels. */
    val center: Offset get() = topLeft + Offset(tileSize.width / 2f, tileSize.height / 2f)

    /** Finger or mouse position in grid viewport pixels. */
    val pointer: Offset get() = topLeft + grab

    fun start(
        key: String,
        origin: Offset,
        grab: Offset,
        size: IntSize,
        apps: List<AppEntry>,
    ) {
        this.key = key
        tileSize = size
        this.grab = grab
        topLeft = origin
        slotTopLeft = origin
        settling = false
        movedDistance = 0f
        didReorder = false
        initialApps = apps
        workingApps = apps
    }

    fun dragBy(delta: Offset) {
        topLeft += delta
        movedDistance += delta.getDistance()
    }

    fun stop() {
        key = null
        tileSize = IntSize.Zero
        grab = Offset.Zero
        topLeft = Offset.Zero
        slotTopLeft = Offset.Zero
        settling = false
        movedDistance = 0f
        didReorder = false
        initialApps = emptyList()
        workingApps = emptyList()
    }
}

/**
 * Finds the slot under the lifted tile and moves the app to that index.
 * Returns true when the visible order changed.
 */
fun updateGridHoverTarget(
    dragState: AppGridDragState,
    gridState: LazyGridState,
    onReorder: (List<AppEntry>) -> Unit,
): Boolean {
    val draggedKey = dragState.key ?: return false
    val center = dragState.center
    val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
        center.x >= info.offset.x &&
            center.x < info.offset.x + info.size.width &&
            center.y >= info.offset.y &&
            center.y < info.offset.y + info.size.height
    } ?: return false
    val targetKey = hit.key as? String ?: return false
    dragState.slotTopLeft = hit.offset.toViewportOffset()
    if (targetKey == draggedKey) return false
    val apps = dragState.workingApps
    val from = apps.indexOfFirst { appKey(it) == draggedKey }
    val to = apps.indexOfFirst { appKey(it) == targetKey }
    if (from < 0 || to < 0 || from == to) return false
    val next = apps.toMutableList()
    val item = next.removeAt(from)
    next.add(to, item)
    dragState.workingApps = next
    dragState.didReorder = true
    onReorder(next)
    return true
}

/**
 * Tile gestures: tap, long press and drag.
 * Touch scrolls the grid until a long press lifts the tile. A mouse drag lifts it after the touch slop.
 * Events stay unconsumed until the gesture is clear, so normal scroll still works.
 */
@Composable
fun Modifier.appGridItemGestures(
    appKey: String,
    interactionSource: MutableInteractionSource,
    canReorder: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
): Modifier {
    val indication = LocalIndication.current
    return this
        // Focus target for controller and keyboard navigation. Center or enter opens the app.
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val code = event.nativeKeyEvent.keyCode
            if (code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                code == android.view.KeyEvent.KEYCODE_ENTER ||
                code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
            ) {
                if (event.nativeKeyEvent.repeatCount == 0) onTap()
                true
            } else {
                false
            }
        }
        .focusable(interactionSource = interactionSource)
        .indication(interactionSource, indication)
        .pointerInput(appKey, canReorder) {
            while (true) {
                val down = awaitPointerEventScope { awaitFirstDown(requireUnconsumed = false) }
                val pointerId = down.id
                val isMouse = down.type == PointerType.Mouse
                val slop = viewConfiguration.touchSlop
                val press = PressInteraction.Press(down.position)
                interactionSource.tryEmit(press)

                val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    awaitPointerEventScope {
                        waitEarly(down, isMouse, canReorder, slop)
                    }
                }

                var startDrag = false
                var startDelta: Offset? = null
                when (early) {
                    is EarlyResult.Up -> {
                        interactionSource.tryEmit(PressInteraction.Release(press))
                        onTap()
                        continue
                    }
                    EarlyResult.Cancel, EarlyResult.Scroll -> {
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                        continue
                    }
                    is EarlyResult.MouseDrag -> {
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                        startDrag = true
                        startDelta = early.delta
                    }
                    null -> {
                        // Long press reached.
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                        if (!canReorder) {
                            onLongPress()
                            continue
                        }
                        startDrag = true
                    }
                }

                if (startDrag) {
                    onDragStart(down.position)
                    startDelta?.let(onDrag)
                    awaitPointerEventScope {
                        dragUntilUp(pointerId, onDrag, onDragEnd, onDragCancel)
                    }
                }
            }
        }
}

private suspend fun AwaitPointerEventScope.waitEarly(
    down: PointerInputChange,
    isMouse: Boolean,
    canReorder: Boolean,
    slop: Float,
): EarlyResult {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id }
            ?: return EarlyResult.Cancel
        if (!change.pressed || change.changedToUpIgnoreConsumed()) return EarlyResult.Up
        if (change.isConsumed) return EarlyResult.Cancel
        val delta = change.position - down.position
        if (delta.getDistance() > slop) {
            if (isMouse && canReorder) {
                change.consume()
                return EarlyResult.MouseDrag(delta)
            }
            return if (isMouse) EarlyResult.Cancel else EarlyResult.Scroll
        }
    }
}

private sealed interface EarlyResult {
    data object Up : EarlyResult
    data object Cancel : EarlyResult
    data object Scroll : EarlyResult
    data class MouseDrag(val delta: Offset) : EarlyResult
}

private suspend fun AwaitPointerEventScope.dragUntilUp(
    pointerId: PointerId,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Main)
        val change = event.changes.firstOrNull { it.id == pointerId }
        if (change == null) {
            onDragCancel()
            return
        }
        if (!change.pressed || change.changedToUpIgnoreConsumed()) {
            change.consume()
            onDragEnd()
            return
        }
        if (change.isConsumed) {
            onDragCancel()
            return
        }
        val delta = change.positionChange()
        change.consume()
        if (delta != Offset.Zero) onDrag(delta)
    }
}
