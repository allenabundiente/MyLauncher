package com.example.rigellauncher.ui

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.plugin.ControllerPromptFamilies
import com.example.rigellauncher.plugin.ControllerPromptInput
import com.example.rigellauncher.plugin.ControllerPromptStyles
import com.example.rigellauncher.plugin.RigelPalette
import com.example.rigellauncher.theme.LocalRigelPalette

/** Current prompt family, style and last input mode. */
@Immutable
data class ControllerPromptState(
    val lastInput: String = ControllerPromptInput.TOUCH,
    val overrideFamily: String = ControllerPromptFamilies.AUTO,
    val style: String = ControllerPromptStyles.DEFAULT,
    val connectedFamily: String? = null,
    val connectedName: String? = null,
) {
    /** Family used for controller prompts. AUTO uses the connected pad type. */
    val resolvedFamily: String
        get() = when (overrideFamily) {
            ControllerPromptFamilies.AUTO -> when (lastInput) {
                ControllerPromptInput.KEYBOARD -> ControllerPromptFamilies.KEYBOARD
                ControllerPromptInput.CONTROLLER -> connectedFamily ?: ControllerPromptFamilies.XBOX
                else -> connectedFamily ?: ControllerPromptFamilies.XBOX
            }
            else -> overrideFamily
        }

    /** Family shown in the CONFIG sample even while the last input is touch. */
    val previewFamily: String
        get() = if (overrideFamily == ControllerPromptFamilies.AUTO) {
            connectedFamily ?: ControllerPromptFamilies.XBOX
        } else {
            overrideFamily
        }
}

val LocalControllerPrompts = staticCompositionLocalOf { ControllerPromptState() }

class ControllerPromptTracker(
    val state: ControllerPromptState,
    val modifier: Modifier,
)

private val PAD_KEYCODES = setOf(
    KeyEvent.KEYCODE_BUTTON_A,
    KeyEvent.KEYCODE_BUTTON_B,
    KeyEvent.KEYCODE_BUTTON_X,
    KeyEvent.KEYCODE_BUTTON_Y,
    KeyEvent.KEYCODE_BUTTON_L1,
    KeyEvent.KEYCODE_BUTTON_R1,
    KeyEvent.KEYCODE_BUTTON_L2,
    KeyEvent.KEYCODE_BUTTON_R2,
    KeyEvent.KEYCODE_BUTTON_START,
    KeyEvent.KEYCODE_BUTTON_SELECT,
    KeyEvent.KEYCODE_BUTTON_MODE,
    KeyEvent.KEYCODE_BUTTON_THUMBL,
    KeyEvent.KEYCODE_BUTTON_THUMBR,
)

/**
 * Tracks the last input type for the whole launcher and the connected pad family.
 * Attach [ControllerPromptTracker.modifier] to the root container.
 */
@Composable
fun rememberControllerPromptTracker(
    overrideFamily: String,
    style: String,
): ControllerPromptTracker {
    val context = LocalContext.current
    val inputManager = remember(context) {
        context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    }
    val lastInput = remember { mutableStateOf(ControllerPromptInput.TOUCH) }
    val connectedFamily = remember { mutableStateOf<String?>(null) }
    val connectedName = remember { mutableStateOf<String?>(null) }

    DisposableEffect(inputManager) {
        fun refreshPads() {
            val manager = inputManager ?: return
            var family: String? = null
            var name: String? = null
            val ids: IntArray = runCatching { manager.inputDeviceIds }.getOrDefault(IntArray(0))
            for (id in ids) {
                val device = runCatching { manager.getInputDevice(id) }.getOrNull() ?: continue
                val sources = device.sources
                val isPad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                if (isPad) {
                    family = ControllerPromptFamilies.detect(device.name, device.vendorId)
                    name = device.name?.takeIf { it.isNotBlank() } ?: "GAMEPAD"
                    break
                }
            }
            connectedFamily.value = family
            connectedName.value = name
        }
        refreshPads()
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshPads()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshPads()
            override fun onInputDeviceChanged(deviceId: Int) = refreshPads()
        }
        runCatching { inputManager?.registerInputDeviceListener(listener, null) }
        onDispose { runCatching { inputManager?.unregisterInputDeviceListener(listener) } }
    }

    val modifier = remember {
        Modifier
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    val native = event.nativeKeyEvent
                    val fromPad = (native.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                        native.keyCode in PAD_KEYCODES
                    lastInput.value = if (fromPad) {
                        ControllerPromptInput.CONTROLLER
                    } else {
                        ControllerPromptInput.KEYBOARD
                    }
                }
                false
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Scroll) {
                            val touch = event.changes.any { it.type == PointerType.Touch }
                            lastInput.value = if (touch) {
                                ControllerPromptInput.TOUCH
                            } else {
                                ControllerPromptInput.KEYBOARD
                            }
                        }
                    }
                }
            }
    }

    val state = ControllerPromptState(
        lastInput = lastInput.value,
        overrideFamily = ControllerPromptFamilies.clean(overrideFamily),
        style = ControllerPromptStyles.clean(style),
        connectedFamily = connectedFamily.value,
        connectedName = connectedName.value,
    )
    return ControllerPromptTracker(state, modifier)
}

