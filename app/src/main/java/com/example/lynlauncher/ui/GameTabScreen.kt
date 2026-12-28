package com.example.lynlauncher.ui

import android.content.Context
import android.hardware.input.InputManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.GameRules
import com.example.lynlauncher.plugin.KeyMappings
import com.example.lynlauncher.plugin.LynGameIntro
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Bright accent colors from the reference arcade deck. */
private val ArcadeCyan = Color(0xFF8BE9FF)
private val ArcadeGreen = Color(0xFFB4FF5C)
private val ArcadeGreenInk = Color(0xFF1A2410)

/**
 * GAME mode arcade deck.
 * A cover-flow carousel of large rounded app icons: the center tile is big, the side tiles
 * shrink, tilt back and fade. The selected app shows its name in a pill under the icon.
 * The last card, ADD MORE GAMES, opens a picker for apps Android does not mark as games.
 * Controller: D-pad or stick moves, A launches, X changes view (GAMES/ALL), Y toggles favorite,
 * B or BACK goes back one page, L1/R1 change tabs. Touch: swipe the deck, tap a tile to launch it.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun GameTabScreen(
    apps: List<AppEntry>,
    intro: LynGameIntro = LynGameIntro(),
    keyMappings: KeyMappings = KeyMappings.DEFAULT,
    deck: String = GameRules.DECK_GAMES,
    favoritesFirst: Boolean = false,
    showAddTile: Boolean = true,
    onSearch: () -> Unit = {},
    onLaunchApp: (AppEntry) -> Unit,
    onBack: () -> Unit,
    onSelectTab: (LynTab) -> Unit,
    onSetGame: (AppEntry, Boolean) -> Unit = { _, _ -> },
    onSetFavorite: (AppEntry, Boolean) -> Unit = { _, _ -> },
    onAppLongPress: (AppEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val effects = LocalLynEffects.current
    val geometry = LocalLynGeometry.current
    val radius = geometry.cardRadiusDp.dp
    val feedback = LocalLynFeedback.current
    val context = LocalContext.current
    val prompts = LocalControllerPrompts.current
    val density = LocalDensity.current

    // The intro plays each time GAME mode opens. Any key or tap skips it.
    // Reduced motion skips the intro.
    var showIntro by remember { mutableStateOf(intro.enabled && !effects.reducedMotion) }
    LaunchedEffect(effects.reducedMotion) { if (effects.reducedMotion) showIntro = false }
    BackHandler(enabled = showIntro) { showIntro = false }
    // GAME rules pick the start view. The header chips still switch the view for this visit.
    var mode by rememberSaveable { mutableStateOf(GameRules.cleanDeck(deck)) }
    LaunchedEffect(deck) { mode = GameRules.cleanDeck(deck) }
    val showAll = mode == GameRules.DECK_ALL
    val listed = remember(apps, mode, favoritesFirst) {
        val base = when (mode) {
            GameRules.DECK_FAVORITES -> apps.filter { it.favorite }
            GameRules.DECK_ALL -> apps
            else -> apps.filter { it.isGame }
        }
        if (favoritesFirst) base.sortedByDescending { it.favorite } else base
    }
    val showAddCard = !showAll && showAddTile
    val deckCount = listed.size + if (showAddCard) 1 else 0
    var addDialog by remember { mutableStateOf(false) }
    var lastInput by remember { mutableStateOf("WAITING FOR INPUT") }
    val gamepads = remember { mutableStateListOf<String>() }
    val focusRequester = remember { FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    val listState = rememberPageLazyList("game")
    val snap = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val lastStickAt = remember { mutableLongStateOf(0L) }
    val addKey = "__add_more_games__"
    val launchKey = keyMappings.actionLabel(ControlActions.CONFIRM)
    val addables = remember(apps) { apps.filter { !it.isGame } }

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
        // Wait one frame so the deck is attached, then take focus from the dock.
        withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
    }

    val centeredIndex by remember(deckCount) {
        derivedStateOf {
            if (deckCount == 0) {
                0
            } else {
                val info = listState.layoutInfo
                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                info.visibleItemsInfo
                    .minByOrNull { abs(it.offset + it.size / 2f - center) }
                    ?.index ?: 0
            }
        }
    }
    val safeIndex = centeredIndex.coerceIn(0, (deckCount - 1).coerceAtLeast(0))

    LaunchedEffect(mode) {
        runCatching { listState.scrollToItem(0) }
    }
    LaunchedEffect(deckCount) {
        if (deckCount == 0) return@LaunchedEffect
        if (safeIndex > deckCount - 1) {
            runCatching { listState.animateScrollToItem(deckCount - 1) }
        }
    }

    fun moveSelection(delta: Int) {
        if (deckCount <= 0) return
        val target = (safeIndex + delta).coerceIn(0, deckCount - 1)
        if (target != safeIndex) {
            scope.launch { runCatching { listState.animateScrollToItem(target) } }
        }
    }

    fun launchAt(index: Int) {
        if (showAddCard && index == listed.size) {
            addDialog = true
            return
        }
        val app = listed.getOrNull(index) ?: return
        feedback?.mediaButton()
        onLaunchApp(app)
    }

    fun toggleFavoriteAt(index: Int) {
        val app = listed.getOrNull(index) ?: return
        feedback?.dockTap()
        onSetFavorite(app, !app.favorite)
    }

    fun cycleTab(delta: Int) {
        val entries = LynTab.entries
        val current = entries.indexOf(LynTab.GAME).coerceAtLeast(0)
        onSelectTab(entries[(current + delta + entries.size) % entries.size])
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val spacing = 6.dp
        val tileSize = (maxWidth * 0.34f).coerceIn(150.dp, 320.dp)
        val side = ((maxWidth - tileSize) / 2f).coerceAtLeast(0.dp)
        val stepPx = with(density) { (tileSize + spacing).toPx() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged { rootFocused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (showIntro) {
                        showIntro = false
                        return@onPreviewKeyEvent true
                    }
                    val code = event.nativeKeyEvent.keyCode
                    val repeat = event.nativeKeyEvent.repeatCount
                    val action = keyMappings.actionFor(code)
                    val confirmKey = action == ControlActions.CONFIRM ||
                        code == KeyEvent.KEYCODE_DPAD_CENTER ||
                        code == KeyEvent.KEYCODE_ENTER ||
                        code == KeyEvent.KEYCODE_NUMPAD_ENTER
                    if (confirmKey) {
                        // A focused chip or tile takes SELECT itself. On the deck frame,
                        // SELECT launches the centered tile.
                        if (!rootFocused) return@onPreviewKeyEvent false
                        if (repeat == 0) {
                            lastInput = "PAD: SELECT"
                            launchAt(safeIndex)
                        }
                        return@onPreviewKeyEvent true
                    }
                    when {
                        action == ControlActions.MOVE_LEFT || action == ControlActions.MOVE_UP ||
                            code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_UP -> {
                            moveSelection(-1); lastInput = "PAD: D-PAD"; true
                        }
                        action == ControlActions.MOVE_RIGHT || action == ControlActions.MOVE_DOWN ||
                            code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                            moveSelection(1); lastInput = "PAD: D-PAD"; true
                        }
                        action == ControlActions.BACK || code == KeyEvent.KEYCODE_ESCAPE || code == KeyEvent.KEYCODE_BACK -> {
                            if (repeat == 0) {
                                lastInput = "PAD: BACK"
                                feedback?.back()
                                onBack()
                            }
                            true
                        }
                        action == ControlActions.CONTEXT -> {
                            if (repeat == 0) {
                                val app = listed.getOrNull(safeIndex)
                                if (app != null) {
                                    lastInput = "PAD: CONTEXT"
                                    onAppLongPress(app)
                                } else if (showAddCard && safeIndex == listed.size) {
                                    addDialog = true
                                }
                            }
                            true
                        }
                        action == ControlActions.SEARCH -> {
                            if (repeat == 0) {
                                lastInput = "PAD: SEARCH"
                                onSearch()
                            }
                            true
                        }
                        action == ControlActions.PREV_PAGE -> {
                            if (repeat == 0) {
                                lastInput = "PAD: PREV"
                                cycleTab(-1)
                            }
                            true
                        }
                        action == ControlActions.NEXT_PAGE -> {
                            if (repeat == 0) {
                                lastInput = "PAD: NEXT"
                                cycleTab(1)
                            }
                            true
                        }
                        action == ControlActions.SETTINGS -> {
                            if (repeat == 0) {
                                lastInput = "PAD: SETTINGS"
                                onSelectTab(LynTab.CONFIG)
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
                    if (showIntro) {
                        if (event.actionMasked == MotionEvent.ACTION_MOVE || event.actionMasked == MotionEvent.ACTION_DOWN) {
                            showIntro = false
                        }
                        return@pointerInteropFilter true
                    }
                    if (event.actionMasked == MotionEvent.ACTION_MOVE || event.actionMasked == MotionEvent.ACTION_DOWN) {
                        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                        val x = if (hatX != 0f) hatX else event.getAxisValue(MotionEvent.AXIS_X)
                        val now = SystemClock.uptimeMillis()
                        if (now - lastStickAt.longValue > 170L) {
                            when {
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val showHeader = !clean.hideTitles || !clean.hideSubtitles
            if (showHeader || !clean.hideStatusLabels) {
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
                                    text = when (mode) {
                                        GameRules.DECK_ALL -> "ALL APPS · ${listed.size.toString().padStart(2, '0')}"
                                        GameRules.DECK_FAVORITES -> "FAVORITES · ${listed.size.toString().padStart(2, '0')}"
                                        else -> "GAME MODE · ${listed.size.toString().padStart(2, '0')} GAMES"
                                    },
                                    color = palette.accentAmber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!clean.hideStatusLabels) {
                            val padConnected = gamepads.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        (if (padConnected) palette.accentAmber else palette.surfaceSecondary)
                                            .copy(alpha = 0.18f),
                                    )
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = if (padConnected) "PAD CONNECTED" else "NO PAD · TOUCH OK",
                                    color = if (padConnected) palette.accentAmber else palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.6.sp,
                                )
                            }
                        }
                        ModeChip("GAMES", selected = mode == GameRules.DECK_GAMES) { mode = GameRules.DECK_GAMES }
                        ModeChip("FAV", selected = mode == GameRules.DECK_FAVORITES) { mode = GameRules.DECK_FAVORITES }
                        ModeChip("ALL", selected = showAll) { mode = GameRules.DECK_ALL }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (deckCount == 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NO APPS FOUND",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when (mode) {
                                GameRules.DECK_FAVORITES -> "MARK A GAME AS FAVORITE TO SHOW IT HERE"
                                GameRules.DECK_ALL -> "INSTALL APPS TO ADD GAMES"
                                else -> "PICK ALL TO SHOW EVERY APP"
                            },
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyRow(
                        state = listState,
                        flingBehavior = snap,
                        contentPadding = PaddingValues(horizontal = side),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = listed,
                            key = { _, app -> AppOverrides.key(app.packageName, app.activityName) },
                        ) { index, app ->
                            val itemKey = AppOverrides.key(app.packageName, app.activityName)
                            val normalized = arcadeOffsetFraction(listState, itemKey, stepPx)
                            ArcadeTile(
                                app = app,
                                normalized = normalized,
                                selected = index == safeIndex,
                                tileSize = tileSize,
                                launchKey = launchKey,
                                onClick = {
                                    launchAt(index)
                                },
                                onLongClick = { onAppLongPress(app) },
                                onToggleFavorite = {
                                    feedback?.dockTap()
                                    onSetFavorite(app, !app.favorite)
                                },
                            )
                        }
                        if (showAddCard) {
                            item(key = addKey) {
                                val normalized = arcadeOffsetFraction(listState, addKey, stepPx)
                                ArcadeAddTile(
                                    normalized = normalized,
                                    selected = safeIndex == listed.size,
                                    tileSize = tileSize,
                                    onClick = { addDialog = true },
                                )
                            }
                        }
                    }
                }
            }

            if (!clean.hideStatusLabels && deckCount > 1) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    PageDots(count = deckCount, current = safeIndex)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                if (!clean.hideControllerHelp) {
                    ArcadeHints(keyMappings = keyMappings, family = prompts.resolvedFamily, style = prompts.style)
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (!clean.hideStatusLabels) {
                    Column(
                        modifier = Modifier.padding(start = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = if (gamepads.isEmpty()) "PLUG IN A GAMEPAD OR USE TOUCH" else gamepads.joinToString(" / ").take(34),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "LAST INPUT // $lastInput",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
            }
        }

        if (showIntro) {
            val windowShape = RoundedCornerShape(if (maxWidth >= 600.dp) 30.dp else 26.dp)
            GameModeIntro(
                intro = intro,
                palette = palette,
                onDone = { showIntro = false },
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(30f)
                    .clip(windowShape),
            )
        }
    }

    if (addDialog) {
        AddGamesDialog(
            candidates = addables,
            onDismiss = { addDialog = false },
            onAdd = { app ->
                feedback?.mediaButton()
                onSetGame(app, true)
            },
        )
    }
}

/** Distance of one carousel item from the center, in item steps. 0 is the center item. */
@Composable
private fun arcadeOffsetFraction(
    listState: androidx.compose.foundation.lazy.LazyListState,
    key: Any,
    stepPx: Float,
): Float {
    if (stepPx <= 0f) return 0f
    val info = listState.layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
    return (item.offset + item.size / 2f - center) / stepPx
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArcadeTile(
    app: AppEntry,
    normalized: Float,
    selected: Boolean,
    tileSize: Dp,
    launchKey: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val effects = LocalLynEffects.current
    val icon = rememberArcadeIcon(app)
    val shape = RoundedCornerShape(percent = 24)
    val scale = (1f - abs(normalized).coerceAtMost(1.8f) * 0.26f).coerceAtLeast(0.48f)
    val alpha = (1f - abs(normalized).coerceAtMost(1.8f) * 0.30f).coerceAtLeast(0.35f)
    val rotationY = -normalized.coerceIn(-1.6f, 1.6f) * 20f
    val badgeSize = (tileSize * 0.17f).coerceIn(18.dp, 36.dp)

    Box(
        modifier = Modifier
            .size(width = tileSize, height = tileSize + if (clean.hideControllerHelp) 46.dp else 66.dp)
            .zIndex(if (selected) 2f else 1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                this.rotationY = rotationY
                cameraDistance = 16f * density
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(tileSize)
                    .then(
                        if (effects.softShadows) {
                            Modifier.shadow(
                                elevation = if (selected) 18.dp else 10.dp,
                                shape = shape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.50f),
                                spotColor = Color.Black.copy(alpha = 0.62f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (selected) palette.surfacePrimary else palette.surfaceContrast.copy(alpha = 0.92f))
                    .border(
                        width = 2.dp,
                        color = if (selected) ArcadeCyan else Color.Black.copy(alpha = 0.55f),
                        shape = shape,
                    )
                    .semantics {
                        contentDescription = app.label
                        this.selected = selected
                    }
                    .navCombinedClickable(
                        onClickLabel = "Launch ${app.label}",
                        onLongClickLabel = "App actions",
                        onLongClick = onLongClick,
                    ) { onClick() },
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape),
                    )
                } else {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = if (selected) palette.textOnLight else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (tileSize.value * 0.34f).coerceIn(28f, 96f).sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = tileSize * 0.03f, bottom = tileSize * 0.03f)
                        .size(badgeSize)
                        .navFocus(CircleShape)
                        .clip(CircleShape)
                        .background(ArcadeGreen)
                        .semantics { contentDescription = if (app.favorite) "Favorite" else "Not favorite" }
                        .navClickable(onClickLabel = "Toggle favorite") { onToggleFavorite() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (app.favorite) "★" else "☆",
                        color = ArcadeGreenInk,
                        fontSize = (badgeSize.value * 0.62f).sp,
                        lineHeight = (badgeSize.value * 0.7f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (selected && !clean.hideAppNames) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfacePrimary)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = app.label,
                        color = palette.textOnLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!clean.hideControllerHelp) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$launchKey TO PLAY",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                    )
                }
            } else {
                Spacer(Modifier.height(if (clean.hideControllerHelp) 30.dp else 46.dp))
            }
        }
    }
}

