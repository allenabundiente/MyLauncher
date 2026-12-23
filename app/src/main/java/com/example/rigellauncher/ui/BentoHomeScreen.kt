package com.example.rigellauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.feedback.LocalRigelFeedback
import com.example.rigellauncher.plugin.BentoCard
import com.example.rigellauncher.plugin.BentoCardTypes
import com.example.rigellauncher.plugin.BentoLayouts
import com.example.rigellauncher.plugin.FolderSpec
import com.example.rigellauncher.theme.LocalRigelCardOverrides
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette

/**
 * HOME tab: an editable snap-to-grid bento board.
 * Phone gets 4 columns, tablet gets 8 (portrait) or 12 (landscape).
 * Long press a card or empty grid to edit: drag cards, use the corner handle to resize,
 * add cards, remove cards and reset the layout. Each screen class and orientation has its own layout.
 */
@Composable
fun BentoHomeScreen(
    musicState: NowPlayingState,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    artPath: String?,
    artVersion: Int,
    bentoLayouts: Map<String, List<BentoCard>>,
    variant: String,
    viewModel: LauncherViewModel,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPickArt: () -> Unit,
    onPickWallpaper: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    showWallpaperPrompt: Boolean,
    onAppLongPress: (AppEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val feedback = LocalRigelFeedback.current
    val art = rememberArtBitmap(artPath, artVersion)

    var editMode by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCard by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<FolderSpec?>(null) }

    // Back leaves edit mode before the shell's HOME handler runs.
    BackHandler(enabled = editMode) {
        editMode = false
        selectedId = null
    }

    val folderById = remember(folders) { folders.associateBy { it.id } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp
        val columns = BentoLayouts.columns(variant)
        val cards = remember(bentoLayouts, variant, folders) {
            bentoLayouts[variant] ?: BentoLayouts.defaults(variant, folders)
        }
        val enterEdit: (String) -> Unit = { id ->
            feedback?.dockTap()
            editMode = true
            selectedId = id.ifBlank { null }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isTablet) 18.dp else 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HomeHeader()

            if (showWallpaperPrompt && !editMode) {
                WallpaperPromptCard(
                    onClick = onPickWallpaper,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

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

            BentoGrid(
                cards = cards,
                columns = columns,
                editMode = editMode,
                selectedId = selectedId,
                onSelect = { id ->
                    selectedId = id?.takeIf { wanted -> cards.any { it.id == wanted } }
                },
                onEnterEdit = enterEdit,
                onMove = { id, col, row -> viewModel.moveBentoCard(variant, id, col, row) },
                onResize = { id, cs, rs -> viewModel.resizeBentoCard(variant, id, cs, rs) },
                onRemove = { id ->
                    viewModel.removeBentoCard(variant, id)
                    selectedId = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { card ->
                when (card.type) {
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
                    BentoCardTypes.HERO -> BentoHeroCard(
                        image = art,
                        card = card,
                        editMode = editMode,
                        selected = selectedId == card.id,
                        onLongPress = { enterEdit(card.id) },
                        onPickArt = onPickArt,
                        modifier = Modifier.fillMaxSize(),
                    )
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
                        onOpen = { openFolder = it },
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
                }
            }

            if (cards.isEmpty()) {
                Text(
                    text = "NO CARDS. LONG PRESS THE GRID AND TAP + ADD.",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }

            Text(
                text = if (editMode) {
                    "DRAG CARDS TO MOVE. DRAG THE CORNER TO RESIZE. TAP X TO REMOVE."
                } else {
                    "LONG PRESS A CARD OR THE GRID TO EDIT THE LAYOUT."
                },
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.4.sp,
                lineHeight = 13.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        if (showAddCard) {
            AddCardDialog(
                columns = columns,
                folders = folders,
                apps = apps,
                onDismiss = { showAddCard = false },
                onAddType = { type ->
                    viewModel.addBentoCard(variant, type)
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

        openFolder?.let { folder ->
                            FolderAppsDialog(
                    folder = folder,
                    apps = apps,
                    onDismiss = { openFolder = null },
                    onLaunch = { app ->
                        openFolder = null
                        onLaunchApp(app)
                    },
                    onLongPress = { app ->
                        openFolder = null
                        onAppLongPress(app)
                    },
                )
        }
    }
}

@Composable
private fun HomeHeader() {
    val palette = LocalRigelPalette.current
    Column {
        Text(
            text = "RIGEL BENTO TERMINAL",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.2.sp,
        )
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

/** Shown in CUSTOM wallpaper mode until an image is picked. */
@Composable
private fun WallpaperPromptCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    Row(
        modifier = modifier
            .glass(palette.surfacePrimary, RoundedCornerShape(radius))
            .clickable(onClickLabel = "Pick custom wallpaper image") { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CUSTOM WALLPAPER",
                color = palette.textOnLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "NO IMAGE YET. TAP TO PICK AN IMAGE.",
                color = palette.textOnLight.copy(alpha = 0.75f),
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

@Composable
private fun EditToolbar(
    onAdd: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalRigelPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        EditChip(label = "+ ADD", bg = palette.accentCoral, fg = palette.bg, onClick = onAdd)
        EditChip(label = "RESET", bg = palette.surfaceSecondary.copy(alpha = 0.25f), fg = palette.textOnDark, onClick = onReset)
        EditChip(label = "DONE", bg = palette.accentAmber, fg = palette.bg, onClick = onDone)
    }
}

@Composable
private fun EditChip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClickLabel = label) { onClick() }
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
    val palette = LocalRigelPalette.current
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = "Close" }
            .clickable(onClickLabel = "Close") { onClick() },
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
    onAddType: (String) -> Unit,
    onAddFolder: (FolderSpec) -> Unit,
    onAddApp: (AppEntry) -> Unit,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    var pick by remember { mutableStateOf("types") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (pick) {
                        "folder" -> "PICK FOLDER"
                        "app" -> "PICK APP"
                        else -> "ADD CARD"
                    },
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseButton(onClick = { if (pick == "types") onDismiss() else pick = "types" })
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
                    BentoCardTypes.ALL.forEach { type ->
                        DialogRow(
                            title = BentoCardTypes.label(type),
                            subtitle = cardTypeHint(type, columns),
                            accent = palette.accentAmber,
                        ) {
                            when (type) {
                                BentoCardTypes.FOLDER -> pick = "folder"
                                BentoCardTypes.APP -> pick = "app"
                                else -> onAddType(type)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun cardTypeHint(type: String, columns: Int): String = when (type) {
    BentoCardTypes.MUSIC -> "NOW PLAYING WITH ICON CONTROLS"
    BentoCardTypes.HERO -> "PICKED ARTIFACT IMAGE"
    BentoCardTypes.CLOCK -> "LOCAL TIME AND DATE"
    BentoCardTypes.BATTERY -> "LEVEL AND CHARGING STATE"
    BentoCardTypes.STORAGE -> "USED AND FREE SPACE"
    BentoCardTypes.FOLDER -> "APPS FROM A HOME FOLDER"
    BentoCardTypes.APP -> "ONE TAPPABLE APP ICON"
    else -> "$columns COLUMN GRID"
}

@Composable
private fun DialogMessage(text: String) {
    val palette = LocalRigelPalette.current
    Text(
        text = text,
        color = palette.surfaceSecondary,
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
    val palette = LocalRigelPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClickLabel = title) { onClick() }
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
                color = palette.surfaceSecondary,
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
private fun FolderAppsDialog(
    folder: FolderSpec,
    apps: List<AppEntry>,
    onDismiss: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    val feedback = LocalRigelFeedback.current
    val installed = remember(folder.packages, apps) {
        folder.packages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }
    val accent = LocalRigelCardOverrides.current[folder.id]?.accent ?: palette.accentFor(folder.accentKey)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent),
                )
                Spacer(Modifier.width(8.dp))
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
                CloseButton(onClick = onDismiss)
            }
            Spacer(Modifier.height(12.dp))
            if (installed.isEmpty()) {
                DialogMessage("NO APPS FROM THIS FOLDER ARE INSTALLED")
            } else {
                val perRow = 4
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderDialogTile(
    app: AppEntry,
    iconShape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
) {
    val palette = LocalRigelPalette.current
    val icon = rememberAppIcon(app)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClickLabel = "Open ${app.label}",
                onLongClickLabel = "App actions",
                onLongClick = onLongClick,
            ) { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(iconShape)
                .background(palette.surfacePrimary),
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
                    color = palette.textOnLight,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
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
