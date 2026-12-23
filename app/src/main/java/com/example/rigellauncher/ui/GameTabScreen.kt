package com.example.rigellauncher.ui

import android.content.Context
import android.hardware.input.InputManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.feedback.LocalRigelFeedback
import com.example.rigellauncher.theme.LocalRigelClean
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette

/**
 * GAME mode deck.
 * Shows game apps in a big arcade grid with a focus ring.
 * Controller: D-pad or left stick moves, A launches, B or BACK goes HOME, L1/R1 change tabs, X switches GAMES/ALL.
 * Touch: tap a tile to launch it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GameTabScreen(
    apps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onGoHome: () -> Unit,
    onSelectTab: (RigelTab) -> Unit,
    onAppLongPress: (AppEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val clean = LocalRigelClean.current
    val geometry = LocalRigelGeometry.current
    val gap = geometry.gridGapDp.dp
    val radius = geometry.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    val feedback = LocalRigelFeedback.current
    val context = LocalContext.current
    val prompts = LocalControllerPrompts.current

    var showAll by rememberSaveable { mutableStateOf(false) }
    val listed = remember(apps, showAll) { if (showAll) apps else apps.filter { it.isGame } }
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var lastInput by remember { mutableStateOf("WAITING FOR INPUT") }
    val gamepads = remember { mutableStateListOf<String>() }
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val lastStickAt = remember { mutableLongStateOf(0L) }

    val inputManager = remember(context) {
        context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    }

    fun refreshPads() {
        gamepads.clear()
        val manager = inputManager ?: return
        val ids: IntArray = manager.inputDeviceIds
        for (id in ids) {
            val device = runCatching { manager.getInputDevice(id) }.getOrNull() ?: continue
            if (device.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD) {
                gamepads.add(device.name?.takeIf { it.isNotBlank() } ?: "GAMEPAD")
            }
        }
    }

    DisposableEffect(inputManager) {
        refreshPads()
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshPads()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshPads()
            override fun onInputDeviceChanged(deviceId: Int) = refreshPads()
        }
        runCatching { inputManager?.registerInputDeviceListener(listener, null) }
        onDispose { runCatching { inputManager?.unregisterInputDeviceListener(listener) } }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val safeIndex = selectedIndex.coerceIn(0, (listed.lastIndex).coerceAtLeast(0))
    LaunchedEffect(listed.size) {
        if (selectedIndex > listed.lastIndex) selectedIndex = listed.lastIndex.coerceAtLeast(0)
    }
    LaunchedEffect(safeIndex, listed.size) {
        if (listed.isNotEmpty()) runCatching { gridState.animateScrollToItem(safeIndex) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cols = (maxWidth / 132.dp).toInt().coerceIn(2, 6)

        fun moveSelection(delta: Int) {
            if (listed.isEmpty()) return
            selectedIndex = (safeIndex + delta).coerceIn(0, listed.lastIndex)
        }

        fun launchSelected() {
            listed.getOrNull(safeIndex)?.let { app ->
                feedback?.mediaButton()
                onLaunchApp(app)
            }
        }

        fun cycleTab(delta: Int) {
            val entries = RigelTab.entries
            val current = entries.indexOf(RigelTab.GAME).coerceAtLeast(0)
            onSelectTab(entries[(current + delta + entries.size) % entries.size])
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val code = event.nativeKeyEvent.keyCode
                    val repeat = event.nativeKeyEvent.repeatCount
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            moveSelection(-cols); lastInput = "PAD: D-PAD UP"; true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            moveSelection(cols); lastInput = "PAD: D-PAD DOWN"; true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            moveSelection(-1); lastInput = "PAD: D-PAD LEFT"; true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            moveSelection(1); lastInput = "PAD: D-PAD RIGHT"; true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
                        KeyEvent.KEYCODE_BUTTON_A -> {
                            if (repeat == 0) {
                                lastInput = "PAD: A / OK"
                                launchSelected()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BACK -> {
                            if (repeat == 0) {
                                lastInput = if (code == KeyEvent.KEYCODE_BACK) "PAD: BACK" else "PAD: B"
                                feedback?.dockTap()
                                onGoHome()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_L1 -> {
                            if (repeat == 0) {
                                lastInput = "PAD: L1"
                                cycleTab(-1)
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_START -> {
                            if (repeat == 0) {
                                lastInput = if (code == KeyEvent.KEYCODE_BUTTON_START) "PAD: START" else "PAD: R1"
                                cycleTab(1)
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_SELECT -> {
                            if (repeat == 0) {
                                lastInput = "PAD: X"
                                showAll = !showAll
                                selectedIndex = 0
                            }
                            true
                        }
                        else -> false
                    }
                }
                .pointerInteropFilter { event ->
                    if (event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK) {
                        return@pointerInteropFilter false
                    }
                    if (event.actionMasked == MotionEvent.ACTION_MOVE || event.actionMasked == MotionEvent.ACTION_DOWN) {
                        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                        val x = if (hatX != 0f) hatX else event.getAxisValue(MotionEvent.AXIS_X)
                        val y = if (hatY != 0f) hatY else event.getAxisValue(MotionEvent.AXIS_Y)
                        val now = SystemClock.uptimeMillis()
                        if (now - lastStickAt.longValue > 170L) {
                            when {
                                y < -0.6f -> {
                                    moveSelection(-cols); lastInput = "PAD: STICK UP"; lastStickAt.longValue = now
                                }
                                y > 0.6f -> {
                                    moveSelection(cols); lastInput = "PAD: STICK DOWN"; lastStickAt.longValue = now
                                }
                                x < -0.6f -> {
                                    moveSelection(-1); lastInput = "PAD: STICK LEFT"; lastStickAt.longValue = now
                                }
                                x > 0.6f -> {
                                    moveSelection(1); lastInput = "PAD: STICK RIGHT"; lastStickAt.longValue = now
                                }
                            }
                        }
                    }
                    true
                }
                .focusable()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            val showHeader = !clean.hideTitles || !clean.hideSubtitles
            val showPadChip = !clean.hideStatusLabels
            if (showHeader || showPadChip) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showHeader) {
                        Column {
                            if (!clean.hideTitles) {
                                Text(
                                    text = "GAME // ARCADE DECK",
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.2.sp,
                                )
                            }
                            if (!clean.hideSubtitles) {
                                Text(
                                    text = "GAME MODE",
                                    color = palette.accentAmber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp,
                                )
                            }
                        }
                    }
                    val padConnected = gamepads.isNotEmpty()
                    if (showPadChip) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background((if (padConnected) palette.accentAmber else palette.surfaceSecondary).copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (padConnected) "PAD CONNECTED" else "NO PAD · TOUCH OK",
                                color = if (padConnected) palette.accentAmber else palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glass(palette.surfaceContrast, RoundedCornerShape(radius))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (!clean.hideStatusLabels) {
                            Text(
                                text = "CONTROLLER",
                                color = palette.accentAmber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp,
                            )
                            Spacer(Modifier.height(3.dp))
                        }
                        Text(
                            text = if (gamepads.isEmpty()) "PLUG IN A GAMEPAD OR USE TOUCH" else gamepads.joinToString(" / ").take(34),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!clean.hideStatusLabels) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "LAST INPUT // $lastInput",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModeChip("GAMES", selected = !showAll) { showAll = false; selectedIndex = 0 }
                        ModeChip("ALL", selected = showAll) { showAll = true; selectedIndex = 0 }
                    }
                }
            }

            if (listed.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .glass(palette.surfaceContrast, RoundedCornerShape(radius))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NO GAME APPS FOUND",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Games are apps that declare the game category. Tap ALL to show every app.",
                            color = palette.surfaceSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = listed,
                        key = { _, app -> app.packageName + "/" + app.activityName },
                    ) { index, app ->
                        GameTile(
                            app = app,
                            index = index,
                            selected = index == safeIndex,
                            accent = when (index % 3) {
                                0 -> palette.accentCoral
                                1 -> palette.accentAmber
                                else -> palette.accentRose
                            },
                            iconShape = iconShape,
                            onClick = {
                                selectedIndex = index
                                runCatching { focusRequester.requestFocus() }
                                feedback?.mediaButton()
                                onLaunchApp(app)
                            },
                            onLongClick = { onAppLongPress(app) },
                        )
                    }
                }
            }

            if (!clean.hideControllerHelp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    PromptHintBar(
                        hints = promptHints(prompts),
                        family = prompts.resolvedFamily,
                        style = prompts.style,
                        modifier = Modifier.fillMaxWidth(),
                        background = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalRigelPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.2f))
            .semantics { this.selected = selected }
            .clickable(onClickLabel = "Show $label") { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameTile(
    app: AppEntry,
    index: Int,
    selected: Boolean,
    accent: Color,
    iconShape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val palette = LocalRigelPalette.current
    val clean = LocalRigelClean.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    val icon = rememberAppIcon(app)
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, shape)
            .then(if (selected) Modifier.border(2.dp, palette.accentCoral, shape) else Modifier)
            .semantics {
                contentDescription = app.label
                this.selected = selected
            }
            .combinedClickable(
                onClickLabel = "Launch ${app.label}",
                onLongClickLabel = "App actions",
                onLongClick = onLongClick,
            ) { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!clean.hideStatusLabels) {
                Text(
                    text = index.plus(1).toString().padStart(2, '0'),
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            if (selected) {
                Text(
                    text = "●",
                    color = palette.accentCoral,
                    fontSize = 9.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(iconShape)
                .background(palette.surfacePrimary),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = icon
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = palette.textOnLight,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                )
            }
        }
        if (!clean.hideAppNames) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = app.label,
                color = palette.textOnDark,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        if (!clean.hideControllerHelp) {
            Spacer(Modifier.height(8.dp))
            val prompts = LocalControllerPrompts.current
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) palette.accentCoral else accent.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (selected && prompts.lastInput != com.example.rigellauncher.plugin.ControllerPromptInput.TOUCH) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PromptGlyph(
                            family = prompts.resolvedFamily,
                            style = prompts.style,
                            action = "confirm",
                            size = 13.dp,
                        )
                        Text(
                            text = "LAUNCH",
                            color = palette.bg,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                        )
                    }
                } else {
                    Text(
                        text = if (selected) "TAP TO OPEN" else "PLAY",
                        color = if (selected) palette.bg else accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