@Composable
private fun ArcadeAddTile(
    normalized: Float,
    selected: Boolean,
    tileSize: Dp,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val effects = LocalLynEffects.current
    val shape = RoundedCornerShape(percent = 24)
    val scale = (1f - abs(normalized).coerceAtMost(1.8f) * 0.26f).coerceAtLeast(0.48f)
    val alpha = (1f - abs(normalized).coerceAtMost(1.8f) * 0.30f).coerceAtLeast(0.35f)
    val rotationY = -normalized.coerceIn(-1.6f, 1.6f) * 20f

    Box(
        modifier = Modifier
            .size(width = tileSize, height = tileSize + 46.dp)
            .zIndex(if (selected) 2f else 1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                this.rotationY = rotationY
                cameraDistance = 16f * density
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(tileSize)
                    .then(
                        if (effects.softShadows) {
                            Modifier.shadow(
                                elevation = if (selected) 18.dp else 10.dp,
                                shape = shape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.50f),
                                spotColor = Color.Black.copy(alpha = 0.62f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .navFocus(shape)
                    .clip(shape)
                    .background(palette.surfaceContrast.copy(alpha = 0.78f))
                    .border(
                        width = 2.dp,
                        color = if (selected) ArcadeCyan else palette.mutedText.copy(alpha = 0.45f),
                        shape = shape,
                    )
                    .semantics {
                        contentDescription = "Add more games"
                        this.selected = selected
                    }
                    .navClickable(onClickLabel = "Add more games") { onClick() },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "+",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (tileSize.value * 0.30f).coerceIn(30f, 90f).sp,
                        lineHeight = (tileSize.value * 0.34f).coerceIn(34f, 100f).sp,
                    )
                    Text(
                        text = "ADD MORE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (selected && !clean.hideAppNames) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfacePrimary)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "ADD MORE GAMES",
                        color = palette.textOnLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                }
            } else {
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    val palette = LocalLynPalette.current
    if (count <= 12) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(count) { i ->
                Box(
                    modifier = Modifier
                        .size(if (i == current) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == current) ArcadeCyan else palette.surfaceSecondary.copy(alpha = 0.45f)),
                )
            }
        }
    } else {
        Text(
            text = "${(current + 1).toString().padStart(2, '0')} / ${count.toString().padStart(2, '0')}",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun ArcadeHints(keyMappings: KeyMappings, family: String, style: String) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArcadeHint(keyLetter = keyMappings.actionLabel(ControlActions.CONFIRM), family = family, style = style, label = "PLAY")
        ArcadeHint(keyLetter = keyMappings.actionLabel(ControlActions.CONTEXT), family = family, style = style, label = "APP MENU")
        ArcadeHint(keyLetter = keyMappings.actionLabel(ControlActions.SEARCH), family = family, style = style, label = "SEARCH")
    }
}

@Composable
private fun ArcadeHint(
    label: String,
    family: String,
    style: String,
    glyphAction: String? = null,
    keyLetter: String? = null,
) {
    val palette = LocalLynPalette.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyphAction != null) {
            PromptGlyph(
                family = family,
                style = style,
                action = glyphAction,
                size = 21.dp,
            )
        }
        if (keyLetter != null) {
            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceSecondary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = keyLetter,
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
        }
        Text(
            text = label,
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.2f))
            .semantics { this.selected = selected }
            .navClickable(onClickLabel = "Show $label") { onClick() }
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

@Composable
private fun AddGamesDialog(
    candidates: List<AppEntry>,
    onDismiss: () -> Unit,
    onAdd: (AppEntry) -> Unit,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ADD MORE GAMES",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.1.sp,
                    )
                    Text(
                        text = "PICK ANY APP TO SHOW IN THE ARCADE DECK.",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .navFocus(CircleShape)
                        .clip(CircleShape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                        .semantics { contentDescription = "Close" }
                        .navClickable(onClickLabel = "Close") { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyph(tint = palette.textOnDark, iconSize = 13.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (candidates.isEmpty()) {
                Text(
                    text = "ALL APPS ARE IN THE GAME DECK. TAP GAMES OR ALL TO CHANGE THE VIEW.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    candidates.forEach { app ->
                        AddGameRow(app = app, onAdd = { onAdd(app) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AddGameRow(app: AppEntry, onAdd: () -> Unit) {
    val palette = LocalLynPalette.current
    val icon = rememberAppIcon(app)
    val iconShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navClickable(onClickLabel = "Add ${app.label} to games") { onAdd() }
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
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
                    fontSize = 16.sp,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentCoral)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+ ADD",
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
            )
        }
    }
}
