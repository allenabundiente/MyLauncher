package com.example.lynlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.BrowserChoice
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.cyberglass.AddonsConfigSection
import com.example.lynlauncher.cyberglass.CyberGlassConfigSection
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.Changelog
import com.example.lynlauncher.plugin.ControllerPromptFamilies
import com.example.lynlauncher.plugin.ControllerPromptInput
import com.example.lynlauncher.plugin.ControllerPromptStyles
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.RecentPileStyles
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.plugin.DockSettings
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.FocusRingColors
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GameIntroColors
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.GameRules
import com.example.lynlauncher.plugin.CustomTheme
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.HomePage
import com.example.lynlauncher.plugin.HomePageThemes
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.LynEffects
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.PackFiles
import com.example.lynlauncher.plugin.PageTransitions
import com.example.lynlauncher.plugin.SoundStyles
import com.example.lynlauncher.plugin.TabThemes
import com.example.lynlauncher.plugin.ThemeColorRole
import com.example.lynlauncher.plugin.ThemeCombo
import com.example.lynlauncher.plugin.ThemeModes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.ThemeTones
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import com.example.lynlauncher.theme.LynPaletteScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * CONFIG tab: system links, design tweaks, wallpaper, packs (safe mode),
 * backup, folders, art image, volume and haptics.
 */