/** One hint item: a touch chip or one or more prompt glyphs plus a short label. */
data class PromptHint(
    val label: String,
    val actions: List<String> = emptyList(),
    val chip: String? = null,
)

fun promptHints(state: ControllerPromptState): List<PromptHint> {
    if (state.lastInput == ControllerPromptInput.TOUCH) {
        return listOf(
            PromptHint(label = "OPEN", chip = "TAP"),
            PromptHint(label = "APP ACTIONS", chip = "HOLD"),
        )
    }
    return controllerPromptHints(state.resolvedFamily)
}

fun controllerPromptHints(family: String): List<PromptHint> {
    val clean = ControllerPromptFamilies.clean(family)
    if (clean == ControllerPromptFamilies.KEYBOARD) {
        return listOf(
            PromptHint(
                label = "MOVE",
                actions = listOf("move_up", "move_down", "move_left", "move_right"),
            ),
            PromptHint(label = "LAUNCH", actions = listOf("confirm")),
            PromptHint(label = "HOME", actions = listOf("back")),
        )
    }
    return listOf(
        PromptHint(label = "MOVE", actions = listOf("move")),
        PromptHint(label = "LAUNCH", actions = listOf("confirm")),
        PromptHint(label = "HOME", actions = listOf("back")),
        PromptHint(label = "TABS", actions = listOf("prev", "next")),
        PromptHint(label = "GAMES / ALL", actions = listOf("toggle")),
    )
}

/**
 * Recolors the source raster to a two-tone theme glyph:
 * the dark keycap becomes palette.surfaceContrast and the symbol becomes palette.textOnDark.
 */
private fun promptColorFilter(palette: RigelPalette): ColorFilter {
    val back = palette.surfaceContrast
    val ink = palette.textOnDark
    val lr = 0.299f
    val lg = 0.587f
    val lb = 0.114f
    val dr = ink.red - back.red
    val dg = ink.green - back.green
    val db = ink.blue - back.blue
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                lr * dr, lg * dr, lb * dr, 0f, back.red * 255f,
                lr * dg, lg * dg, lb * dg, 0f, back.green * 255f,
                lr * db, lg * db, lb * db, 0f, back.blue * 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

@Composable
fun PromptGlyph(
    family: String,
    style: String,
    action: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val context = LocalContext.current
    val palette = LocalRigelPalette.current
    val assetFamily = ControllerPromptFamilies.assetKey(family)
    val cleanStyle = ControllerPromptStyles.clean(style)
    val resId = remember(context, assetFamily, cleanStyle, action) {
        context.resources.getIdentifier(
            "prompt_${assetFamily}_${cleanStyle}_${action}",
            "drawable",
            context.packageName,
        )
    }
    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            colorFilter = promptColorFilter(palette),
            modifier = modifier.size(size),
        )
    }
}

/** Reusable hint strip. Uses touch chips or prompt glyphs from the current state. */
@Composable
fun PromptHintBar(
    hints: List<PromptHint>,
    family: String,
    style: String,
    modifier: Modifier = Modifier,
    background: Boolean = true,
) {
    val palette = LocalRigelPalette.current
    val shape = RoundedCornerShape(999.dp)
    val base = if (background) {
        modifier
            .clip(shape)
            .background(palette.surfaceContrast.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    } else {
        modifier.padding(horizontal = 2.dp)
    }
    Row(
        modifier = base.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        hints.forEach { hint ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hint.chip != null) {
                    TouchChip(text = hint.chip)
                } else {
                    hint.actions.forEach { action ->
                        PromptGlyph(
                            family = family,
                            style = style,
                            action = action,
                            size = if (action.startsWith("move_")) 17.dp else 21.dp,
                        )
                    }
                }
                Text(
                    text = hint.label,
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TouchChip(text: String) {
    val palette = LocalRigelPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (text == "HOLD") palette.accentAmber else palette.accentCoral)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = palette.bg,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}
