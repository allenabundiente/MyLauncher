package com.example.lynlauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.KeyMappings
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
    var backHandler: (() -> Boolean)? = null
    var contextHandler: (() -> Boolean)? = null
    /** True while HOME edit mode is open, so PREV/NEXT page keys resize the selected card. */
    var editing: Boolean = false
    /** Moves the edited card by grid cells (dx, dy). Returns true when a card was found. */
    var editMove: ((Int, Int) -> Boolean)? = null
    /** Resizes the edited card by cells (dw, dh). Returns true when a card was found. */
    var editResize: ((Int, Int) -> Boolean)? = null

    fun handleBack(): Boolean = backHandler?.invoke() ?: false
    fun handleContext(): Boolean = contextHandler?.invoke() ?: false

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
 * Visible focus highlight for controller and keyboard focus.
 * The chain shape stays the same when focus changes, so the focus target never resets.
 * A focused item scrolls into view inside a scrollable section or dialog.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.navFocus(shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    val palette = LocalLynPalette.current
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) runCatching { bringIntoView.bringIntoView() }
    }
    return this
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .bringIntoViewRequester(bringIntoView)
        .border(2.dp, if (focused) palette.accentAmber else Color.Transparent, shape)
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
    LaunchedEffect(Unit) {
        runCatching {
            focusRequester.requestFocus()
            // Start on the first button, not on the dialog frame.
            focusManager.moveFocus(FocusDirection.Next)
        }
    }
    return this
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
                    view.dispatchKeyEvent(
                        android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER),
                    )
                    view.dispatchKeyEvent(
                        android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER),
                    )
                    true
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
