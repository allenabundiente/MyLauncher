package com.example.lynlauncher.ui

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.cyberglass.CyberAccents
import com.example.lynlauncher.cyberglass.CyberAlarmScheduler
import com.example.lynlauncher.cyberglass.CyberWidgetCard
import com.example.lynlauncher.cyberglass.CyberWidgetStyle
import com.example.lynlauncher.cyberglass.CyberWidgetStyleDialog
import com.example.lynlauncher.cyberglass.CyberWidgetVariantDialog
import com.example.lynlauncher.cyberglass.CyberWidgets
import com.example.lynlauncher.cyberglass.LocalCyberAutoAccent
import com.example.lynlauncher.cyberglass.LocalCyberWallpaperAccents
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.cyberglass.cyberPalette
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.DecorItem
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.HomePage
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.theme.LocalLynCardOverrides
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynDesign
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * HOME tab: editable bento pages.
 * Pages can be added, deleted, reordered and switched by swipe (horizontal or vertical from CONFIG),
 * the page bar, LB/RB or the PAGES manager. Each page keeps its own cards, so apps, folder cards
 * and widgets stay on their page. Long press a card or the grid to edit: drag, resize, add, remove.
 */
@Composable
fun BentoHomeScreen(
    musicState: NowPlayingState,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    artPath: String?,
    artVersion: Int,
    heroArts: Map<String, String>,
    homePages: Map<String, List<HomePage>>,
    pageIndices: Map<String, Int>,
    homeOrientation: String,
    variant: String,
    viewModel: LauncherViewModel,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit = {},
    onPickArt: (String?) -> Unit,
    onPickWallpaper: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FolderSpec) -> Unit = {},
    showWallpaperPrompt: Boolean,
    onAppLongPress: (AppEntry) -> Unit = {},
    openNoteId: String? = null,
    openNoteTick: Int = 0,
    onNoteRequestDone: () -> Unit = {},
    decorLayouts: Map<String, List<DecorItem>> = emptyMap(),
    decorEditMode: Boolean = false,
    decorSelectedId: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val feedback = LocalLynFeedback.current
    val bridge = LocalControllerBridge.current
    val bridgeOwner = remember { Any() }
    val context = LocalContext.current
    val cyber = LocalCyberGlass.current
    val cyberOn = cyber.themeOn || cyber.desktopOn
    // The system alarm asks for notification access the first time an alarm turns on.
    val alarmPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val askAlarmPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 && !CyberAlarmScheduler.canPostNotifications(context)) {
            runCatching { alarmPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    var editMode by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedCardId by remember { mutableStateOf<String?>(null) }
    var showAddCard by remember { mutableStateOf(false) }
    var styleCard by remember { mutableStateOf<BentoCard?>(null) }
    var cyberStyleCard by remember { mutableStateOf<BentoCard?>(null) }
    var noteCard by remember { mutableStateOf<BentoCard?>(null) }
    var lookCard by remember { mutableStateOf<BentoCard?>(null) }
    var controlsCard by remember { mutableStateOf<BentoCard?>(null) }
    var optionsCard by remember { mutableStateOf<BentoCard?>(null) }
    var pageManager by remember { mutableStateOf(false) }
    var deletePageTarget by remember { mutableStateOf<Pair<Int, HomePage>?>(null) }
    val decorOrientation = if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        "landscape"
    } else {
        "portrait"
    }

    BackHandler(enabled = editMode) {
        editMode = false
        selectedId = null
    }
    BackHandler(enabled = decorEditMode) {
        viewModel.setDecorEditMode(false)
    }
    LaunchedEffect(decorEditMode) {
        if (decorEditMode) {
            editMode = false
            selectedId = null
        }
    }

    val folderById = remember(folders) { folders.associateBy { it.id } }
    val pages = remember(homePages, variant, folders) {
        homePages[variant]?.takeIf { it.isNotEmpty() } ?: BentoPages.defaultPages(variant, folders)
    }
    val currentIndex = (pageIndices[variant] ?: 0).coerceIn(0, pages.lastIndex)
    val cards = pages[currentIndex].cards
    val vertical = HomeOrientations.clean(homeOrientation) == HomeOrientations.VERTICAL
    LaunchedEffect(currentIndex, variant, decorEditMode) {
        if (decorEditMode) viewModel.setDecorSelected(null)
    }

    // Opens a note picked in Android search or a lyn://note/ link, and moves to its page.
    LaunchedEffect(openNoteTick, openNoteId) {
        val id = openNoteId ?: return@LaunchedEffect
        if (openNoteTick <= 0) return@LaunchedEffect
        for ((index, page) in pages.withIndex()) {
            val card = page.cards.firstOrNull { it.id == id && it.type == BentoCardTypes.NOTES }
                ?: continue
            if (index != currentIndex) viewModel.setHomePage(variant, index)
            noteCard = card
            break
        }
        onNoteRequestDone()
    }

    // Controller BACK and CONTEXT follow the topmost dialog or edit mode on HOME.
    SideEffect {
        bridge.editing = editMode
        bridge.editMove = move@ { dx, dy ->
            val id = selectedId ?: focusedCardId ?: return@move false
            val card = cards.firstOrNull { it.id == id } ?: return@move false
            viewModel.moveBentoCard(variant, id, card.col + dx, card.row + dy)
            true
        }
        bridge.editResize = size@ { dw, dh ->
            val id = selectedId ?: focusedCardId ?: return@size false
            val card = cards.firstOrNull { it.id == id } ?: return@size false
            viewModel.resizeBentoCard(variant, id, card.colSpan + dw, card.rowSpan + dh)
            true
        }
        bridge.setBack(
            bridgeOwner,
            back@{
                when {
                    deletePageTarget != null -> { deletePageTarget = null; true }
                    showAddCard -> { showAddCard = false; true }
                    styleCard != null -> { styleCard = null; true }
                    cyberStyleCard != null -> { cyberStyleCard = null; true }
                    noteCard != null -> { noteCard = null; true }
                    lookCard != null -> { lookCard = null; true }
                    controlsCard != null -> { controlsCard = null; true }
                    optionsCard != null -> { optionsCard = null; true }
                    pageManager -> { pageManager = false; true }
                    decorEditMode -> { viewModel.setDecorEditMode(false); true }
                    editMode -> { editMode = false; selectedId = null; true }
                    else -> false
                }
            },
        )
        bridge.setContext(
            bridgeOwner,
            context@{
                if (decorEditMode) return@context false
                if (showAddCard || styleCard != null || cyberStyleCard != null || noteCard != null ||
                    lookCard != null || controlsCard != null || optionsCard != null || pageManager ||
                    deletePageTarget != null
                ) {
                    return@context false
                }
                val targetId = selectedId ?: focusedCardId
                val card = targetId?.let { id -> cards.firstOrNull { it.id == id } }
                if (card != null) {
                    optionsCard = card
                    true
                } else if (!editMode) {
                    // No card focused: CONTEXT opens edit mode so a page or new widgets can be added.
                    editMode = true
                    selectedId = null
                    true
                } else {
                    false
                }
            },
        )
    }
    DisposableEffect(bridge, bridgeOwner) {
        onDispose {
            bridge.setBack(bridgeOwner, null)
            bridge.setContext(bridgeOwner, null)
            bridge.editMove = null
            bridge.editResize = null
            bridge.editing = false
        }
    }

    val pagerState = rememberPagerState(initialPage = currentIndex, pageCount = { pages.size })
    LaunchedEffect(pages.size) {
        if (pagerState.currentPage > pages.lastIndex) {
            pagerState.scrollToPage(pages.lastIndex.coerceAtLeast(0))
        }
    }
    LaunchedEffect(currentIndex, pages.size) {
        if (currentIndex in pages.indices && pagerState.currentPage != currentIndex) {
            runCatching { pagerState.animateScrollToPage(currentIndex) }
        }
    }
    LaunchedEffect(pagerState, variant, pages, currentIndex) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }.collect { (settled, scrolling) ->
            if (!scrolling && settled in pages.indices && settled != currentIndex) {
                viewModel.setHomePage(variant, settled)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val columns = BentoLayouts.columns(variant)
        val enterEdit: (String) -> Unit = { id ->
            feedback?.dockTap()
            editMode = true
            selectedId = id.ifBlank { null }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeHeader()

                if (showWallpaperPrompt && !editMode && !decorEditMode) {
                    WallpaperPromptCard(
                        onClick = onPickWallpaper,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                PageBar(
                    pages = pages,
                    currentIndex = currentIndex,
                    onSelect = { index ->
                        feedback?.dockTap()
                        viewModel.setHomePage(variant, index)
                    },
                    onAdd = {
                        feedback?.dockTap()
                        viewModel.addHomePage(variant)
                    },
                    onManage = {
                        feedback?.dockTap()
                        pageManager = true
                    },
                    onDecor = {
                        feedback?.dockTap()
                        editMode = false
                        selectedId = null
                        viewModel.setDecorEditMode(true)
                    },
                )

                if (editMode) {
                    EditToolbar(
                        onAdd = {
                            feedback?.dockTap()
                            showAddCard = true
                        },
                        onReset = {
                            feedback?.dockTap()
                            viewModel.resetBentoLayout(variant)
                            selectedId = null
                        },
                        onDone = {
                            editMode = false
                            selectedId = null
                        },
                    )
                }
            }

            val pageContent: @Composable (Int) -> Unit = { pageIndex ->
                val page = pages.getOrNull(pageIndex)
                if (page != null) {
                    val pageDecorKey = "home:${page.id}:$decorOrientation"
                    val pageDecorItems = decorLayouts[pageDecorKey].orEmpty()
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val viewportHeight = maxHeight
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberPageScroll("home:$variant:${page.id}"))
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BentoGrid(
                            cards = page.cards,
                            columns = columns,
                            fillHeight = (viewportHeight - 18.dp).coerceAtLeast(0.dp),
                            editMode = editMode && pageIndex == currentIndex && !decorEditMode,
                            decorBetween = {
                                if (!decorEditMode) {
                                    DecorDisplayLayer(
                                        items = pageDecorItems,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            },
                            decorEditor = {
                                if (decorEditMode && pageIndex == currentIndex) {
                                    DecorEditorLayer(
                                        layoutKey = pageDecorKey,
                                        label = "HOME ${pageIndex + 1} · ${decorOrientation.uppercase()}",
                                        items = pageDecorItems,
                                        selectedId = decorSelectedId,
                                        viewModel = viewModel,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            },
                            selectedId = selectedId,
                            onSelect = { id ->
                                selectedId = id?.takeIf { wanted -> page.cards.any { it.id == wanted } }
                            },
                            onEnterEdit = enterEdit,
                            onMove = { id, col, row -> viewModel.moveBentoCard(variant, id, col, row) },
                            onResize = { id, cs, rs -> viewModel.resizeBentoCard(variant, id, cs, rs) },
                            onRemove = { id ->
                                viewModel.removeBentoCard(variant, id)
                                selectedId = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            optionsLabel = { card ->
                                when {
                                    card.type == BentoCardTypes.NOTES -> "NOTE"
                                    card.type == BentoCardTypes.CONTROL_PANEL -> "TILES"
                                    BentoCardTypes.hasVariants(card.type) -> "STYLE"
                                    else -> "LOOK"
                                }
                            },
                            onOptions = { card -> optionsCard = card },
                            onCardFocus = { id -> focusedCardId = id },
                            cyberKey = { card ->
                                if (cyberOn && CyberWidgets.isType(card.type)) {
                                    CyberWidgets.homeKey(variant, card.id)
                                } else {
                                    null
                                }
                            },
                        ) { card ->
                            if (CyberWidgets.isType(card.type)) {
                                val basePalette = LocalLynPalette.current
                                val contentPalette = if (!cyber.themeOn && cyberOn) {
                                    cyberPalette(
                                        basePalette,
                                        cyber.accent,
                                        desktop = false,
                                        accentOverride = LocalCyberAutoAccent.current,
                                        glassId = cyber.glassColor,
                                        wallpaperBrightness = LocalCyberWallpaperAccents.current?.brightness,
                                    )
                                } else {
                                    basePalette
                                }
                                CompositionLocalProvider(LocalLynPalette provides contentPalette) {
                                CyberWidgetCard(
                                    widget = card.toCyberWidget(variant),
                                    musicState = musicState,
                                    onLongPress = {
                                        if (!editMode) {
                                            feedback?.dockTap()
                                            optionsCard = card
                                        }
                                    },
                                    onNote = { noteCard = card },
                                    onPrev = onPrev,
                                    onTogglePlay = onTogglePlay,
                                    onNext = onNext,
                                    onAlarm = { time, on ->
                                        viewModel.setBentoCardAlarm(variant, card.id, time, on)
                                        if (on) askAlarmPermission()
                                    },
                                    onSeek = onSeek,
                                    onToggleNoteItem = { index ->
                                        viewModel.toggleBentoCardNoteItem(variant, card.id, index)
                                    },
                                    editMode = editMode,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                }
                            } else when (card.type) {
                                BentoCardTypes.MUSIC -> BentoMusicCard(
                                    state = musicState,
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    onPrev = onPrev,
                                    onTogglePlay = onTogglePlay,
                                    onNext = onNext,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.HERO -> {
                                    val heroKey = "$variant:${card.id}"
                                    val heroPath = heroArts[heroKey] ?: artPath
                                    val heroImage = rememberArtBitmap(heroPath, artVersion)
                                    BentoHeroCard(
                                        image = heroImage,
                                        card = card,
                                        editMode = editMode,
                                        selected = selectedId == card.id,
                                        onLongPress = { enterEdit(card.id) },
                                        onPickArt = { onPickArt(heroKey) },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                BentoCardTypes.CLOCK -> BentoClockCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.BATTERY -> BentoBatteryCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.STORAGE -> BentoStorageCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.FOLDER -> BentoFolderCard(
                                    folder = card.folderId?.let { folderById[it] },
                                    apps = apps,
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    onOpen = onOpenFolder,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.APP -> BentoAppCard(
                                    card = card,
                                    apps = apps,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    onLaunch = onLaunchApp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.CALENDAR -> BentoCalendarCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.NOTES -> BentoNotesCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    onOpen = { noteCard = card },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.CONTROL_PANEL -> BentoControlPanelCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.MEMORY -> BentoMemoryCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                BentoCardTypes.UPTIME -> BentoUptimeCard(
                                    card = card,
                                    editMode = editMode,
                                    onLongPress = { enterEdit(card.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (page.cards.isEmpty()) {
                            Text(
                                text = if (editMode) {
                                    "Empty page. Tap + Add."
                                } else {
                                    "Empty page. Long press to edit."
                                },
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                            )
                        }

                        if (!clean.hideControllerHelp) {
                            Text(
                                text = if (editMode) {
                                    "Drag to move · Corner to resize · X removes."
                                } else {
                                    "Long press to edit · Swipe pages."
                                },
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                letterSpacing = 0.4.sp,
                                lineHeight = 13.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    }
                }
            }

            if (vertical) {
                VerticalPager(
                    state = pagerState,
                    userScrollEnabled = !editMode && !decorEditMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    key = { index -> pages.getOrNull(index)?.id ?: "page_$index" },
                ) { index -> pageContent(index) }
            } else {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !editMode && !decorEditMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    key = { index -> pages.getOrNull(index)?.id ?: "page_$index" },
                ) { index -> pageContent(index) }
            }
        }

        if (showAddCard) {
            AddCardDialog(
                columns = columns,
                folders = folders,
                apps = apps,
                onDismiss = { showAddCard = false },
                onAddType = { type, cardVariant ->
                    val added = viewModel.addBentoCard(variant, type, cardVariant = cardVariant)
                    if (added && type == CyberWidgets.CG_ALARM) askAlarmPermission()
                    showAddCard = false
                },
                onAddFolder = { folder ->
                    viewModel.addBentoCard(variant, BentoCardTypes.FOLDER, folderId = folder.id)
                    showAddCard = false
                },
                onAddApp = { app ->
                    viewModel.addBentoCard(
                        variant,
                        BentoCardTypes.APP,
                        packageName = app.packageName,
                        activityName = app.activityName,
                    )
                    showAddCard = false
                },
            )
        }

        styleCard?.let { card ->
            if (CyberWidgets.isType(card.type)) {
                CyberWidgetVariantDialog(
                    widgetType = card.type,
                    variant = card.variant,
                    onDismiss = { styleCard = null },
                    onPick = { chosen ->
                        viewModel.setBentoCardVariant(variant, card.id, chosen)
                        styleCard = null
                    },
                )
            } else {
                StyleDialog(
                    card = card,
                    onDismiss = { styleCard = null },
                    onPick = { chosen ->
                        viewModel.setBentoCardVariant(variant, card.id, chosen)
                        styleCard = null
                    },
                )
            }
        }

        optionsCard?.let { card ->
            CardOptionsDialog(
                card = card,
                onDismiss = { optionsCard = null },
                onLook = { lookCard = card },
                onStyle = if (BentoCardTypes.hasVariants(card.type)) {
                    { styleCard = card }
                } else null,
                onCyberStyle = if (CyberWidgets.isType(card.type) && cyberOn) {
                    { cyberStyleCard = card }
                } else null,
                onNote = if (card.type == BentoCardTypes.NOTES || card.type == CyberWidgets.CG_NOTES) {
                    { noteCard = card }
                } else null,
                onControls = if (card.type == BentoCardTypes.CONTROL_PANEL) {
                    { controlsCard = card }
                } else null,
                onEnterEdit = {
                    editMode = true
                    selectedId = card.id
                },
                onRemove = {
                    viewModel.removeBentoCard(variant, card.id)
                    selectedId = null
                },
            )
        }

        lookCard?.let { card ->
            WidgetLookDialog(
                card = card,
                backgroundOpacity = bentoCardBackgroundOpacity(card),
                tint = card.tint,
                onDismiss = { lookCard = null },
                onSave = { borderOn, opacity, radius, cardOpacity, tint ->
                    viewModel.setBentoCardLook(
                        variant,
                        card.id,
                        borderOn,
                        opacity,
                        radius,
                        cardOpacity,
                        tint,
                    )
                    lookCard = null
                },
            )
        }

        cyberStyleCard?.let { card ->
            val key = CyberWidgets.homeKey(variant, card.id)
            CyberWidgetStyleDialog(
                widgetType = card.type,
                style = cyber.widgetStyles[key] ?: CyberWidgetStyle.NONE,
                global = cyber,
                onDismiss = { cyberStyleCard = null },
                onSave = { style ->
                    val next = cyber.widgetStyles.toMutableMap()
                    if (style.isEmpty) next.remove(key) else next[key] = style
                    viewModel.setCyberGlass(cyber.copy(widgetStyles = next))
                    cyberStyleCard = null
                },
            )
        }

        controlsCard?.let { card ->
            ControlTilesDialog(
                card = card,
                onDismiss = { controlsCard = null },
                onSave = { tiles ->
                    viewModel.setBentoCardControls(variant, card.id, tiles)
                    controlsCard = null
                },
            )
        }

        noteCard?.let { card ->
            NoteEditorDialog(
                card = card,
                onDismiss = { noteCard = null },
                onSave = { doc: NoteDoc ->
                    viewModel.setBentoCardNote(variant, card.id, doc)
                    noteCard = null
                },
            )
        }

        if (pageManager) {
            PagesManagerDialog(
                pages = pages,
                currentIndex = currentIndex,
                onDismiss = { pageManager = false },
                onSelect = { index ->
                    viewModel.setHomePage(variant, index)
                    pageManager = false
                },
                onAdd = { viewModel.addHomePage(variant) },
                onMove = { pageId, delta -> viewModel.moveHomePage(variant, pageId, delta) },
                onDelete = { index, page ->
                    if (page.cards.isEmpty() && pages.size > 1) {
                        viewModel.deleteHomePage(variant, page.id)
                    } else if (pages.size <= 1) {
                        viewModel.deleteHomePage(variant, page.id)
                    } else {
                        deletePageTarget = index to page
                    }
                },
            )
        }

        deletePageTarget?.let { (index, page) ->
            ConfirmDeletePageDialog(
                pageNumber = index + 1,
                cardCount = page.cards.size,
                onDismiss = { deletePageTarget = null },
                onConfirm = {
                    viewModel.deleteHomePage(variant, page.id)
                    deletePageTarget = null
                },
            )
        }

    }
}

@Composable
private fun HomeHeader() {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    if (clean.hideTitles && clean.hideSubtitles) return
    Column {
        if (!clean.hideTitles) {
            Text(
                text = "LYN LAUNCHER",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
            )
        }
        if (!clean.hideSubtitles) {
            Text(
                text = "HOME DECK",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Shown in CUSTOM wallpaper mode until an image is picked. */
@Composable
private fun WallpaperPromptCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Row(
        modifier = modifier
            .navFocus(RoundedCornerShape(radius))
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .navClickable(onClickLabel = "Pick custom wallpaper image") { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CUSTOM WALLPAPER",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Tap to pick an image.",
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentCoral)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "PICK",
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Page switcher: arrows, numbered chips, add and manage. */
@Composable
private fun PageBar(
    pages: List<HomePage>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit,
    onDecor: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PageArrow("<", "Previous page", enabled = currentIndex > 0) { onSelect(currentIndex - 1) }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            pages.forEachIndexed { index, page ->
                val active = index == currentIndex
                Box(
                    modifier = Modifier
                        .navFocus(RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.20f))
                        .semantics {
                            contentDescription = "Page ${index + 1}, ${page.cards.size} cards"
                            selected = active
                        }
                        .navClickable(onClickLabel = "Open page ${index + 1}") { onSelect(index) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}" + when {
                            page.cards.isEmpty() -> " EMPTY"
                            else -> " · ${page.cards.size}"
                        },
                        color = if (active) palette.bg else palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        PageArrow(">", "Next page", enabled = currentIndex < pages.lastIndex) { onSelect(currentIndex + 1) }
        EditChip(label = "+ PAGE", bg = palette.accentCoral, fg = palette.bg, onClick = onAdd)
        EditChip(label = "PAGES", bg = palette.surfaceSecondary.copy(alpha = 0.25f), fg = palette.textOnDark, onClick = onManage)
        EditChip(label = "DECOR", bg = palette.accentAmber, fg = palette.bg, onClick = onDecor)
    }
}

@Composable
private fun PageArrow(glyph: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(palette.surfaceSecondary.copy(alpha = if (enabled) 0.22f else 0.10f))
            .semantics { contentDescription = label }
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = if (enabled) palette.textOnDark else palette.mutedText.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
        )
    }
}

/** Add, reorder, select and delete pages. Delete asks for a confirmation when cards are on the page. */
@Composable
private fun PagesManagerDialog(
    pages: List<HomePage>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    onMove: (String, Int) -> Unit,
    onDelete: (Int, HomePage) -> Unit,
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
                    text = "HOME PAGES · ${pages.size}/${BentoPages.MAX_PAGES}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                pages.forEachIndexed { index, page ->
                    val active = index == currentIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (active) palette.accentCoral.copy(alpha = 0.14f) else palette.surfaceSecondary.copy(alpha = 0.10f),
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "PAGE ${index + 1} · ${page.cards.size} CARDS" + if (active) " · ACTIVE" else "",
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.weight(1f),
                            )
                            DialogChip("OPEN", palette.accentCoral, palette.bg) { onSelect(index) }
                            DialogChip("UP", palette.surfaceSecondary.copy(alpha = 0.22f), palette.textOnDark) {
                                onMove(page.id, -1)
                            }
                            DialogChip("DOWN", palette.surfaceSecondary.copy(alpha = 0.22f), palette.textOnDark) {
                                onMove(page.id, 1)
                            }
                            DialogChip("X", palette.accentRose.copy(alpha = 0.8f), palette.bg) {
                                onDelete(index, page)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "EACH PAGE KEEPS ITS OWN CARDS. THE LAST PAGE STAYS.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("+ NEW PAGE", palette.accentCoral, palette.bg, onAdd)
                DialogChip("DONE", palette.accentAmber, palette.bg, onDismiss)
            }
        }
    }
}

@Composable
private fun ConfirmDeletePageDialog(
    pageNumber: Int,
    cardCount: Int,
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
                text = "DELETE PAGE $pageNumber?",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Delete this page and its $cardCount cards?",
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onDismiss)
                DialogChip("DELETE", palette.accentRose, palette.bg, onConfirm)
            }
        }
    }
}

@Composable
private fun EditToolbar(
    onAdd: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!clean.hideStatusLabels) {
            Text(
                text = "EDIT",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        EditChip(label = "+ ADD", bg = palette.accentCoral, fg = palette.bg, onClick = onAdd)
        EditChip(label = "RESET", bg = palette.surfaceSecondary.copy(alpha = 0.25f), fg = palette.textOnDark, onClick = onReset)
        EditChip(label = "DONE", bg = palette.accentAmber, fg = palette.bg, onClick = onDone)
    }
}

@Composable
private fun EditChip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Box(
        modifier = modifier
            .size(30.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = "Close" }
            .navClickable(onClickLabel = "Close") { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        CloseGlyph(tint = palette.textOnDark, iconSize = 13.dp)
    }
}

@Composable
private fun AddCardDialog(
    columns: Int,
    folders: List<FolderSpec>,
    apps: List<AppEntry>,
    onDismiss: () -> Unit,
    onAddType: (String, String?) -> Unit,
    onAddFolder: (FolderSpec) -> Unit,
    onAddApp: (AppEntry) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val cyber = LocalCyberGlass.current
    val cyberOn = cyber.themeOn || cyber.desktopOn
    var pick by remember { mutableStateOf("types") }
    var styleType by remember { mutableStateOf<String?>(null) }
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
                    text = when {
                        pick == "folder" -> "PICK FOLDER"
                        pick == "app" -> "PICK APP"
                        styleType != null -> BentoCardTypes.label(styleType ?: "")
                        else -> "ADD CARD"
                    },
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseButton(
                    onClick = {
                        when {
                            styleType != null -> styleType = null
                            pick != "types" -> pick = "types"
                            else -> onDismiss()
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            when (pick) {
                "folder" -> {
                    if (folders.isEmpty()) {
                        DialogMessage("NO FOLDERS. CREATE ONE IN CONFIG.")
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            folders.forEach { folder ->
                                DialogRow(
                                    title = folder.title,
                                    subtitle = "${folder.packages.size.toString().padStart(2, '0')} APPS · ${folder.accentKey.uppercase()}",
                                    accent = palette.accentFor(folder.accentKey),
                                ) { onAddFolder(folder) }
                            }
                        }
                    }
                }
                "app" -> {
                    if (apps.isEmpty()) {
                        DialogMessage("NO INSTALLED APPS FOUND")
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            apps.forEach { app ->
                                DialogRow(
                                    title = app.label,
                                    subtitle = app.packageName,
                                    accent = palette.accentCoral,
                                ) { onAddApp(app) }
                            }
                        }
                    }
                }
                else -> {
                    val chosenType = styleType
                    if (chosenType != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            BentoCardTypes.variants(chosenType).forEach { style ->
                                DialogRow(
                                    title = BentoCardTypes.variantLabel(chosenType, style),
                                    subtitle = BentoCardTypes.variantHint(chosenType, style),
                                    accent = palette.accentCoral,
                                ) { onAddType(chosenType, style) }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            BentoCardTypes.ALL.filter { !CyberWidgets.isType(it) || cyberOn }.forEach { type ->
                                val isCyber = CyberWidgets.isType(type)
                                DialogRow(
                                    title = BentoCardTypes.label(type),
                                    subtitle = cardTypeHint(type, columns),
                                    accent = if (isCyber) {
                                        CyberAccents.resolvedColor(cyber.accent, LocalCyberAutoAccent.current)
                                    } else {
                                        palette.accentAmber
                                    },
                                ) {
                                    when {
                                        type == BentoCardTypes.FOLDER -> pick = "folder"
                                        type == BentoCardTypes.APP -> pick = "app"
                                        BentoCardTypes.hasVariants(type) -> styleType = type
                                        else -> onAddType(type, null)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun cardTypeHint(type: String, columns: Int): String {
    if (CyberWidgets.isType(type)) return CyberWidgets.hint(type).uppercase()
    return when (type) {
    BentoCardTypes.MUSIC -> "CLASSIC, RECORD OR WAVES"
    BentoCardTypes.HERO -> "IMAGE PER CARD"
    BentoCardTypes.CLOCK -> "DIGITAL OR ANALOG"
    BentoCardTypes.BATTERY -> "LEVEL AND CHARGING"
    BentoCardTypes.STORAGE -> "USED AND FREE SPACE"
    BentoCardTypes.FOLDER -> "APPS FROM A FOLDER"
    BentoCardTypes.APP -> "ONE APP ICON"
    BentoCardTypes.CALENDAR -> "MONTH GRID"
    BentoCardTypes.NOTES -> "TEXT AND CHECKLIST"
    BentoCardTypes.CONTROL_PANEL -> "QUICK CONTROLS"
    BentoCardTypes.MEMORY -> "RAM USED AND FREE SPACE"
    BentoCardTypes.UPTIME -> "TIME SINCE BOOT"
    else -> "$columns COLUMN GRID"
    }
}

/** Desktop widget form of a HOME Cyber card, so the same Cyber card view draws it. */
private fun BentoCard.toCyberWidget(layoutVariant: String): DesktopWidget = DesktopWidget(
    id = if (type == CyberWidgets.CG_ALARM) CyberWidgets.homeKey(layoutVariant, id) else id,
    type = type,
    x = 0f,
    y = 0f,
    w = 1f,
    h = 1f,
    variant = variant,
    text = text,
    note = note,
    controls = controls,
    alarm = alarm,
    alarmOn = alarmOn,
    borderEnabled = borderEnabled,
    borderOpacity = borderOpacity,
    cornerRadiusDp = cornerRadiusDp,
)

@Composable
private fun DialogMessage(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.mutedText,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        lineHeight = 15.sp,
        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
    )
}

@Composable
private fun DialogRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
            text = "+",
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

@Composable
internal fun StyleDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val current = BentoCardTypes.cleanVariant(card.type, card.variant)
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
                    text = "STYLE · ${BentoCardTypes.label(card.type)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseButton(onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            BentoCardTypes.variants(card.type).forEach { style ->
                val active = style == current
                val label = BentoCardTypes.variantLabel(card.type, style)
                DialogRow(
                    title = if (active) "$label · ACTIVE" else label,
                    subtitle = BentoCardTypes.variantHint(card.type, style),
                    accent = if (active) palette.accentCoral else palette.accentAmber,
                ) { onPick(style) }
            }
        }
    }
}

@Composable
internal fun FolderAppsDialog(
    folder: FolderSpec,
    apps: List<AppEntry>,
    onDismiss: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onSaveApps: (List<String>) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    val feedback = LocalLynFeedback.current
    val perRow = GridColumns.clean(LocalLynDesign.current.gridColumns)
    val installed = remember(folder.packages, apps) {
        folder.packages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }
    val accent = LocalLynCardOverrides.current[folder.id]?.accent ?: palette.accentFor(folder.accentKey)
    var picking by remember(folder.id) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            if (picking) {
                FolderAppPicker(
                    folder = folder,
                    apps = apps,
                    onCancel = { picking = false },
                    onSave = { packages ->
                        onSaveApps(packages)
                        picking = false
                    },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = folder.title,
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    DialogChip("ADD APPS", palette.accentCoral, palette.bg) { picking = true }
                    CloseButton(onClick = onDismiss)
                }
                Spacer(Modifier.height(12.dp))
                if (installed.isEmpty()) {
                    DialogMessage("NO APPS INSTALLED. TAP ADD APPS.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        installed.chunked(perRow).forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowApps.forEach { app ->
                                    FolderDialogTile(
                                        app = app,
                                        iconShape = iconShape,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            feedback?.mediaButton()
                                            onLaunch(app)
                                        },
                                        onLongClick = { onLongPress(app) },
                                    )
                                }
                                repeat(perRow - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Searchable multi-select app picker for one home folder. Added apps start checked. */
@Composable
private fun FolderAppPicker(
    folder: FolderSpec,
    apps: List<AppEntry>,
    onCancel: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val palette = LocalLynPalette.current
    var query by remember(folder.id) { mutableStateOf("") }
    var selected by remember(folder.id, folder.packages) { mutableStateOf(folder.packages.toSet()) }
    val installedPackages = remember(apps) { apps.map { it.packageName }.toSet() }
    // Uninstalled packages stay in the list, so the user can see and uncheck them.
    val missing = remember(folder.packages, installedPackages) {
        folder.packages.filter { it !in installedPackages }
    }
    val needle = query.trim()
    val labelByPackage = remember(apps) { apps.associate { it.packageName to it.label } }
    val rows = remember(apps, missing, query) {
        val base = apps.map { it.label to it.packageName } +
            missing.map { pkg -> (pkg + " (NOT INSTALLED)") to pkg }
        if (needle.isEmpty()) {
            base
        } else {
            base.filter { (label, pkg) ->
                label.contains(needle, ignoreCase = true) || pkg.contains(needle, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "ADD APPS · ${selected.size} SELECTED",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            CloseButton(onClick = onCancel)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = ">",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "SEARCH APPS",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { raw -> query = raw.filterNot { it.isISOControl() }.take(40) },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Search apps for folder" },
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = "CLEAR",
                    color = palette.accentCoral,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .navFocus(RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { query = "" }
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (rows.isEmpty()) {
                DialogMessage("NO APP MATCHES \"${query.trim()}\"")
            } else {
                rows.forEach { (label, pkg) ->
                    val checked = pkg in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .semantics {
                                contentDescription = "$label, ${if (checked) "checked" else "not checked"}"
                                this.selected = checked
                            }
                            .navClickable(onClickLabel = if (checked) "Remove $label" else "Add $label") {
                                selected = if (checked) selected - pkg else selected + pkg
                            }
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (checked) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (checked) {
                                Text(
                                    text = "X",
                                    color = palette.bg,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pkg + if (labelByPackage[pkg] == null) " · NOT INSTALLED" else "",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onCancel)
            DialogChip("SAVE", palette.accentCoral, palette.bg) {
                val ordered = apps.map { it.packageName }.filter { it in selected } +
                    missing.filter { it in selected }
                onSave(ordered)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderDialogTile(
    app: AppEntry,
    iconShape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val icon = rememberAppIcon(app)
    Column(
        modifier = modifier
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navCombinedClickable(
                onClickLabel = "Open ${app.label}",
                onLongClickLabel = "App actions",
                onLongClick = onLongClick,
            ) { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(44.dp)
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
            AppNotificationDot(
                packageName = app.packageName,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
        if (!clean.hideAppNames) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                color = palette.textOnDark,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
