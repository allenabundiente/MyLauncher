package com.example.lynlauncher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.FocusRingColors
import com.example.lynlauncher.plugin.KeyMappings
import com.example.lynlauncher.plugin.ValueClamp
import com.example.lynlauncher.theme.LocalLynDesign
import com.example.lynlauncher.theme.LocalLynPalette

/** Saved key mappings for the whole launcher. */
val LocalKeyMappings = staticCompositionLocalOf { KeyMappings.DEFAULT }

/**
 * Bridge between the shell and the active screen for controller actions that depend on
 * what is on screen: BACK closes the topmost dialog or edit mode, CONTEXT opens the menu
 * of the focused item. Screens set handlers while they are composed.
 */
@Stable
class ControllerBridge {
    private var backOwner: Any? = null
    private var contextOwner: Any? = null
    private var desktopBackOwner: Any? = null
    var backHandler: (() -> Boolean)? = null
    var contextHandler: (() -> Boolean)? = null
    /** Desktop shell BACK handler: overlays, folders and windows. Kept apart from panel handlers. */
    var desktopBackHandler: (() -> Boolean)? = null
    /** True while HOME edit mode is open, so PREV/NEXT page keys resize the selected card. */
    var editing: Boolean by mutableStateOf(false)
    /** True while the desktop search overlay is open and handles its own keys. */
    var desktopSearchKeys: Boolean by mutableStateOf(false)
    /** True while the desktop radial menu is open and handles direction and confirm keys. */
    var desktopRadialOpen: Boolean by mutableStateOf(false)
    /** Moves the edited card by grid cells (dx, dy). Returns true when a card was found. */
    var editMove: ((Int, Int) -> Boolean)? = null
    /** Resizes the edited card by cells (dw, dh). Returns true when a card was found. */
    var editResize: ((Int, Int) -> Boolean)? = null

    fun handleBack(): Boolean = backHandler?.invoke() ?: false
    fun handleDesktopBack(): Boolean = desktopBackHandler?.invoke() ?: false
    fun handleContext(): Boolean = contextHandler?.invoke() ?: false

    /** Sets the desktop shell BACK handler for [owner]. Null clears it only while [owner] holds it. */
    fun setDesktopBack(owner: Any, handler: (() -> Boolean)?) {
        if (handler == null) {
            if (desktopBackOwner === owner) {
                desktopBackHandler = null
                desktopBackOwner = null
            }
        } else {
            desktopBackHandler = handler
            desktopBackOwner = owner
        }
    }

    /** Sets the BACK handler for [owner]. A null handler clears it only while [owner] holds it. */
    fun setBack(owner: Any, handler: (() -> Boolean)?) {
        if (handler == null) {
            if (backOwner === owner) {
                backHandler = null
                backOwner = null
            }
        } else {
            backHandler = handler
            backOwner = owner
        }
    }

    /** Sets the CONTEXT handler for [owner]. A null handler clears it only while [owner] holds it. */
    fun setContext(owner: Any, handler: (() -> Boolean)?) {
        if (handler == null) {
            if (contextOwner === owner) {
                contextHandler = null
                contextOwner = null
            }
        } else {
            contextHandler = handler
            contextOwner = owner
        }
    }
}

val LocalControllerBridge = staticCompositionLocalOf { ControllerBridge() }

/**
 * Turns SELECT into a center-key click on the focused control.
 * Returns true when the focused control consumed it. When it returns false, the caller lets
 * the original mapped key pass through, so controls that handle SELECT themselves still work.
 */
internal fun dispatchCenterClick(view: android.view.View): Boolean {
    val down = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER)
    val up = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER)
    val handled = view.dispatchKeyEvent(down)
    view.dispatchKeyEvent(up)
    return handled
}

/**
 * Runs [onConfirm] when the focused item gets SELECT: the mapped key, or a native
 * D-pad center / enter key. Press and release are consumed, so a clickable under this
 * modifier never fires a second time.
 */
@Composable
fun Modifier.navConfirm(enabled: Boolean = true, onConfirm: () -> Unit): Modifier {
    val mappings = LocalKeyMappings.current
    if (!enabled) return this
    return this.onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val code = native.keyCode
        val action = mappings.actionFor(code)
        val isCenter = code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
            code == android.view.KeyEvent.KEYCODE_ENTER ||
            code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
        if (action == ControlActions.CONFIRM || isCenter) {
            if (event.type == KeyEventType.KeyDown && native.repeatCount == 0) onConfirm()
            true
        } else {
            false
        }
    }
}

/** Clickable that also reacts to SELECT everywhere: dock pages, cards, chips, rows and dialogs. */
@Composable
fun Modifier.navClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this
    .navConfirm(enabled = enabled, onConfirm = onClick)
    .clickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)

/** Combined clickable with the same universal SELECT support. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.navCombinedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = this
    .navConfirm(enabled = enabled, onConfirm = onClick)
    .combinedClickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onLongClickLabel = onLongClickLabel,
        onLongClick = onLongClick,
        onDoubleClick = onDoubleClick,
        onClick = onClick,
    )

/**
 * Makes a slider reachable with the controller. Left and right on the D-pad change the value.
 */