@Composable
fun ConfigTabScreen(
    state: LauncherUiState,
    apps: List<AppEntry>,
    viewModel: LauncherViewModel,
    onPickArt: () -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    onExportPack: (String) -> Unit,
    /** Web app id from the long-press EDIT action. CONFIG opens WEB APPS ready to edit it. */
    webAppEditId: String? = null,
    webAppEditTick: Int = 0,
    onWebAppEditDone: () -> Unit = {},
    /** Desktop search result: CONFIG opens this section, if the id is known. */
    sectionRequestId: String? = null,
    sectionRequestTick: Int = 0,
    onSectionRequestDone: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val clean = LocalLynClean.current
    val feedback = LocalLynFeedback.current
    val gap = geometry.gridGapDp.dp
    val radius = geometry.cardRadiusDp.dp
    val controls by viewModel.controls.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bridge = LocalControllerBridge.current
    val bridgeOwner = remember { Any() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val firstResultFocus = remember { FocusRequester() }
    var searchActive by remember { mutableStateOf(false) }
    var exitSearchTick by remember { mutableIntStateOf(0) }

    var folderDraft by remember { mutableStateOf<FolderDraft?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDesktopReset by remember { mutableStateOf(false) }
    var confirmSnapshotRestore by remember { mutableStateOf(false) }
    // Optional desktop permission screens: state is re-read when the launcher resumes.
    var pendingDesktopPermission by remember { mutableStateOf<String?>(null) }
    var desktopResumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { desktopResumeTick += 1 }
    var keyCapture by remember { mutableStateOf<String?>(null) }
    var keyNote by remember { mutableStateOf<String?>(null) }
    var shortcutCapture by remember { mutableStateOf<String?>(null) }
    var shortcutNote by remember { mutableStateOf<String?>(null) }
    var selectedSection by rememberSaveable { mutableStateOf("effects") }
    var sectionQuery by rememberSaveable { mutableStateOf("") }
    val needle = sectionQuery.trim().lowercase()
    val matchingIds = if (needle.isEmpty()) null else ConfigSectionSearch
        .filter { configSectionMatches(it.first, needle) }
        .map { it.first }
    val activeSectionId = when {
        matchingIds == null -> selectedSection
        selectedSection in matchingIds -> selectedSection
        else -> matchingIds.firstOrNull() ?: selectedSection
    }
    // Leaves the search field, hides the keyboard and focuses the first result that shows.
    val exitSearch: () -> Boolean = exit@{
        if (!searchActive) return@exit false
        searchActive = false
        keyboard?.hide()
        focusManager.clearFocus()
        exitSearchTick += 1
        true
    }
    val selectSection: (String) -> Unit = { id ->
        selectedSection = id
        if (sectionQuery.isNotBlank()) sectionQuery = ""
        if (searchActive) {
            searchActive = false
            keyboard?.hide()
        }
    }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    // A long-press EDIT on a web app opens the WEB APPS section, even from another section or search.
    LaunchedEffect(webAppEditTick, webAppEditId) {
        if (webAppEditId == null) return@LaunchedEffect
        selectedSection = "web_apps"
        if (sectionQuery.isNotBlank()) sectionQuery = ""
        if (searchActive) {
            searchActive = false
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(exitSearchTick) {
        if (exitSearchTick == 0) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        val target = if (configVisibleIds(matchingIds).isEmpty()) searchFocus else firstResultFocus
        runCatching { target.requestFocus() }
    }
    // A desktop search result opens CONFIG at that section. Unknown ids are ignored.
    LaunchedEffect(sectionRequestTick, sectionRequestId) {
        val id = sectionRequestId ?: return@LaunchedEffect
        if (id in ConfigSidebarLabels) {
            selectedSection = id
            if (sectionQuery.isNotBlank()) sectionQuery = ""
            if (searchActive) {
                searchActive = false
                keyboard?.hide()
                focusManager.clearFocus()
            }
        }
        onSectionRequestDone()
    }
    BackHandler(enabled = searchActive) { exitSearch() }
    SideEffect { bridge.setBack(bridgeOwner, back@{ exitSearch() }) }
    DisposableEffect(bridge, bridgeOwner) { onDispose { bridge.setBack(bridgeOwner, null) } }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 560.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!clean.hideTitles || !clean.hideSubtitles) {
                    Column {
                        if (!clean.hideTitles) {
                            Text(
                                text = "CONFIG // TERMINAL",
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp,
                            )
                        }
                        if (!clean.hideSubtitles) {
                            Text(
                                text = "SETTINGS",
                                color = palette.accentAmber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp,
                            )
                        }
                    }
                }

                val sectionContent: @Composable () -> Unit = {
            val hiddenApps = state.appOverrides.filterValues { it.hidden == true }
            // Apps hidden by the layout pack, unless the user chose SHOW for them.
            val packHiddenApps = state.packApps.values
                .filter { it.hidden }
                .mapNotNull { rule ->
                    val app = apps.firstOrNull { it.packageName == rule.packageName } ?: return@mapNotNull null
                    val override = state.appOverrides[AppOverrides.key(app.packageName, app.activityName)]
                    if (override?.hidden == false) null else app
                }
            val performanceNow = LocalLynEffects.current.performance

            ConfigSection(
                id = "effects",
                title = "PERFORMANCE DIAL",
                subtitle = "Solid, frosted, liquid and IDGAF steps.",
                activeId = activeSectionId,
            ) {
            EffectsSection(state = state, viewModel = viewModel)            }

            ConfigSection(
                id = "addons",
                title = "ADD-ONS",
                subtitle = "Optional extras for LYN. Each add-on has its own on/off chips and settings.",
                activeId = activeSectionId,
            ) {
                AddonsConfigSection(
                    settings = state.cyberGlass,
                    onUpdate = { viewModel.setCyberGlass(it) },
                )
            }

            ConfigSection(
                id = "cyber_glass",
                title = "CYBER GLASS",
                subtitle = "Optional add-on: cyberpunk accents over liquid glass for the launcher and the Dex desktop.",
                activeId = activeSectionId,
            ) {
                CyberGlassConfigSection(
                    settings = state.cyberGlass,
                    widgets = state.desktop.widgets,
                    onUpdate = { viewModel.setCyberGlass(it) },
                    onImportWidgets = { viewModel.saveDesktopWidgets(it) },
                    wallpaperBlur = state.design.wallpaperBlur,
                    onWallpaperBlur = viewModel::setWallpaperBlur,
                )
            }

            ConfigSection(
                id = "page_transitions",
                title = "PAGE TRANSITIONS",
                subtitle = "Effect, speed and quality for dock page changes.",
                activeId = activeSectionId,
            ) {
            PageTransitionsSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "system",
                title = "SYSTEM LINKS",
                subtitle = "Default launcher and notification access.",
                activeId = activeSectionId,
            ) {
            ConfigRow(
                title = "DEFAULT LAUNCHER",
                description = "Set LYN Launcher as the home app.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_HOME_SETTINGS) },
            )

            ConfigRow(
                title = "NOTIFICATION ACCESS",
                description = "Lets the media card read the active music session.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
            )
            }

            ConfigSection(
                id = "setup",
                title = "HOME & PERMISSIONS",
                subtitle = "Default home, notifications and optional access in one card.",
                activeId = activeSectionId,
            ) {
                SetupSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "desktop",
                title = "DESKTOP MODE",
                subtitle = "A second layout with a dock panel, floating dock, desktop grid, app grid and search.",
                activeId = activeSectionId,
            ) {
                val freeformSupported = remember(context) { DesktopExtras.freeformSupported(context) }
                val canLaunchBounds = remember(context) { DesktopExtras.canSetLaunchBounds(context) }
                val overlayGranted = remember(desktopResumeTick) { DesktopExtras.overlayGranted(context) }
                val usageGranted = remember(desktopResumeTick) { DesktopExtras.usageGranted(context) }
                val navGranted = remember(desktopResumeTick) { DesktopExtras.navServiceEnabled(context) }
                ConfigCard {
                    FieldLabel("DESKTOP MODE")
                    Text(
                        text = "Desktop mode is a second layout over the wallpaper. Your normal launcher, HOME pages and folders stay as they are. The state is saved.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.enabled) {
                            viewModel.setDesktopEnabled(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.enabled) {
                            viewModel.setDesktopEnabled(false)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "SHORTCUTS: CTRL+ALT+D WHILE LYN HAS FOCUS, OR THE ${state.keyMappings.actionLabel(ControlActions.DESKTOP)} KEY. REMAP IT IN KEY MAPPING.",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "IN DESKTOP MODE: THERE IS NO TOP BAR. THE LYN BUTTON AT THE LEFT OF THE DOCK OPENS THE DOCK PANEL ABOVE THE DOCK WITH THE CLOCK, BATTERY, WI-FI, BT, QUICK CONTROLS AND THE LAUNCHER MENU. CTRL+SPACE OR THE SEARCH KEY OPENS THE CENTER SEARCH FOR APPS AND SETTINGS. THE CONTROLS CHIP IN THE DOCK PANEL OPENS QUICK CONTROLS. THE DESKTOP SETTINGS ITEM IN THE MENU OPENS A POPUP MODAL WITH TWO PAGES: GENERAL FOR DOCK BEHAVIOR, RECENTS, FINDER AND SHORTCUTS, AND DOCK & WIDGETS FOR THE DOCK BORDER, BORDER OPACITY, ADD WIDGET AND PER-WIDGET LOOK, STYLE AND CYBER STYLE. THE APPS ITEM IN THE MENU OPENS THE FULL APP GRID WITH PAGES AND SEARCH. THE WINDOWS ITEM IN THE MENU SHOWS EVERY OPEN AND MINIMIZED WINDOW AS A CARD TO FOCUS, RESTORE OR CLOSE. THE APPS AND FINDER ITEMS SHOW THEIR CTRL KEYS. THE DOCK MAGNIFIES ON MOUSE HOVER OR A FINGER SLIDE. DROP AN APP ONTO A PINNED DOCK ICON TO MAKE A DOCK FOLDER; TAP THE ICON TO OPEN ITS APPS. THE DOCK SHOWS THE LAST 3 RECENT APPS; OLDER ONES SIT IN A STACK THAT POPS OUT WHEN YOU TAP OR HOVER IT. THE ADD WIDGET ITEM IN THE MENU PLACES A LYN WIDGET ON THE DESKTOP; TAP AND HOLD OR RIGHT-CLICK IT FOR LOOK, STYLE, NOTE, TILES, MOVE & RESIZE AND REMOVE, AND USE EDIT WIDGETS TO DRAG AND RESIZE THEM. THE MENU OPENS WIDGETS, MEDIA, GAMES AND SETTINGS AS WINDOWS: DRAG THE TITLE BAR TO MOVE, DRAG THE CORNER GRIP TO RESIZE AND DRAG TO A SCREEN EDGE TO SNAP. MINIMIZE ANIMATES TO THE DOCK AREA. BACK CLOSES THE TOPMOST OVERLAY, THEN THE FOCUSED WINDOW, AND STAYS IN DESKTOP MODE. BACK AND HOME DO NOT TURN DESKTOP MODE OFF. USE TURN OFF DESKTOP MODE IN THE MENU, THE ON/OFF CHIPS OR THE SHORTCUT TO SWITCH BACK.",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("APP FINDER CARD")
                    Text(
                        text = "Adds a popup card that holds all apps and HOME folders, so the desktop grid only shows the items you place. Drag an app or folder from the card onto the desktop grid to add it, or drag an app onto a pinned dock icon to make a dock folder. Turning it on clears the desktop grid, so apps stay in the card until you place them. Turning it off puts the default full desktop grid back. No permission is needed.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.finder) {
                            viewModel.setDesktopFinder(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.finder) {
                            viewModel.setDesktopFinder(false)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "DOCK EDIT",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Drop an app from the finder card or the desktop grid onto a pinned dock icon to make a dock folder. Tap the folder icon to open its apps. While the folder popup is open, drop an app onto the popup or the folder icon to add it to the folder. Right-click an app in the folder popup to open it or remove it from the folder. Right-click a pinned or recent dock app to open its options: open, move left or right, replace app and remove. Right-click a folder icon to open it, move it, remove the folder or remove it from the dock. Right-click the dock bar to edit all pinned apps. Tap ADD APP in the folder popup to pick an app to add. Tap and hold, or right-click, an app in the folder popup to open it, move it left or right, or remove it from the folder. Desktop folder tiles show up to four small app icons as a preview. Tap and hold, or right-click, a desktop icon for its options, including AUTO ARRANGE DESKTOP and CLEAR EMPTY CELLS. Right-click empty desktop space for AUTO ARRANGE and CLEAR EMPTY CELLS. The dock shows recent apps; older ones sit in a stack that pops out when you tap or hover it.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DESKTOP SHORTCUTS")
                    Text(
                        text = "In desktop mode, hold Ctrl and press a key to run these shortcuts. Space stays with the center search. The shortcuts run before Compose focus, so they keep working after a panel, popup or dialog closes. No permission is needed.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    shortcutNote?.let { note ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = note,
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "APP FINDER",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Open or close the app finder card. The FINDER item in the dock panel opens it too. Default Ctrl+F.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.finderKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "finder" }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "APPS GRID",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Open or close the full-screen app grid. Default Ctrl+E.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.appsKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "apps" }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "RADIAL MENU",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Open or close the Cyber Glass radial menu in desktop mode. Needs the CYBER GLASS DESKTOP ADD-ON. The controller RADIAL key (default R3) also opens it. Default Ctrl+R.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.radialKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "radial" }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "LYN PANEL",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Open or close the LYN dock panel above the dock. Default Ctrl+L.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.panelKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "panel" }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CLEAR RECENTS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Remove every recent app from the dock and the pile at once. Default Ctrl+K.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.clearRecentsKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "clear_recents" }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CLEAR ONE RECENT",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Remove the oldest recent app from the dock and the pile. Press again to clear one more. Default Ctrl+J.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CHANGE KEY  CTRL+${KeyNames.label(state.desktop.clearOneRecentKey)}",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { shortcutCapture = "clear_one_recent" }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DESKTOP WIDGETS")
                    Text(
                        text = "Add LYN widgets to the desktop in Dex mode: CLOCK, BATTERY, STORAGE, MEMORY, UPTIME, CALENDAR, TEXT NOTE, CONTROL PANEL, MUSIC, APP SHORTCUT and FOLDER. APP SHORTCUT and FOLDER ask you to pick an app or a HOME folder when you add them. With the CYBER GLASS DESKTOP ADD-ON on, the ADD WIDGET dialog also lists CYBER MUSIC (spinning disc or sound bars), CYBER NOTES (checklist), CYBER CLOCK, CYBER ALARM and CYBER HUD (segmented battery and storage arcs or bars). Each Cyber widget has two styles in STYLE, and CYBER STYLE sets a per-widget accent, corner, border, blur and opacity. Use CHANGE APP or CHANGE FOLDER in the widget options to point an existing widget at another app or folder; the widget keeps its place, size and look. Open the dock panel and tap ADD WIDGET, or right-click empty desktop space and tap ADD WIDGET. Tap and hold or right-click a widget for WIDGET LOOK, STYLE, EDIT NOTE, EDIT TILES, MOVE & RESIZE and REMOVE WIDGET. In widget edit mode, drag a widget to move it and drag its corner grip to resize it. On the Cyber desktop, the corner resize grip stays hidden until you long press or right-click a widget, and hides again on a normal tap or after a resize. Desktop icons draw above widgets, so a widget never hides an icon or blocks its tap, drag or long press. In widget edit mode widgets rise above icons. Up to 8 widgets; places, looks, notes and picks are saved. Hero image widgets stay on HOME.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "WIDGETS ON DESKTOP: ${state.desktop.widgets.size} OF ${DesktopWidgets.MAX_WIDGETS}",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "REMOVE ALL DESKTOP WIDGETS",
                        bg = palette.accentCoral.copy(alpha = 0.22f),
                        fg = palette.accentCoral,
                        enabled = state.desktop.widgets.isNotEmpty(),
                    ) { viewModel.clearDesktopWidgets() }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("NATIVE HOME & RECENTS")
                    Text(
                        text = "Adds HOME and RECENTS shortcut buttons at the right end of the desktop dock, so you do not need to swipe up in Dex mode. HOME goes to the Dex desktop home: it closes overlays, leaves widget edit mode and minimizes open LYN windows, and desktop mode stays on. The dock buttons are the only native HOME and RECENTS toggles; the dock panel does not repeat them. The panel keeps MOBILE LYN HOME and TABLET HOME (NATIVE) rows. TABLET HOME opens the tablet home screen, or the LYN HOME tab when LYN is the default home. RECENTS opens the Android recent apps screen. RECENTS needs the LYN Desktop Navigation accessibility service. The service only runs the Recent Apps action and does not read screen content. LYN explains before it asks. DESKTOP SETTINGS in the dock panel turns these buttons on or off.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.navButtons) {
                            viewModel.setDesktopNavButtons(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.navButtons) {
                            viewModel.setDesktopNavButtons(false)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "ACCESSIBILITY SERVICE: " + if (navGranted) "ALLOWED" else "NOT ALLOWED",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "OPEN ACCESSIBILITY SETTINGS",
                        bg = palette.accentAmber.copy(alpha = 0.22f),
                        fg = palette.accentAmber,
                    ) { pendingDesktopPermission = "accessibility" }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DOCK RECENTS PILE")
                    Text(
                        text = "The dock shows recent apps as icons. Older recents sit in a small app stack at the end of the dock. Tap the stack, or point at it with a mouse or trackpad, to pop the apps out. Tap an app there to open it, or tap and hold or right-click it for its options. Recent apps are marked in the center search. With Remove animations on or SOLID, the pile opens and closes at once.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "RECENT DOCK ICONS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Choose how many recent apps show straight in the dock, from 1 to 5. The rest sit in the pile.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        for (count in DesktopSettings.MIN_DOCK_RECENT_ICONS..DesktopSettings.MAX_DOCK_RECENT_ICONS) {
                            PillChip(label = count.toString(), selected = state.desktop.recentCount == count) {
                                viewModel.setDesktopRecentCount(count)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "SHOW RECENTS IN DOCK",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Turn this off to hide recent apps and the pile from the dock. LYN still records recent apps.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.showRecents) {
                            viewModel.setDesktopShowRecents(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.showRecents) {
                            viewModel.setDesktopShowRecents(false)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CLEAR RECENT APPS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Remove every recent app from the dock and the pile, including Usage access recents. Cleared apps stay hidden until they are used again. Shortcut: CTRL+${KeyNames.label(state.desktop.clearRecentsKey)} clears all. CTRL+${KeyNames.label(state.desktop.clearOneRecentKey)} removes the oldest recent app, press again for one more. Change both in DESKTOP SHORTCUTS.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        label = "CLEAR RECENT APPS",
                        bg = palette.accentCoral.copy(alpha = 0.22f),
                        fg = palette.accentCoral,
                        enabled = state.desktop.recents.isNotEmpty(),
                    ) { viewModel.clearDesktopRecents() }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "PILE STYLE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "FAN spreads the apps in an arc. COLUMN lifts them straight up. ROW slides them out in a row.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    val pileStyle = RecentPileStyles.clean(state.desktop.pileStyle)
                    ChipRow {
                        RecentPileStyles.ALL.forEach { id ->
                            PillChip(label = RecentPileStyles.label(id), selected = pileStyle == id) {
                                viewModel.setDesktopPileStyle(id)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "PILE ANIMATION",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Turn off the pop-out animation to open and close the pile at once, even when animations are on elsewhere.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.pileAnimation) {
                            viewModel.setDesktopPileAnimation(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.pileAnimation) {
                            viewModel.setDesktopPileAnimation(false)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DEX THEME")
                    Text(
                        text = "Give desktop mode its own look, apart from the mobile launcher and its tabs. FOLLOW LAUNCHER uses the active theme. A preset or a custom theme changes the colors and glass style of desktop mode: the dock panel, dock, grid, finder card, windows and the dock over other apps. The wallpaper, layout, effects and normal launcher keep their own settings.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    val dexPresets = remember {
                        listOf(LynPalettes.PACK to "PACK") + LynPalettes.PRESETS.map { it.id to it.label }
                    }
                    val dexThemes = state.customThemes
                    val dexTheme = DesktopTheme.clean(state.desktop.theme, dexThemes)
                    ChipRow {
                        PillChip(label = "FOLLOW LAUNCHER", selected = dexTheme == DesktopTheme.FOLLOW) {
                            viewModel.setDesktopTheme(DesktopTheme.FOLLOW)
                        }
                        dexPresets.forEach { (id, label) ->
                            PillChip(
                                label = styledThemeLabel(label, id, dexThemes),
                                selected = dexTheme == id,
                            ) {
                                viewModel.setDesktopTheme(id)
                            }
                        }
                        dexThemes.forEach { custom ->
                            PillChip(
                                label = styledThemeLabel(custom.name, custom.id, dexThemes),
                                selected = dexTheme == custom.id,
                            ) {
                                viewModel.setDesktopTheme(custom.id)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("THIS TABLET")
                    Text(
                        text = "ANDROID ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "FREEFORM WINDOWS: " + if (freeformSupported) "SUPPORTED" else "NOT AVAILABLE",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Windows are LYN's own panels: Settings, Media, Widgets and Games. A normal app cannot move, close or resize other apps' windows. The window layout is saved. Quick controls open the Android panels for Wi-Fi, Bluetooth and brightness, because a normal app cannot toggle them directly. Volume changes directly.",
                        color = palette.mutedText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("OTHER APPS")
                    Text(
                        text = "These options are optional. CONFIG explains each permission before LYN asks for it. All other desktop functions work if you refuse.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "OPEN APPS IN WINDOWS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ask Android to open other apps in a freeform window at a set size, centered on the screen. This needs Android 11 or newer and freeform window support. A normal app cannot force this, and Android may ignore the size. No permission is needed.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (canLaunchBounds) "FREEFORM SUPPORT: AVAILABLE" else "FREEFORM SUPPORT: NOT AVAILABLE ON THIS TABLET",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.freeformBounds && canLaunchBounds) {
                            viewModel.setDesktopFreeformBounds(true)
                        }
                        PillChip(label = "OFF", selected = !state.desktop.freeformBounds) {
                            viewModel.setDesktopFreeformBounds(false)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "DOCK OVER OTHER APPS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Show a small dock with your pinned apps on the left edge over other apps. Android needs the 'display over other apps' permission for this. While the dock shows, LYN runs a foreground service with a notification. Tap the X on the dock to turn it off.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "OVERLAY PERMISSION: " + if (overlayGranted) "ALLOWED" else "NOT ALLOWED",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.overlayDock && overlayGranted) {
                            if (overlayGranted) {
                                viewModel.setDesktopOverlayDock(true)
                            } else {
                                pendingDesktopPermission = "overlay"
                            }
                        }
                        PillChip(label = "OFF", selected = !state.desktop.overlayDock) {
                            viewModel.setDesktopOverlayDock(false)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "RECENT APPS FROM USAGE ACCESS",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Android usage access lets LYN read which apps you used last and show them in the desktop dock recents. Android needs 'usage access' permission for this. If you refuse, the dock still shows the apps that LYN launched.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "USAGE ACCESS PERMISSION: " + if (usageGranted) "ALLOWED" else "NOT ALLOWED",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "ON", selected = state.desktop.usageRecents && usageGranted) {
                            if (usageGranted) {
                                viewModel.setDesktopUsageRecents(true)
                            } else {
                                pendingDesktopPermission = "usage"
                            }
                        }
                        PillChip(label = "OFF", selected = !state.desktop.usageRecents) {
                            viewModel.setDesktopUsageRecents(false)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfigRow(
                    title = "RESET DESKTOP LAYOUT",
                    description = "Put the desktop dock, grid and recent apps back to defaults. Desktop on or off stays.",
                    actionLabel = "RESET",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = { confirmDesktopReset = true },
                )
            }

            ConfigSection(
                id = "palette",
                title = "PALETTE & THEME",
                subtitle = "Palette, colors and custom themes.",
                activeId = activeSectionId,
            ) {
            ConfigCard {
                PaletteEditor(state = state, viewModel = viewModel)
            }
            Spacer(Modifier.height(10.dp))
            ConfigCard {
                TabThemesEditor(state = state, viewModel = viewModel)
            }
            }

            ConfigSection(
                id = "glass_layout",
                title = "ICON SHAPE & GLASS",
                subtitle = "Icon shape, tablet dock, cards, blur, borders and shadows.",
                activeId = activeSectionId,
            ) {
            ConfigCard {

                FieldLabel("ICON SHAPE")
                ChipRow {
                    IconShapes.ALL.forEach { shape ->
                        PillChip(label = shape.uppercase(), selected = state.design.iconShape == shape) {
                            viewModel.setIconShape(shape)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("TABLET DOCK")
                ChipRow {
                    PillChip(
                        label = "RAIL",
                        selected = state.geometry.dockMode == LynGeometry.DOCK_RAIL_LEFT,
                    ) { viewModel.setDockMode(LynGeometry.DOCK_RAIL_LEFT) }
                    PillChip(
                        label = "SPLIT",
                        selected = state.geometry.dockMode == LynGeometry.DOCK_BOTTOM_SPLIT,
                    ) { viewModel.setDockMode(LynGeometry.DOCK_BOTTOM_SPLIT) }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "TABLETS ONLY. DEFAULT COMES FROM geometry.dockMode IN THE THEME PACK. PHONES USE THE SPLIT DOCK.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                DockEditor(state = state, viewModel = viewModel)
                Spacer(Modifier.height(12.dp))

                ConfigSlider(
                    label = "CARD RADIUS",
                    value = state.geometry.cardRadiusDp,
                    range = 0f..40f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setCardRadius,
                )
                ConfigSlider(
                    label = "GRID GAP",
                    value = state.geometry.gridGapDp,
                    range = 0f..28f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setGridGap,
                )
                ConfigSlider(
                    label = "BLUR STRENGTH",
                    value = state.geometry.glassBlur,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassBlur,
                )
                ConfigSlider(
                    label = "GLASS TINT",
                    value = state.geometry.glassTint,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassTint,
                )
                ConfigSlider(
                    label = "GLASS OPACITY",
                    value = state.geometry.glassOpacity,
                    range = 0.4f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassOpacity,
                )
                Spacer(Modifier.height(10.dp))
                FieldLabel("MAIN CARD")
                Text(
                    text = "The main card is the large glass window around each screen. " +
                        "Lower opacity to see the wallpaper through it. " +
                        "Blur applies in Frosted, Liquid and IDGAF. Solid keeps the wallpaper sharp.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                CleanToggle(
                    title = "BACKGROUND CARD",
                    description = "Off hides the large glass window around each screen and lightens the dark tint. " +
                        "The wallpaper shows directly. On shows the normal card.",
                    checked = state.design.backgroundCard,
                    onChange = viewModel::setBackgroundCard,
                )
                Spacer(Modifier.height(8.dp))
                ConfigSlider(
                    label = "MAIN CARD OPACITY",
                    value = state.geometry.mainCardOpacity,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setMainCardOpacity,
                )
                ConfigSlider(
                    label = "MAIN CARD BLUR",
                    value = state.geometry.mainCardBlur,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setMainCardBlur,
                )
                ConfigSlider(
                    label = "BORDER WIDTH",
                    value = state.geometry.borderWidthDp,
                    range = 0f..3f,
                    format = { "${(it * 10).roundToInt() / 10f} DP" },
                    onCommit = viewModel::setBorderWidth,
                )
                ConfigSlider(
                    label = "SHADOW DEPTH",
                    value = state.geometry.shadowScale,
                    range = 0f..2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setShadowScale,
                )
            }
            }

            ConfigSection(
                id = "home_pages",
                title = "HOME PAGES",
                subtitle = "Scroll direction and page rules.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("SCROLL DIRECTION")
                ChipRow {
                    HomeOrientations.ALL.forEach { mode ->
                        PillChip(
                            label = HomeOrientations.label(mode),
                            selected = HomeOrientations.clean(state.homeOrientation) == mode,
                        ) { viewModel.setHomeOrientation(mode) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Horizontal swipes left and right. Vertical swipes up and down. " +
                        "Add, delete, reorder and open pages from the page bar on Home. " +
                        "Each page keeps its own apps, folder cards and widgets.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "key_mapping",
                title = "KEY MAPPING",
                subtitle = "Controller and key buttons.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                Text(
                    text = "Tap an action, then press a controller button or key. " +
                        "If the key is already used, the two actions swap keys. Touch always works.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                ControlActions.ALL.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .heightIn(min = 48.dp)
                            .navClickable(onClickLabel = "Map ${ControlActions.label(action)}") {
                                keyCapture = action
                            }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentAmber.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = state.keyMappings.actionLabel(action),
                                color = palette.accentAmber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.6.sp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ControlActions.label(action),
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = ControlActions.hint(action),
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                lineHeight = 11.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                keyNote?.let { note ->
                    Text(
                        text = note,
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillButton(
                        label = "RESET TO DEFAULTS",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                    ) {
                        viewModel.resetKeyMappings()
                        keyNote = "KEY MAPPING RESET TO DEFAULTS"
                    }
                }
            }
            }

            ConfigSection(
                id = "game_intro",
                title = "GAME INTRO",
                subtitle = "Startup animation, color, speed and video.",
                activeId = activeSectionId,
            ) {

            val gameIntro = state.gameIntro
            ConfigCard {
                CleanToggle(
                    title = "STARTUP ANIMATION",
                    description = "Play a short intro with the app logo each time GAME mode opens.",
                    checked = gameIntro.enabled,
                    onChange = viewModel::setIntroEnabled,
                )
                Spacer(Modifier.height(8.dp))
                GameIntroPreview(
                    intro = gameIntro,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                )
                Spacer(Modifier.height(12.dp))

                FieldLabel("EFFECT")
                ChipRow {
                    GameIntroEffects.ALL.forEach { effect ->
                        PillChip(
                            label = GameIntroEffects.label(effect),
                            selected = GameIntroEffects.clean(gameIntro.effect) == effect,
                        ) { viewModel.setIntroEffect(effect) }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("COLOR // ${ThemeProfiles.hex(gameIntro.color)}")
                ChipRow {
                    GameIntroColors.ALL.forEach { color ->
                        IntroColorSwatch(
                            color = color,
                            selected = ThemeProfiles.hex(color) == ThemeProfiles.hex(gameIntro.color),
                        ) { viewModel.setIntroColor(color) }
                    }
                }
                ConfigSlider(
                    label = "SPEED",
                    value = gameIntro.speed,
                    range = 0.5f..2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setIntroSpeed,
                )
                ConfigSlider(
                    label = "ANGLE",
                    value = gameIntro.angleDeg,
                    range = 0f..360f,
                    format = { "${it.roundToInt()} DEG" },
                    onCommit = viewModel::setIntroAngle,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Speed and angle change the built-in logo animation. " +
                        "Color tints its pattern and border. Any key or tap skips the intro.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                FieldLabel("CUSTOM VIDEO // 4 SEC MAX")
                Text(
                    text = if (gameIntro.videoPath != null) {
                        "Custom video set. It replaces the built-in animation each time GAME mode opens."
                    } else {
                        "No video. The built-in logo animation plays. A custom video replaces it."
                    },
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillButton(
                        label = if (gameIntro.videoPath == null) "PICK VIDEO" else "CHANGE VIDEO",
                        bg = palette.accentCoral,
                        fg = palette.bg,
                        onClick = onPickIntroVideo,
                    )
                    if (gameIntro.videoPath != null) {
                        PillButton(
                            label = "REMOVE VIDEO",
                            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = palette.textOnDark,
                            onClick = viewModel::removeIntroVideo,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Pick a video up to 4 seconds. The launcher keeps a copy on this phone. " +
                        "The intro settings go in the backup. The video stays on this phone.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "game_rules",
                title = "GAME RULES",
                subtitle = "Deck start view, favorite order and add tile.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("DECK START VIEW")
                ChipRow {
                    GameRules.DECKS.forEach { id ->
                        PillChip(
                            label = GameRules.label(id),
                            selected = state.design.gameDeck == id,
                        ) { viewModel.setGameDeck(id) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Games shows apps Android marks as games plus your manual games. " +
                        "Favorites shows only starred games. All apps shows every app. " +
                        "The chips on the GAME tab still switch the view for one visit.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(10.dp))
                CleanToggle(
                    title = "FAVORITES FIRST",
                    description = "Keeps starred games at the start of the GAME deck.",
                    checked = state.design.gameFavoritesFirst,
                    onChange = viewModel::setGameFavoritesFirst,
                )
                CleanToggle(
                    title = "ADD MORE GAMES TILE",
                    description = "Shows the last tile that adds apps hidden from the deck. Off hides it.",
                    checked = state.design.gameShowAdd,
                    onChange = viewModel::setGameShowAdd,
                )
            }
            }

            ConfigSection(
                id = "glass_icons",
                title = "GLASS ICONS",
                subtitle = "Glass tile icons, layer, color and per-app override.",
                activeId = activeSectionId,
            ) {

            val glassPerformance = LocalLynEffects.current.performance

            ConfigCard {
                CleanToggle(
                    title = "GLASS ICONS",
                    description = "Optional. Put app icons on a frosted glass tile. Off by default.",
                    checked = state.design.glassIcons,
                    onChange = viewModel::setGlassIcons,
                )
                Spacer(Modifier.height(8.dp))

                FieldLabel("LAYER")
                ChipRow {
                    GlassIconLayers.ALL.forEach { layer ->
                        PillChip(
                            label = GlassIconLayers.label(layer),
                            selected = state.design.glassIconLayer == layer,
                        ) { viewModel.setGlassIconLayer(layer) }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("COLOR")
                ChipRow {
                    GlassIconColors.ALL.forEach { color ->
                        PillChip(
                            label = GlassIconColors.label(color),
                            selected = state.design.glassIconColor == color,
                        ) { viewModel.setGlassIconColor(color) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Mono uses the monochrome layer of the app icon, then the foreground layer. " +
                        "Foreground uses the foreground layer. " +
                        "Apps without adaptive icons show their original icon inside the glass tile. " +
                        "Mono uses one color: the theme tint, or the theme text color for Original.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                if (glassPerformance) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Solid mode uses a flat glass tile. Frost and shine come back when clear.",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                    )
                }

                if (apps.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FieldLabel("PER-APP OVERRIDE // TAP TO CHANGE")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        apps.forEach { app ->
                            val key = app.packageName + "/" + app.activityName
                            val mode = GlassIconOverrides.clean(state.design.glassIconOverrides[key])
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val icon = rememberAppIcon(app)
                                val iconShape = rememberIconShape()
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(iconShape)
                                        .background(palette.surfacePrimary.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (icon != null) {
                                        Image(
                                            bitmap = icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            color = palette.textOnLight,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                                Text(
                                    text = app.label,
                                    color = palette.textOnDark,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                PillChip(label = GlassIconOverrides.label(mode), selected = mode != GlassIconOverrides.DEFAULT) {
                                    viewModel.setGlassIconOverride(key, GlassIconOverrides.next(mode))
                                }
                            }
                        }
                    }
                }
            }
            }

            ConfigSection(
                id = "wallpaper",
                title = "WALLPAPER",
                subtitle = "Style, strength and custom image.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("STYLE")
                ChipRow {
                    WallpaperStyles.ALL.forEach { style ->
                        PillChip(label = style.uppercase(), selected = state.design.wallpaperStyle == style) {
                            viewModel.setWallpaperStyle(style)
                        }
                    }
                }
                ConfigSlider(
                    label = "STRENGTH",
                    value = state.design.wallpaperStrength,
                    range = 0.15f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setWallpaperStrength,
                )
                if (state.design.wallpaperStyle == WallpaperStyles.CUSTOM) {
                    Text(
                        text = if (state.wallpaperPath != null) {
                            "CUSTOM IMAGE SET. THE LAUNCHER KEEPS A COPY."
                        } else {
                            "NO CUSTOM IMAGE YET. PICK ONE BELOW."
                        },
                        color = palette.mutedText,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                PillButton(
                    label = "PICK WALLPAPER IMAGE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onPickWallpaper,
                )
            }
            }

            ConfigSection(
                id = "app_index",
                title = "APP INDEX",
                subtitle = "Layout and app icons in APPS.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("LAYOUT")
                ChipRow {
                    AppIndexLayouts.ALL.forEach { layout ->
                        PillChip(
                            label = AppIndexLayouts.label(layout),
                            selected = state.design.appIndexLayout == layout,
                        ) { viewModel.setAppIndexLayout(layout) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Grid: even squares with drag to reorder. " +
                        "Waterfall: staggered tiles of different heights. " +
                        "Carousel: one large card at a time, like a game console.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                val gridColumns = GridColumns.clean(state.design.gridColumns)
                FieldLabel("GRID COLUMNS")
                ChipRow {
                    GridColumns.ALL.forEach { count ->
                        PillChip(
                            label = count.toString(),
                            selected = gridColumns == count,
                        ) { viewModel.setGridColumns(count) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sets the number of columns in the apps grid, the apps waterfall " +
                        "and the app grid in a Home folder. Carousel shows one card at a time. " +
                        "Bad values fall back to 4.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navFocus(RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .navClickable(onClickLabel = "Show app icons") { viewModel.setAppIndexShowIcons(!state.design.appIndexShowIcons) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SHOW APP ICONS",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "When off, app tiles use their titles only, with a color fill from the theme.",
                            color = palette.mutedText,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    LynToggleSwitch(checked = state.design.appIndexShowIcons, onCheckedChange = viewModel::setAppIndexShowIcons)
                }
                if (performanceNow) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Solid mode uses titles only. Your icon choice comes back when clear.",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            }

            ConfigSection(
                id = "cleaner",
                title = "CLEANER SCREEN",
                subtitle = "Hide titles, labels and help bars.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                Text(
                    text = "Hide parts of the interface. Error and permission messages stay visible.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(6.dp))
                CleanToggle(
                    title = "HIDE SCREEN TITLES",
                    description = "Hide the main header of each tab.",
                    checked = state.design.hideTitles,
                    onChange = viewModel::setHideTitles,
                )
                CleanToggle(
                    title = "HIDE SUBTITLES",
                    description = "Hide the second line under each header.",
                    checked = state.design.hideSubtitles,
                    onChange = viewModel::setHideSubtitles,
                )
                CleanToggle(
                    title = "HIDE CONTROLLER HELP BAR",
                    description = "Hide the gamepad prompt bar and the tap or drag hint lines.",
                    checked = state.design.hideControllerHelp,
                    onChange = viewModel::setHideControllerHelp,
                )
                CleanToggle(
                    title = "HIDE STATUS LABELS",
                    description = "Hide small labels and chips such as LOCAL TIME, PLAYING, ARTIFACT_04 and app counts.",
                    checked = state.design.hideStatusLabels,
                    onChange = viewModel::setHideStatusLabels,
                )
                CleanToggle(
                    title = "HIDE APP NAMES",
                    description = "Hide app labels under icons and in lists. Title tiles keep their text.",
                    checked = state.design.hideAppNames,
                    onChange = viewModel::setHideAppNames,
                )
                Spacer(Modifier.height(10.dp))
                ConfigSlider(
                    label = "TEXT SCALE",
                    value = state.design.textScale,
                    range = 0.85f..1.2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setTextScale,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Scales all text in the launcher. Cards and icons keep their size.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "prompts",
                title = "CONTROLLER PROMPTS",
                subtitle = "Prompt family, style and preview.",
                activeId = activeSectionId,
            ) {

            ControllerPromptsSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "focus_ring",
                title = "FOCUS RING",
                subtitle = "Color and width of the outline around the focused item.",
                activeId = activeSectionId,
            ) {
            ConfigCard {
                FieldLabel("COLOR")
                ChipRow {
                    FocusRingColors.ALL.forEach { colorId ->
                        PillChip(
                            label = FocusRingColors.label(colorId),
                            selected = FocusRingColors.clean(state.design.focusRingColor) == colorId,
                        ) { viewModel.setFocusRingColor(colorId) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ConfigSlider(
                    label = "WIDTH",
                    value = state.design.focusRingWidthDp,
                    range = 1.5f..5f,
                    format = { "${(it * 10).roundToInt() / 10f} DP" },
                    onCommit = viewModel::setFocusRingWidth,
                )
            }
            }

            ConfigSection(
                id = "artifact",
                title = "ARTIFACT IMAGE",
                subtitle = "Default hero image.",
                activeId = activeSectionId,
            ) {

            ConfigRow(
                title = "DEFAULT HERO IMAGE",
                description = "Pick a default image for HERO cards without their own image. Tap a HERO card on HOME to pick its own image. The launcher saves a copy.",
                actionLabel = "PICK",
                radiusDp = geometry.cardRadiusDp,
                onClick = onPickArt,
            )

            if (state.artPath != null) {
                ConfigRow(
                    title = "REMOVE ART",
                    description = "Clear the picked image and show the placeholder again.",
                    actionLabel = "REMOVE",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = viewModel::onRemoveArt,
                )
            }
            }

            ConfigSection(
                id = "media_wave",
                title = "MEDIA WAVE",
                subtitle = "Sound wave background in the MEDIA panel.",
                activeId = activeSectionId,
            ) {
            ConfigCard {
                MediaWaveControls(controls = controls, viewModel = viewModel)
            }
            }

            ConfigSection(
                id = "sound",
                title = "SOUND // FEEDBACK",
                subtitle = "Sound styles with preview, volume and haptics.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                ConfigSlider(
                    label = "VOLUME",
                    value = controls.soundVolume,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setVolume,
                )

                Spacer(Modifier.height(8.dp))
                FieldLabel("SOUND STYLE // TAP TO CHANGE")
                run {
                    val selected = controls.soundStyle == SoundStyles.PACK
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .navClickable(onClickLabel = "Use pack sounds") {
                                viewModel.setSoundStyle(SoundStyles.PACK)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selected) "PACK // ON" else "PACK",
                                color = if (selected) palette.accentAmber else palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "Use the sound.json profiles from the loaded pack. Default.",
                                color = palette.mutedText,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        PillButton(
                            label = "PREVIEW",
                            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = palette.textOnDark,
                        ) { feedback?.previewProfile("media_button") }
                    }
                }
                SoundStyles.ALL.forEach { style ->
                    val selected = controls.soundStyle == style.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .navClickable(onClickLabel = "Use ${style.label} sounds") {
                                viewModel.setSoundStyle(style.id)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selected) "${style.label} // ON" else style.label,
                                color = if (selected) palette.accentAmber else palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = style.description,
                                color = palette.mutedText,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        PillButton(
                            label = "PREVIEW",
                            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = palette.textOnDark,
                        ) { feedback?.preview(style.preview) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap a style to use it. Preview plays one sound of that style without changing the active style.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navFocus(RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .navClickable(onClickLabel = "Toggle haptics") {
                            feedback?.toggle()
                            viewModel.setHaptics(!controls.hapticsEnabled)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HAPTICS",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Short tick on dock, folder, media and game taps.",
                            color = palette.mutedText,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    LynToggleSwitch(
                        checked = controls.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            feedback?.toggle()
                            viewModel.setHaptics(enabled)
                        },
                    )
                }
            }
            }

            ConfigSection(
                id = "packs",
                title = "PACKS // SAFE MODE",
                subtitle = "Active pack files, import, reset and last message.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("ACTIVE PACK FILES")
                state.packFiles.firstOrNull { it.name == PackFiles.MANIFEST }?.manifest?.let { manifest ->
                    Text(
                        text = manifest.line,
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                    )
                    if (manifest.description.isNotEmpty()) {
                        Text(
                            text = manifest.description,
                            color = palette.mutedText,
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                val packIcons = state.packIcons
                if (!packIcons.isEmpty) {
                    val packInstalled = remember(packIcons.packPackage) {
                        packIcons.packPackage.isNotEmpty() && runCatching {
                            context.packageManager.getApplicationInfo(packIcons.packPackage, 0)
                        }.isSuccess
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        if (packIcons.packPackage.isNotEmpty()) {
                            Text(
                                text = "ICON PACK: ${packIcons.packPackage} · " +
                                    if (packInstalled) "INSTALLED" else "NOT INSTALLED",
                                color = if (packInstalled) palette.accentAmber else palette.accentRose,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (packIcons.icons.isNotEmpty()) {
                            Text(
                                text = "CUSTOM APP ICONS: ${packIcons.icons.size}",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp,
                            )
                        }
                    }
                }
                state.packFiles.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = "${file.source} · ${file.sizeBytes} B · #${file.fingerprint}",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!file.name.startsWith("sounds/") && !file.name.startsWith("icons/")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillButton(
                                    label = "EXPORT",
                                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                                    fg = palette.accentAmber,
                                ) { onExportPack(file.name) }
                                if (file.source == "IMPORTED") {
                                    PillButton(
                                        label = "REMOVE",
                                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                                        fg = palette.accentRose,
                                    ) { viewModel.removePack(file.name) }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Packs are data only. No code runs. Every value is clamped. " +
                        "Fingerprint = SHA-256, first 8 hex digits. " +
                        "Sound files: put .wav or .ogg files under sounds/ in a pack zip. They are removed with sound.json. " +
                        "Icon files: put .png or .webp files under icons/ in a pack zip. They are removed with launcher_theme.json.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }

            ConfigRow(
                title = "PACK IMPORT",
                description = "Load launcher_theme, launcher_layout, sound and pack.json files, or a zip of them with sounds/ and icons/ files. Zip limit: 2 MB.",
                actionLabel = "IMPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportPack,
            )

            ConfigRow(
                title = "RESET TO DEFAULTS",
                description = "Remove imported packs, folder edits, wallpaper, design changes, intro video and sound settings. Art stays.",
                actionLabel = "RESET",
                radiusDp = geometry.cardRadiusDp,
                onClick = { confirmReset = true },
            )

            ConfigCard {
                FieldLabel("LAST MESSAGE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.message ?: "Bad pack values fall back to the defaults. Packs never run code.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            }

            ConfigSection(
                id = "backup",
                title = "PROFILE",
                subtitle = "Export and import the full LYN setup in one versioned file.",
                activeId = activeSectionId,
            ) {

            ConfigRow(
                title = "EXPORT PROFILE",
                description = "Saves a versioned LYN profile with packs, folders, desktop grid, dock, windows, widgets, HOME pages, themes, wallpaper image, key mappings, Cyber Glass settings, web apps and sound settings to one JSON file. Hero art, web app icons and the intro video stay on this phone.",
                actionLabel = "EXPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onExportBackup,
            )

            ConfigRow(
                title = "IMPORT PROFILE",
                description = "Restores a LYN profile file. Bad files, web apps and wallpaper images are rejected before any change. Old backup files still load.",
                actionLabel = "LOAD",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportBackup,
            )

            ConfigRow(
                title = "RESTORE LAST SNAPSHOT",
                description = if (state.snapshotSavedAt > 0L) {
                    "Restores the setup LYN saved automatically before the first start of this version " +
                        "(from v${state.snapshotFromVersion}). Use it if an update changes your layout or settings."
                } else {
                    "No snapshot saved yet. LYN saves a full profile automatically before the first start after an app update."
                },
                actionLabel = if (state.snapshotSavedAt > 0L) "RESTORE" else "NONE",
                radiusDp = geometry.cardRadiusDp,
                enabled = state.snapshotSavedAt > 0L,
                onClick = { confirmSnapshotRestore = true },
            )
            }

            ConfigSection(
                id = "folders",
                title = "FOLDERS",
                subtitle = "Home folders and apps.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                FieldLabel("HOME FOLDERS // ${state.folders.size} OF 8")
                state.folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.title,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "${folder.packages.size.toString().padStart(2, '0')} APPS · ${folder.accentKey.uppercase()}",
                                color = palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                            )
                        }
                        PillButton(
                            label = "EDIT",
                            bg = palette.accentCoral,
                            fg = palette.bg,
                        ) {
                            folderDraft = FolderDraft(folder.id, folder.title, folder.accentKey, folder.packages, false)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (state.folders.size < 8) {
                    PillButton(
                        label = "+ ADD FOLDER",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                    ) { folderDraft = newFolderDraft(state.folders) }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = "Folder edits save to launcher_layout_user.json and beat the pack layout. " +
                        "Dock pins still come from the pack.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "web_apps",
                title = "WEB APPS // ${apps.count { it.isWebApp }}",
                subtitle = "Add websites and installed browser web apps as apps.",
                activeId = activeSectionId,
            ) {
                WebAppsSection(
                    editRequestId = webAppEditId,
                    editRequestTick = webAppEditTick,
                    onEditRequestDone = onWebAppEditDone,
                )
            }

            ConfigSection(
                id = "hidden",
                title = "HIDDEN APPS // ${hiddenApps.size + packHiddenApps.size}",
                subtitle = "Hidden apps list.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                if (hiddenApps.isEmpty() && packHiddenApps.isEmpty()) {
                    Text(
                        text = "No hidden apps. Long press an app icon to hide, rename or pin it.",
                        color = palette.mutedText,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )
                } else {
                    hiddenApps.forEach { (key, override) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = override.label ?: override.name ?: key.substringBefore('/'),
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = key,
                                    color = palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            PillButton(
                                label = "UNHIDE",
                                bg = palette.accentCoral,
                                fg = palette.bg,
                            ) {
                                viewModel.setAppHidden(
                                    packageName = AppOverrides.keyPackage(key),
                                    activityName = AppOverrides.keyActivity(key),
                                    displayName = override.name ?: override.label ?: "",
                                    hidden = false,
                                )
                            }
                        }
                    }
                    packHiddenApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${app.packageName} · FROM PACK",
                                    color = palette.mutedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            PillButton(
                                label = "SHOW",
                                bg = palette.accentCoral,
                                fg = palette.bg,
                            ) {
                                viewModel.setAppHidden(app.packageName, app.activityName, app.label, false)
                            }
                        }
                    }
                }
            }
            }

            ConfigSection(
                id = "changelog",
                title = "CHANGELOG",
                subtitle = "Release notes for each update.",
                activeId = activeSectionId,
            ) {
                ChangelogSection()
            }
                    Spacer(Modifier.height(4.dp))
                }

                if (wide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SettingsSidebar(
                            matchingIds = matchingIds,
                            selectedId = activeSectionId,
                            onSelect = selectSection,
                            firstFocusRequester = firstResultFocus,
                            modifier = Modifier
                                .width(190.dp)
                                .fillMaxHeight(),
                        )
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SettingsSearchField(
                                value = sectionQuery,
                                onValueChange = { raw ->
                                    sectionQuery = raw.filter { !it.isISOControl() }.take(40)
                                },
                                active = searchActive,
                                onActivate = { searchActive = true },
                                focusRequester = searchFocus,
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberPageScroll("config")),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (needle.isNotEmpty() && matchingIds.isNullOrEmpty()) {
                                    SettingsNoMatch(query = sectionQuery)
                                }
                                sectionContent()
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        SettingsSearchField(
                            value = sectionQuery,
                            onValueChange = { raw ->
                                sectionQuery = raw.filter { !it.isISOControl() }.take(40)
                            },
                            active = searchActive,
                            onActivate = { searchActive = true },
                            focusRequester = searchFocus,
                        )
                        Spacer(Modifier.height(8.dp))
                        SettingsChipRow(
                            matchingIds = matchingIds,
                            selectedId = activeSectionId,
                            onSelect = selectSection,
                            firstFocusRequester = firstResultFocus,
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberPageScroll("config")),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (needle.isNotEmpty() && matchingIds.isNullOrEmpty()) {
                                SettingsNoMatch(query = sectionQuery)
                            }
                            sectionContent()
                        }
                    }
                }
            }
        }

        folderDraft?.let { draft ->
            FolderEditorDialog(
                draft = draft,
                installedApps = apps,
                canDelete = !draft.isNew && state.folders.size > 1,
                onDismiss = { folderDraft = null },
                onSave = { folder ->
                    val list = if (draft.isNew) {
                        state.folders + folder
                    } else {
                        state.folders.map { if (it.id == folder.id) folder else it }
                    }
                    viewModel.saveFolders(list)
                    folderDraft = null
                },
                onDelete = {
                    viewModel.saveFolders(state.folders.filter { it.id != draft.id })
                    folderDraft = null
                },
            )
        }

        keyCapture?.let { action ->
            KeyCaptureDialog(
                action = action,
                currentLabel = state.keyMappings.actionLabel(action),
                onDismiss = { keyCapture = null },
                onCapture = { keyCode ->
                    keyNote = viewModel.setKeyMapping(action, keyCode)
                    keyCapture = null
                },
            )
        }

        shortcutCapture?.let { which ->
            val currentKey = when (which) {
                "apps" -> state.desktop.appsKey
                "panel" -> state.desktop.panelKey
                "radial" -> state.desktop.radialKey
                "clear_recents" -> state.desktop.clearRecentsKey
                "clear_one_recent" -> state.desktop.clearOneRecentKey
                else -> state.desktop.finderKey
            }
            val dialogTitle = when (which) {
                "apps" -> "APPS GRID KEY"
                "panel" -> "LYN PANEL KEY"
                "radial" -> "RADIAL MENU KEY"
                "clear_recents" -> "CLEAR RECENTS KEY"
                "clear_one_recent" -> "CLEAR ONE RECENT KEY"
                else -> "APP FINDER KEY"
            }
            ShortcutKeyCaptureDialog(
                title = dialogTitle,
                currentLabel = KeyNames.label(currentKey),
                onDismiss = { shortcutCapture = null },
                onCapture = { keyCode ->
                    shortcutNote = when (which) {
                        "apps" -> viewModel.setDesktopAppsKey(keyCode)
                        "panel" -> viewModel.setDesktopPanelKey(keyCode)
                        "radial" -> viewModel.setDesktopRadialKey(keyCode)
                        "clear_recents" -> viewModel.setDesktopClearRecentsKey(keyCode)
                        "clear_one_recent" -> viewModel.setDesktopClearOneRecentKey(keyCode)
                        else -> viewModel.setDesktopFinderKey(keyCode)
                    }
                    shortcutCapture = null
                },
            )
        }

        if (confirmReset) {
            ConfirmDialog(
                title = "RESET TO DEFAULTS?",
                body = "Imported packs, folder edits, wallpaper, design changes and sound settings go back to the defaults. This cannot be undone.",
                confirmLabel = "RESET",
                onDismiss = { confirmReset = false },
                onConfirm = {
                    confirmReset = false
                    viewModel.resetToDefaults()
                },
            )
        }

        if (confirmDesktopReset) {
            ConfirmDialog(
                title = "RESET DESKTOP LAYOUT?",
                body = "The desktop dock, grid positions, recent apps and windows go back to defaults. Desktop mode on or off stays the same.",
                confirmLabel = "RESET",
                onDismiss = { confirmDesktopReset = false },
                onConfirm = {
                    confirmDesktopReset = false
                    viewModel.resetDesktopLayout()
                },
            )
        }

        if (confirmSnapshotRestore) {
            ConfirmDialog(
                title = "RESTORE LAST SNAPSHOT?",
                body = "This replaces the current setup with the snapshot saved automatically before the first start of this version (from v${state.snapshotFromVersion}). Art, web app icons and the intro video stay as they are now.",
                confirmLabel = "RESTORE",
                onDismiss = { confirmSnapshotRestore = false },
                onConfirm = {
                    confirmSnapshotRestore = false
                    viewModel.restoreLastSnapshot()
                },
            )
        }

        pendingDesktopPermission?.let { which ->
            val title = when (which) {
                "overlay" -> "DOCK OVER OTHER APPS?"
                "usage" -> "RECENT APPS FROM USAGE ACCESS?"
                else -> "NATIVE RECENT APPS ACCESS?"
            }
            val body = when (which) {
                "overlay" -> "LYN shows a small dock with your pinned apps on the left edge over other apps. Android needs the 'display over other apps' permission for this. While the dock shows, LYN runs a foreground service with a notification. Tap ALLOW to open the Android screen and turn on the permission. If you refuse, all other LYN functions still work."
                "usage" -> "Android usage access lets LYN read which apps you used last and show them in the desktop dock recents. Tap ALLOW to open the Android screen and turn on usage access for LYN. If you refuse, the dock still shows the apps that LYN launched."
                else -> "The native RECENTS button needs LYN to run a small accessibility service. LYN only uses it to run the Recent Apps action and it does not read screen content. Tap ALLOW to open Android accessibility settings and turn on LYN Desktop Navigation. If you refuse, the HOME button and all other LYN functions still work."
            }
            ConfirmDialog(
                title = title,
                body = body,
                confirmLabel = "ALLOW",
                onDismiss = { pendingDesktopPermission = null },
                onConfirm = {
                    pendingDesktopPermission = null
                    openDesktopPermission(context, which)
                },
            )
        }
    }
}

@Composable
internal fun CleanToggle(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .navFocus(RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .navClickable(onClickLabel = title) {
                feedback?.toggle()
                onChange(!checked)
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        LynToggleSwitch(checked = checked, onCheckedChange = onChange)
    }
}