@Composable
fun Modifier.navSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
): Modifier {
    val mappings = LocalKeyMappings.current
    return this
        .focusable()
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val native = event.nativeKeyEvent
            val code = native.keyCode
            val action = mappings.actionFor(code)
            val left = action == ControlActions.MOVE_LEFT || code == android.view.KeyEvent.KEYCODE_DPAD_LEFT
            val right = action == ControlActions.MOVE_RIGHT || code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            if (!left && !right) return@onPreviewKeyEvent false
            val span = range.endInclusive - range.start
            if (span <= 0f) return@onPreviewKeyEvent true
            val step = span / 20f
            val next = (value + if (right) step else -step).coerceIn(range.start, range.endInclusive)
            if (next != value) onValueChange(next)
            true
        }
}

/** Remembers the last focused control so a dialog can put focus back on it when it closes. */
@Stable
internal object FocusMemory {
    private var last: FocusRequester? = null

    fun record(requester: FocusRequester) {
        last = requester
    }

    fun opener(): FocusRequester? = last
}

/** Puts focus back on the control that opened a dialog, after the dialog window is gone. */
internal fun restoreFocusToOpener(opener: FocusRequester?) {
    if (opener == null) return
    val handler = android.os.Handler(android.os.Looper.getMainLooper())
    handler.postDelayed({ runCatching { opener.requestFocus() } }, 100L)
}

/**
 * Visible focus ring for controller and keyboard focus.
 * The chain shape stays the same when focus changes, so the focus target never resets.
 * A focused item scrolls into view inside a scrollable section or dialog.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.navFocus(shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    val palette = LocalLynPalette.current
    val design = LocalLynDesign.current
    val ringColor = when (FocusRingColors.clean(design.focusRingColor)) {
        FocusRingColors.CORAL -> palette.accentCoral
        FocusRingColors.ROSE -> palette.accentRose
        FocusRingColors.WHITE -> palette.textOnDark
        else -> palette.accentAmber
    }
    val ringWidth = ValueClamp.focusRingWidth(design.focusRingWidthDp).dp
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    // A short spring bounce on focus shows the controller cursor without hiding the ring.
    val focusScale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "focusBounce",
    )
    LaunchedEffect(focused) {
        if (focused) runCatching { bringIntoView.bringIntoView() }
    }
    return this
        .focusRequester(focusRequester)
        .onFocusChanged { state ->
            focused = state.isFocused || state.hasFocus
            if (state.isFocused) FocusMemory.record(focusRequester)
        }
        .bringIntoViewRequester(bringIntoView)
        .graphicsLayer {
            scaleX = focusScale
            scaleY = focusScale
        }
        .border(ringWidth, if (focused) ringColor else Color.Transparent, shape)
}

/**
 * Root modifier for dialogs: takes focus when the dialog opens and handles the mapped BACK key.
 * Other keys pass to the focused button inside the dialog.
 */
@Composable
fun Modifier.controllerDialog(onBack: () -> Unit): Modifier {
    val mappings = LocalKeyMappings.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    var selfFocused by remember { mutableStateOf(false) }
    val opener = remember { FocusMemory.opener() }
    // Dialogs grow and fade in quickly so they feel attached to the button that opened them.
    val appear = remember {
        androidx.compose.animation.core.Animatable(0f)
    }
    LaunchedEffect(Unit) {
        runCatching {
            appear.animateTo(1f, androidx.compose.animation.core.tween(170))
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching {
            focusRequester.requestFocus()
            // Start on the first button, not on the dialog frame.
            if (!focusManager.moveFocus(FocusDirection.Next)) {
                focusManager.moveFocus(FocusDirection.Next)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { restoreFocusToOpener(opener) }
    }
    return this
        .graphicsLayer {
            val t = appear.value
            alpha = 0.55f + 0.45f * t
            val scale = 0.94f + 0.06f * t
            scaleX = scale
            scaleY = scale
        }
        .focusRequester(focusRequester)
        .onFocusChanged { selfFocused = it.isFocused }
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val native = event.nativeKeyEvent
            val repeat = native.repeatCount
            val action = mappings.actionFor(native.keyCode)
            when (action) {
                ControlActions.BACK -> {
                    if (repeat == 0) onBack()
                    true
                }
                ControlActions.CONFIRM -> {
                    if (repeat > 0) return@onPreviewKeyEvent true
                    // Native center and enter keys already activate focused buttons.
                    if (native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                        native.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                        native.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                    ) {
                        return@onPreviewKeyEvent false
                    }
                    dispatchCenterClick(view)
                }
                ControlActions.MOVE_UP, ControlActions.MOVE_DOWN,
                ControlActions.MOVE_LEFT, ControlActions.MOVE_RIGHT -> {
                    val isDpad = when (action) {
                        ControlActions.MOVE_UP -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP
                        ControlActions.MOVE_DOWN -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN
                        ControlActions.MOVE_LEFT -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT
                        else -> native.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT
                    }
                    // From the dialog frame, enter at the first button.
                    if (selfFocused) {
                        if (repeat == 0) focusManager.moveFocus(FocusDirection.Next)
                        return@onPreviewKeyEvent true
                    }
                    if (isDpad) return@onPreviewKeyEvent false
                    if (repeat == 0) {
                        val direction = when (action) {
                            ControlActions.MOVE_UP -> FocusDirection.Up
                            ControlActions.MOVE_DOWN -> FocusDirection.Down
                            ControlActions.MOVE_LEFT -> FocusDirection.Left
                            else -> FocusDirection.Right
                        }
                        if (!focusManager.moveFocus(direction)) {
                            focusManager.moveFocus(FocusDirection.Next)
                        }
                    }
                    true
                }
                else -> false
            }
        }
        .focusable()
}
