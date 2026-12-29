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
private fun CleanToggle(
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

// ---- dock editor ----

@Composable
private fun DockEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val tabs = remember(state.dockPins, state.dockOrder) {
        DockPin.orderedTabs(state.dockPins, state.dockOrder)
    }
    FieldLabel("DOCK BUTTONS")
    Text(
        text = "Choose which tab buttons the dock shows, their order and the icon size. " +
            "Hidden tabs stay reachable with the shoulder keys, Back and Settings. " +
            "AT LEAST ONE BUTTON STAYS SHOWN.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))
    tabs.forEachIndexed { index, tabId ->
        val hidden = tabId in state.dockHidden
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TabThemes.label(tabId),
                    color = if (hidden) palette.mutedText else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = if (hidden) "HIDDEN" else "SHOWN",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                )
            }
            PillButton(
                label = "UP",
                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                fg = palette.textOnDark,
                enabled = index > 0,
            ) { viewModel.moveDockTab(tabId, -1) }
            PillButton(
                label = "DOWN",
                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                fg = palette.textOnDark,
                enabled = index < tabs.lastIndex,
            ) { viewModel.moveDockTab(tabId, 1) }
            PillButton(
                label = if (hidden) "SHOW" else "HIDE",
                bg = if (hidden) palette.surfaceSecondary.copy(alpha = 0.25f) else palette.accentCoral,
                fg = if (hidden) palette.textOnDark else palette.bg,
            ) { viewModel.setDockTabVisible(tabId, hidden) }
        }
    }
    Spacer(Modifier.height(8.dp))
    ConfigSlider(
        label = "DOCK ICON SIZE",
        value = state.dockIconDp,
        range = DockSettings.MIN_ICON_DP..DockSettings.MAX_ICON_DP,
        format = { "${it.roundToInt()} DP" },
        onCommit = viewModel::setDockIconSize,
    )
    Spacer(Modifier.height(8.dp))
    PillButton(
        label = "RESET DOCK",
        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
        fg = palette.textOnDark,
        onClick = viewModel::resetDock,
    )
}

// ---- palette editor ----

@Composable
private fun PaletteEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val wallpaperColors = LocalLynWallpaperColors.current
    val theme = state.customThemes.firstOrNull { it.id == state.design.preset }
    var activeRole by remember { mutableStateOf(ThemeColorRole.PRIMARY) }
    val presets = remember {
        listOf(Triple(LynPalettes.PACK, "PACK", state.packPalette)) +
            LynPalettes.PRESETS.map { Triple(it.id, it.label, it.palette) }
    }

    FieldLabel("PALETTE")
    Text(
        text = "Each card shows the real style of that palette: glass, neo, flat or outline.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(6.dp))
    ChipRow {
        presets.forEach { (id, label, presetPalette) ->
            PaletteStyleChip(
                label = label,
                samplePalette = presetPalette,
                style = LynPalettes.styleFor(id),
                selected = state.design.preset == id,
            ) { viewModel.setPreset(id) }
        }
        state.customThemes.forEach { custom ->
            val resolved = remember(custom, state.packPalette) {
                ThemeProfiles.resolve(custom, false)
            }
            PaletteStyleChip(
                label = custom.name,
                samplePalette = resolved,
                style = ThemeStyles.clean(custom.style),
                selected = state.design.preset == custom.id,
            ) { viewModel.setPreset(custom.id) }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (theme != null) {
            "CUSTOM PALETTE. EDITS APPLY LIVE AND SAVE."
        } else {
            "Tap Edit, Copy or Duplicate to customize this palette."
        },
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            label = "EDIT COPY",
            bg = palette.accentCoral,
            fg = palette.bg,
            onClick = viewModel::editPalette,
        )
        PillButton(
            label = "DUPLICATE",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::duplicatePalette,
        )
        PillButton(
            label = "RESET",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::resetPalette,
        )
    }
    Spacer(Modifier.height(8.dp))
    ChipRow {
        PillButton(
            label = "COPY CODE",
            bg = palette.accentCoral,
            fg = palette.bg,
            onClick = viewModel::copyThemeCode,
        )
        PillButton(
            label = "PASTE CODE",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::pasteThemeCode,
        )
        PillButton(
            label = "SNAPSHOT",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::snapshotTheme,
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Copy code puts the active theme on the clipboard as text with hex colors. " +
            "Paste code adds a theme from that text. Snapshot saves the active theme as a custom theme.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(10.dp))
    PalettePreview(palette = palette)

    if (theme != null) {
        Spacer(Modifier.height(12.dp))
        FieldLabel("MODE")
        ChipRow {
            ThemeModes.ALL.forEach { mode ->
                PillChip(label = ThemeModes.label(mode), selected = theme.mode == mode) {
                    viewModel.setThemeMode(mode)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("TONE")
        ChipRow {
            ThemeTones.ALL.forEach { tone ->
                PillChip(label = ThemeTones.label(tone), selected = theme.tone == tone) {
                    viewModel.setThemeTone(tone)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("STYLE")
        ChipRow {
            ThemeStyles.ALL.forEach { style ->
                PillChip(label = ThemeStyles.label(style), selected = ThemeStyles.clean(theme.style) == style) {
                    viewModel.setThemeStyle(style)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = ThemeStyles.hint(theme.style),
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        ConfigSlider(
            label = "SATURATION",
            value = theme.saturation,
            range = 0f..1f,
            format = { "${(it * 100).roundToInt()}%" },
            onCommit = viewModel::setThemeSaturation,
        )
        Spacer(Modifier.height(6.dp))
        FieldLabel("COLOR ROLE")
        ChipRow {
            ThemeColorRole.ALL.forEach { role ->
                PillChip(label = ThemeColorRole.label(role), selected = activeRole == role) {
                    activeRole = role
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoleColorValue("PRIMARY", theme.primary, Modifier.weight(1f))
            RoleColorValue("SECONDARY", theme.secondary, Modifier.weight(1f))
            RoleColorValue("ACCENT", theme.accent, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("WALLPAPER COLORS")
        if (wallpaperColors.isEmpty()) {
            Text(
                text = "No wallpaper colors yet. Pick a wallpaper or use a combo.",
                color = palette.mutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else {
            ChipRow {
                wallpaperColors.forEach { color ->
                    ColorSwatch(
                        color = color,
                        label = "Use wallpaper color for ${ThemeColorRole.label(activeRole)}",
                    ) { viewModel.setThemeColor(activeRole, color) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("SUGGESTED COMBOS")
        ChipRow {
            ThemeProfiles.COMBOS.forEach { combo ->
                ComboChip(
                    combo = combo,
                    selected = theme.primary == combo.primary &&
                        theme.secondary == combo.secondary &&
                        theme.accent == combo.accent,
                ) { viewModel.applyThemeCombo(combo) }
            }
        }
    }
}

/** Palette chip with a small sample card that shows the palette and its real style. */
@Composable
private fun PaletteStyleChip(
    label: String,
    samplePalette: LynPalette,
    style: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics {
                contentDescription = "$label ${ThemeStyles.label(style)} palette"
                this.selected = selected
            }
            .navClickable(onClickLabel = "$label palette") { onClick() }
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LynPaletteScope(samplePalette, style) {
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(samplePalette.bg)
                    .padding(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glass(samplePalette.surfaceContrast, RoundedCornerShape(8.dp), elevation = 5.dp, blur = false),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 5.dp)
                            .size(width = 16.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(samplePalette.accentCoral),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
        Text(
            text = ThemeStyles.label(style),
            color = if (selected) palette.bg.copy(alpha = 0.75f) else palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

/** Label text with the theme style, so the style is visible before picking. */
private fun styledThemeLabel(label: String, id: String, themes: List<CustomTheme>): String =
    "$label · ${ThemeStyles.label(ThemeProfiles.styleFor(id, themes))}"

@Composable
private fun TabThemesEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val presets = remember { listOf(LynPalettes.PACK to "PACK") + LynPalettes.PRESETS.map { it.id to it.label } }
    val themes = state.customThemes
    FieldLabel("TAB THEMES")
    Text(
        text = "Give each tab its own accent and background. Global follows the palette above.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    TabThemes.TABS.forEach { tabId ->
        val selected = TabThemes.selectedFor(state.design.tabThemes, tabId, themes)
        Spacer(Modifier.height(10.dp))
        FieldLabel(TabThemes.label(tabId))
        ChipRow {
            PillChip(label = "GLOBAL", selected = selected == TabThemes.FOLLOW) {
                viewModel.setTabTheme(tabId, TabThemes.FOLLOW)
            }
            presets.forEach { (id, label) ->
                PillChip(
                    label = styledThemeLabel(label, id, themes),
                    selected = selected == id,
                ) {
                    viewModel.setTabTheme(tabId, id)
                }
            }
            themes.forEach { custom ->
                PillChip(
                    label = styledThemeLabel(custom.name, custom.id, themes),
                    selected = selected == custom.id,
                ) {
                    viewModel.setTabTheme(tabId, custom.id)
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    FieldLabel("HOME PAGE THEMES")
    Text(
        text = "Give one Home page its own theme. It overrides the Home tab theme on that page. " +
            "Global follows the Home tab theme.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    BentoLayouts.VARIANTS.forEach { variant ->
        val pages = state.homePages[variant]?.takeIf { it.isNotEmpty() }
            ?: listOf(HomePage(BentoPages.FIRST_PAGE_ID, emptyList()))
        pages.forEachIndexed { index, page ->
            val selected = HomePageThemes.selectedFor(state.design.homePageThemes, page.id, themes)
            Spacer(Modifier.height(10.dp))
            FieldLabel("${homeVariantLabel(variant)} · PAGE ${index + 1}")
            ChipRow {
                PillChip(label = "GLOBAL", selected = selected == HomePageThemes.FOLLOW) {
                    viewModel.setHomePageTheme(page.id, HomePageThemes.FOLLOW)
                }
                presets.forEach { (id, label) ->
                    PillChip(
                        label = styledThemeLabel(label, id, themes),
                        selected = selected == id,
                    ) {
                        viewModel.setHomePageTheme(page.id, id)
                    }
                }
                themes.forEach { custom ->
                    PillChip(
                        label = styledThemeLabel(custom.name, custom.id, themes),
                        selected = selected == custom.id,
                    ) {
                        viewModel.setHomePageTheme(page.id, custom.id)
                    }
                }
            }
        }
    }
}

private fun homeVariantLabel(variant: String): String = when (variant) {
    BentoLayouts.PHONE_PORTRAIT -> "PHONE PORTRAIT"
    BentoLayouts.PHONE_LANDSCAPE -> "PHONE LANDSCAPE"
    BentoLayouts.TABLET_PORTRAIT -> "TABLET PORTRAIT"
    BentoLayouts.TABLET_LANDSCAPE -> "TABLET LANDSCAPE"
    else -> variant.uppercase()
}

@Composable
private fun PalettePreview(palette: LynPalette, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.bg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 6.dp, blur = false)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "PANEL TEXT",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.accentCoral),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfacePrimary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Aa",
                    color = palette.textOnLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TITLE",
                    color = palette.textOnDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Secondary text",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(palette.accentCoral, palette.accentAmber, palette.accentRose).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleColorValue(label: String, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier) {
        Text(
            text = label,
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = ThemeProfiles.hex(color),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IntroColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(40.dp)
            .navFocus(shape)
            .clip(shape)
            .background(color)
            .then(if (selected) Modifier.border(2.dp, palette.textOnDark, shape) else Modifier)
            .semantics {
                contentDescription = "Intro color"
                this.selected = selected
            }
            .navClickable(onClickLabel = "Use intro color") { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(palette.bg.copy(alpha = 0.45f)),
            )
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = label }
            .navClickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(palette.bg.copy(alpha = 0.2f)),
        )
    }
}

@Composable
private fun ComboChip(combo: ThemeCombo, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = combo.label }
            .navClickable(onClickLabel = combo.label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(combo.primary, combo.secondary, combo.accent).forEach { color ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Spacer(Modifier.size(2.dp))
        Text(
            text = combo.label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
        )
    }
}

// ---- effects ----

@Composable
private fun EffectsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val chosenLabel = EffectPresets.label(state.design.effectPreset)
    val effectiveLabel = EffectPresets.label(effects.effective)
    var confirmOverride by remember { mutableStateOf(false) }

    ConfigCard {
        FieldLabel("DIAL // STEP ${EffectPresets.step(state.design.effectPreset)} OF ${EffectPresets.ALL.size}")
        ChipRow {
            EffectPresets.ALL.forEach { id ->
                PillChip(
                    label = EffectPresets.label(id),
                    selected = state.design.effectPreset == id,
                ) { viewModel.setEffectPreset(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        EffectsPreview(effects = effects)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Solid: solid tinted glass, no blur, shine or sensors, short fades. " +
                "Frosted: one cached blurred wallpaper for all panels and soft shadows. " +
                "Liquid: Frosted plus still liquid glass refraction rims. " +
                "IDGAF: live glass, moving refraction, gyro shine, parallax, album color glow and wave motion.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .navClickable(onClickLabel = "Toggle override system limits") {
                    if (state.design.effectForce) {
                        viewModel.setEffectForce(false)
                    } else {
                        confirmOverride = true
                    }
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OVERRIDE BATTERY SAVER & HEAT",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "When on, your chosen step stays active even when battery saver or device heat " +
                        "lowers the dial. The device can get hotter or the battery can drain faster.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            LynToggleSwitch(
                checked = state.design.effectForce,
                onCheckedChange = { on ->
                    if (on) confirmOverride = true else viewModel.setEffectForce(false)
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .navClickable(onClickLabel = "Toggle super performance mode") { viewModel.setSuperPerformance(!state.design.superPerformance) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SUPER PERFORMANCE MODE",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Saves battery and memory. Forces the SOLID step, stops heavy animations " +
                        "and page transitions, and frees cached icon and blur images. " +
                        "Android still controls the CPU and RAM.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            LynToggleSwitch(
                checked = state.design.superPerformance,
                onCheckedChange = viewModel::setSuperPerformance,
            )
        }
        if (effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Super Performance on: Solid is active and page transitions are off. " +
                    "The saved step and transition settings come back when you turn it off.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.forcedReason != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "AUTO: $effectiveLabel (${effects.forcedReason}). YOUR CHOICE COMES BACK WHEN CLEAR.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
        if (effects.forceOverride && !effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (effects.autoReason != null) {
                    "OVERRIDE ON: $chosenLabel IGNORES ${effects.autoReason}."
                } else {
                    "OVERRIDE ON: $chosenLabel RUNS EVEN WITH BATTERY SAVER OR DEVICE HEAT."
                },
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
        if (effects.reducedMotion) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reduced motion is on in Android: loops, motion and page transitions are off.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
            )
        }
        if (!effects.visible) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Effects and sensors pause while the launcher is not visible.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
            )
        }
    }

    if (confirmOverride) {
        val reason = effects.autoReason
        ConfirmDialog(
            title = "OVERRIDE SYSTEM LIMITS?",
            body = if (reason != null) {
                "The system reports $reason. LYN lowers the dial to save battery or keep the device cool. " +
                    "If you override, $chosenLabel runs anyway. " +
                    "The device can get hotter or the battery can drain faster."
            } else {
                "When on, $chosenLabel runs even when battery saver or device heat lowers the dial. " +
                    "The device can get hotter or the battery can drain faster."
            },
            confirmLabel = "OVERRIDE",
            onDismiss = { confirmOverride = false },
            onConfirm = {
                confirmOverride = false
                viewModel.setEffectForce(true)
            },
        )
    }
}

/** Page transition effect, speed and quality for dock page changes. */
@Composable
private fun PageTransitionsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    ConfigCard {
        FieldLabel("EFFECT")
        ChipRow {
            PageTransitions.ALL.forEach { id ->
                PillChip(
                    label = PageTransitions.label(id),
                    selected = state.design.pageTransitionEffect == id,
                ) { viewModel.setPageTransitionEffect(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        ConfigSlider(
            label = "SPEED",
            value = state.design.pageTransitionSpeedMs,
            range = PageTransitions.MIN_SPEED_MS..PageTransitions.MAX_SPEED_MS,
            format = { "${it.roundToInt()} MS" },
            onCommit = viewModel::setPageTransitionSpeed,
        )
        Spacer(Modifier.height(6.dp))
        FieldLabel("QUALITY")
        ChipRow {
            PageTransitions.QUALITY_ALL.forEach { id ->
                PillChip(
                    label = PageTransitions.qualityLabel(id),
                    selected = state.design.pageTransitionQuality == id,
                ) { viewModel.setPageTransitionQuality(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Plays when you change dock pages (tabs). " +
                "High: full motion. Balanced: less travel. Low: short fade only. None: no animation.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        if (effects.superPerformance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Super Performance is on: page transitions are off until you turn it off.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.reducedMotion) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reduced motion is on in Android: page transitions are off.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else if (effects.performance) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Solid is active: page transitions use a quick low quality fade.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

/** Release notes at the bottom of the settings list. */
@Composable
private fun ChangelogSection() {
    val palette = LocalLynPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Changelog.ENTRIES.forEach { entry ->
            ConfigCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "v${entry.version}",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = entry.title,
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                entry.items.forEach { line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ">",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = line,
                            color = palette.textOnDark,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

/** Live sample of the active preset: glass panel, wallpaper blobs, shine/glow and motion. */
@Composable
private fun EffectsPreview(
    effects: LynEffects,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val pulse: State<Float> = rememberEffectPulse(effects.richAnimations)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.bg,
                        palette.accentCoral.copy(alpha = 0.46f),
                        palette.accentAmber.copy(alpha = 0.30f),
                        palette.bg,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val wave = if (effects.richAnimations) sin(pulse.value * 2f * PI.toFloat()) else 0f
            val radius = size.minDimension * 0.42f
            val blobAlpha = if (effects.cachedBlur) 0.30f else 0.44f
            drawCircle(
                color = palette.accentCoral.copy(alpha = blobAlpha),
                radius = radius,
                center = Offset(size.width * 0.18f, size.height * 0.34f),
            )
            drawCircle(
                color = palette.accentAmber.copy(alpha = 0.36f),
                radius = radius * 0.85f,
                center = Offset(size.width * 0.80f, size.height * 0.56f + wave * 6f),
            )
            drawCircle(
                color = palette.accentRose.copy(alpha = 0.28f),
                radius = radius * 0.75f,
                center = Offset(size.width * 0.55f, size.height * 0.95f - wave * 4f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .height(46.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = EffectPresets.label(effects.effective),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
        if (effects.richAnimations) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        rotationZ = 20f
                        translationX = (pulse.value - 0.5f) * 260.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun rememberEffectPulse(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "effectPulse")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "effectPulseValue",
    )
}

// ---- controller prompts ----

@Composable
private fun ControllerPromptsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val prompts = LocalControllerPrompts.current
    val previewFamily = prompts.previewFamily
    val connected = prompts.connectedName ?: "NONE"

    ConfigCard {
        FieldLabel("PROMPT FAMILY")
        ChipRow {
            ControllerPromptFamilies.ALL.forEach { family ->
                PillChip(
                    label = ControllerPromptFamilies.label(family),
                    selected = state.design.promptFamily == family,
                ) { viewModel.setPromptFamily(family) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT STYLE")
        ChipRow {
            ControllerPromptStyles.ALL.forEach { style ->
                PillChip(
                    label = ControllerPromptStyles.label(style),
                    selected = state.design.promptStyle == style,
                ) { viewModel.setPromptStyle(style) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("LIVE STATE")
        Text(
            text = "LAST INPUT: ${ControllerPromptInput.label(prompts.lastInput)} · " +
                "PROMPTS: ${ControllerPromptFamilies.label(prompts.resolvedFamily)} · " +
                "${ControllerPromptStyles.label(prompts.style)}\n" +
                "CONNECTED PAD: $connected",
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT PREVIEW")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = controllerPromptHints(previewFamily),
                family = previewFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("LIVE HINTS")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = promptHints(prompts),
                family = prompts.resolvedFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Hints switch between touch and controller by last input. " +
                "Auto matches the connected pad. Glyphs recolor with the theme. " +
                "Source pack: Default, Light, Retro, Alt, Alt 2, Stylized.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

// ---- dialogs ----

/**
 * CONFIG > WEB APPS. Adds a typed website app, adds pinned browser shortcuts as apps,
 * and lists and removes the saved web apps. Every value goes through [WebApps] checks.
 */
@Composable
private fun WebAppsSection(
    editRequestId: String? = null,
    editRequestTick: Int = 0,
    onEditRequestDone: () -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val context = LocalContext.current
    var webApps by remember { mutableStateOf(WebApps.list(context)) }
    var name by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf("") }
    var editLink by remember { mutableStateOf("") }
    var editBrowser by remember { mutableStateOf("") }
    var editMessage by remember { mutableStateOf<String?>(null) }
    var editHasIcon by remember { mutableStateOf(false) }
    var browsers by remember { mutableStateOf(emptyList<BrowserChoice>()) }
    var pickingIconId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val shortcuts = remember { runCatching { WebApps.pinnedShortcuts(context) }.getOrDefault(emptyList()) }
    // EDIT from the app long-press menu: load the saved web app into the edit card, or report it is gone.
    LaunchedEffect(editRequestTick, editRequestId) {
        val targetId = editRequestId ?: return@LaunchedEffect
        webApps = WebApps.list(context)
        val web = WebApps.find(context, targetId)
        if (web == null) {
            editMessage = null
            message = "WEB APP NOT FOUND. IT MAY HAVE BEEN REMOVED."
        } else {
            editingId = web.id
            editName = web.label
            editLink = web.url
            editBrowser = web.linkBrowser
            editMessage = null
            editHasIcon = WebApps.iconFile(context, web.id) != null
            message = null
            browsers = runCatching { WebApps.browsers(context) }.getOrDefault(emptyList())
        }
        onEditRequestDone()
    }
    // Images are copied into app storage with ArtStorage, so no storage or network permission is needed.
    val pickWebIcon = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pickingIconId
        pickingIconId = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        scope.launch {
            val saved = withContext(Dispatchers.IO) { WebApps.setIcon(appContext, target, uri) }
            webApps = WebApps.list(context)
            val editing = webApps.firstOrNull { it.id == target }
            if (editingId == target) {
                editHasIcon = editing != null && WebApps.iconFile(appContext, target) != null
                editMessage = if (saved) {
                    "WEB APP ICON SAVED: ${editing?.label.orEmpty()}"
                } else {
                    "IMAGE NOT SAVED: PICK AN IMAGE UNDER 8 MB"
                }
            }
            if (saved) message = "WEB APP ICON SAVED: ${editing?.label.orEmpty()}"
        }
    }

    ConfigCard {
        FieldLabel("WEB APPS // ${webApps.size} OF ${WebApps.MAX_APPS}")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Add a website as an app, like YouTube from Brave. It opens in your default browser, " +
                "or in the browser you pick for that link. " +
                "Tap Edit to change a web app name, link, icon or browser. " +
                "With LYN as the default Home app, Add to Home screen in Brave asks you to add it here. " +
                "Web apps show in Apps, folders, Home shortcuts, GAME, search and the Home card widget.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        if (webApps.isEmpty()) {
            Text(
                text = "NO WEB APPS YET.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
            )
        } else {
            webApps.forEach { web ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = web.label,
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (web.isShortcut) {
                                "BROWSER SHORTCUT · ${web.browserPackage}"
                            } else if (web.linkBrowser.isNotEmpty()) {
                                "${web.url} · ${WebApps.browserLabel(context, web.linkBrowser)}"
                            } else {
                                web.url
                            },
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PillButton(
                        label = "EDIT",
                        bg = palette.accentAmber.copy(alpha = 0.8f),
                        fg = palette.bg,
                    ) {
                        editingId = web.id
                        editName = web.label
                        editLink = web.url
                        editBrowser = web.linkBrowser
                        editMessage = null
                        editHasIcon = WebApps.iconFile(context, web.id) != null
                        message = null
                        browsers = runCatching { WebApps.browsers(context) }.getOrDefault(emptyList())
                    }
                    PillButton(
                        label = "REMOVE",
                        bg = palette.accentRose.copy(alpha = 0.8f),
                        fg = palette.bg,
                    ) {
                        WebApps.remove(context, web.id)
                        if (editingId == web.id) {
                            editingId = null
                            editMessage = null
                        }
                        webApps = WebApps.list(context)
                        message = "WEB APP REMOVED"
                    }
                }
            }
        }
        webApps.firstOrNull { it.id == editingId }?.let { editing ->
            Spacer(Modifier.height(12.dp))
            val preview = rememberAppIcon(WebApps.toAppEntry(editing))
            val previewShape = rememberIconShape()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(previewShape)
                        .background(palette.surfacePrimary.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = "Web app icon preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = editing.label.take(1).uppercase(),
                            color = palette.textOnLight,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
                Column {
                    FieldLabel("EDIT WEB APP")
                    Text(
                        text = "ICON PREVIEW",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            WebAppField(
                value = editName,
                placeholder = "APP NAME, LIKE YOUTUBE",
                description = "Web app name",
                onValueChange = { raw -> editName = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_LABEL) },
            )
            if (editing.isShortcut) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Browser shortcut: you can change the name. The link comes from the browser.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            } else {
                Spacer(Modifier.height(6.dp))
                WebAppField(
                    value = editLink,
                    placeholder = "LINK, LIKE youtube.com",
                    description = "Web app link",
                    onValueChange = { raw -> editLink = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_URL) },
                )
                Spacer(Modifier.height(8.dp))
                FieldLabel("APP ICON")
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(
                        label = "PICK IMAGE",
                        bg = palette.accentCoral,
                        fg = palette.bg,
                    ) {
                        pickingIconId = editing.id
                        editMessage = null
                        message = null
                        pickWebIcon.launch(arrayOf("image/*"))
                    }
                    PillButton(
                        label = "REMOVE IMAGE",
                        bg = if (editHasIcon) palette.accentRose.copy(alpha = 0.8f) else palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = if (editHasIcon) palette.bg else palette.textOnDark,
                    ) {
                        if (!editHasIcon) {
                            editMessage = "NO CUSTOM ICON TO REMOVE"
                        } else {
                            val removed = WebApps.removeIcon(context, editing.id)
                            webApps = WebApps.list(context)
                            editHasIcon = false
                            editMessage = if (removed) {
                                "WEB APP ICON REMOVED: ${editing.label} SHOWS ITS LETTER TILE"
                            } else {
                                "ICON COULD NOT BE REMOVED"
                            }
                            if (removed) message = "WEB APP ICON REMOVED: ${editing.label}"
                        }
                    }
                    if (editHasIcon) {
                        Text(
                            text = "CUSTOM ICON SET",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick an image for this web app icon. It is copied into app storage, " +
                        "cropped to a center square and shrunk. Remove image deletes it and shows the letter tile again.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                FieldLabel("OPEN LINK WITH")
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val defaultSelected = editBrowser.isEmpty()
                    PillButton(
                        label = "DEFAULT BROWSER",
                        bg = if (defaultSelected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = if (defaultSelected) palette.bg else palette.textOnDark,
                    ) { editBrowser = "" }
                    browsers.forEach { browser ->
                        val selected = editBrowser == browser.packageName
                        PillButton(
                            label = browser.label.uppercase(),
                            bg = if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = if (selected) palette.bg else palette.textOnDark,
                        ) { editBrowser = browser.packageName }
                    }
                }
                if (editBrowser.isNotEmpty() && browsers.none { it.packageName == editBrowser }) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "This browser is not in the list. Pick an installed browser or Default browser.",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.3f),
                    fg = palette.textOnDark,
                ) {
                    editingId = null
                    editMessage = null
                }
                PillButton(
                    label = "SAVE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                ) {
                    val updated = WebApps.update(context, editing.id, editName, editLink, editBrowser)
                    if (updated == null) {
                        editMessage = "ENTER A NAME AND A VALID HTTP OR HTTPS LINK. CHOOSE AN INSTALLED BROWSER OR DEFAULT BROWSER."
                    } else {
                        webApps = WebApps.list(context)
                        editingId = null
                        editMessage = null
                        message = "WEB APP SAVED: ${updated.label}"
                    }
                }
            }
            editMessage?.let { text ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        FieldLabel("+ ADD WEB APP")
        Spacer(Modifier.height(6.dp))
        WebAppField(
            value = name,
            placeholder = "APP NAME, LIKE YOUTUBE",
            description = "Web app name",
            onValueChange = { raw -> name = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_LABEL) },
        )
        Spacer(Modifier.height(6.dp))
        WebAppField(
            value = link,
            placeholder = "LINK, LIKE youtube.com",
            description = "Web app link",
            onValueChange = { raw -> link = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_URL) },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            PillButton(
                label = "SAVE",
                bg = palette.accentCoral,
                fg = palette.bg,
            ) {
                val added = WebApps.add(context, name, link)
                if (added == null) {
                    message = "ENTER A NAME AND A VALID HTTP OR HTTPS LINK. MAX ${WebApps.MAX_APPS} WEB APPS."
                } else {
                    name = ""
                    link = ""
                    webApps = WebApps.list(context)
                    message = "WEB APP ADDED: ${added.label}"
                }
            }
        }
        message?.let { text ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 13.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        FieldLabel("INSTALLED BROWSER SHORTCUTS // ${shortcuts.size}")
        Spacer(Modifier.height(4.dp))
        if (shortcuts.isEmpty()) {
            Text(
                text = "No browser shortcuts found. Set LYN as the default Home, then use Add to Home screen " +
                    "in your browser. You can also type a link above.",
                color = palette.mutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else {
            shortcuts.forEach { info ->
                val pkg = info.getPackage()
                val shortcutId = info.id
                val label = WebApps.shortcutLabel(info)
                val added = webApps.any { it.browserPackage == pkg && it.shortcutId == shortcutId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                            text = "$pkg · BROWSER SHORTCUT",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (added) {
                        Text(
                            text = "ADDED",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                    } else {
                        PillButton(
                            label = "ADD",
                            bg = palette.accentCoral,
                            fg = palette.bg,
                        ) {
                            val web = WebApps.addShortcut(context, info)
                            if (web == null) {
                                message = "COULD NOT ADD THIS SHORTCUT."
                            } else {
                                webApps = WebApps.list(context)
                                message = "WEB APP ADDED: ${web.label}"
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebAppField(
    value: String,
    placeholder: String,
    description: String,
    onValueChange: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            ),
            cursorBrush = SolidColor(palette.accentAmber),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
        )
    }
}

private data class FolderDraft(
    val id: String,
    val title: String,
    val accent: String,
    val packages: List<String>,
    val isNew: Boolean,
)

private fun newFolderDraft(existing: List<FolderSpec>): FolderDraft {
    var n = System.currentTimeMillis() % 2_176_782_336L
    var id: String
    do {
        id = "folder_" + n.toString(36)
        n += 1
    } while (existing.any { it.id == id })
    return FolderDraft(id = id, title = "", accent = "coral", packages = emptyList(), isNew = true)
}

@Composable
private fun FolderEditorDialog(
    draft: FolderDraft,
    installedApps: List<AppEntry>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (FolderSpec) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    var title by remember(draft.id) { mutableStateOf(draft.title) }
    var accent by remember(draft.id) { mutableStateOf(draft.accent) }
    var selected by remember(draft.id) { mutableStateOf(draft.packages.toSet()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = if (draft.isNew) "NEW FOLDER" else "EDIT FOLDER",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel("TITLE")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "FOLDER NAME",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { raw ->
                        title = raw.filter { !it.isISOControl() }.take(20)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Folder title" },
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("ACCENT")
            ChipRow {
                listOf("coral", "amber", "rose").forEach { key ->
                    PillChip(label = key.uppercase(), selected = accent == key) { accent = key }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("APPS // ${selected.size} OF 12")
            if (installedApps.isEmpty()) {
                Text(
                    text = "NO INSTALLED APPS FOUND",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    installedApps.forEach { app ->
                        val checked = app.packageName in selected
                        val icon = rememberAppIcon(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navFocus(RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { this.selected = checked }
                                .navClickable(onClickLabel = if (checked) "Remove ${app.label}" else "Add ${app.label}") {
                                    selected = when {
                                        checked -> selected - app.packageName
                                        selected.size >= 12 -> selected
                                        else -> selected + app.packageName
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(iconShape)
                                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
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
                                        color = palette.textOnDark,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                color = if (checked) palette.textOnDark else palette.mutedText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (checked) "OK" else "ADD",
                                color = if (checked) palette.accentAmber else palette.mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canDelete) {
                    PillButton(
                        label = "DELETE",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.accentRose,
                        onClick = onDelete,
                    )
                }
                Spacer(Modifier.weight(1f))
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = "SAVE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    enabled = selected.isNotEmpty(),
                ) {
                    val cleanTitle = title.trim().uppercase().take(20).ifBlank {
                        draft.id.removePrefix("folder_").replace('_', ' ').uppercase().take(20)
                    }
                    onSave(
                        FolderSpec(
                            id = draft.id,
                            title = cleanTitle.ifBlank { "FOLDER" },
                            accentKey = accent,
                            packages = installedApps
                                .filter { it.packageName in selected }
                                .map { it.packageName }
                                .distinct()
                                .take(12),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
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
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = confirmLabel,
                    bg = palette.accentRose,
                    fg = palette.bg,
                    onClick = onConfirm,
                )
            }
        }
    }
}

/** Waits for one controller button or key, assigns it, or cancels. */
@Composable
private fun KeyCaptureDialog(
    action: String,
    currentLabel: String,
    onDismiss: () -> Unit,
    onCapture: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    val opener = remember { FocusMemory.opener() }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    DisposableEffect(Unit) {
        onDispose { restoreFocusToOpener(opener) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    if (native.repeatCount > 0) return@onPreviewKeyEvent true
                    val code = native.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                        onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    if (ControlActions.isAssignable(code)) {
                        onCapture(code)
                        return@onPreviewKeyEvent true
                    }
                    note = "KEY NOT ALLOWED. PRESS A CONTROLLER BUTTON OR ANOTHER KEY."
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = "KEY MAPPING",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PRESS A BUTTON FOR ${ControlActions.label(action)}",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CURRENT KEY: $currentLabel",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
            }
        }
    }
}

/** Waits for one key to pair with Ctrl for a desktop view. Space stays with center search. */
@Composable
internal fun ShortcutKeyCaptureDialog(
    title: String,
    currentLabel: String,
    onDismiss: () -> Unit,
    onCapture: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    val opener = remember { FocusMemory.opener() }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    DisposableEffect(Unit) {
        onDispose { restoreFocusToOpener(opener) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    if (native.repeatCount > 0) return@onPreviewKeyEvent true
                    val code = native.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                        onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    val modifier = code == android.view.KeyEvent.KEYCODE_CTRL_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_CTRL_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_SHIFT_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_SHIFT_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_ALT_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_ALT_RIGHT ||
                        code == android.view.KeyEvent.KEYCODE_META_LEFT ||
                        code == android.view.KeyEvent.KEYCODE_META_RIGHT
                    if (code == android.view.KeyEvent.KEYCODE_SPACE) {
                        note = "SPACE STAYS WITH THE CENTER SEARCH. PRESS ANOTHER KEY."
                        return@onPreviewKeyEvent true
                    }
                    if (modifier || !ControlActions.isAssignable(code)) {
                        note = "KEY NOT ALLOWED. PRESS A NORMAL KEY."
                        return@onPreviewKeyEvent true
                    }
                    onCapture(code)
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PRESS A KEY TO USE WITH CTRL",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CURRENT: CTRL+$currentLabel",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
            }
        }
    }
}

// ---- building blocks ----

/** Search index for the CONFIG sections: id to title and keywords. */
internal val ConfigSectionSearch: List<Pair<String, String>> = listOf(
    "effects" to "PERFORMANCE DIAL effects preset solid frosted liquid idgaf override force battery heat blur animation super performance mode memory saver reduced motion animations",
    "page_transitions" to "PAGE TRANSITIONS dock pages tabs transition effect speed quality fade slide zoom rise none",
    "system" to "SYSTEM LINKS default launcher home app notification access media session permission",
    "desktop" to "DESKTOP MODE second layout dock panel menu bar floating dock pinned recent apps grid folders wallpaper toggle ctrl alt d controller shortcut freeform android version tablet reset magnification hover app grid pages search ctrl space quick controls brightness volume media windows window title bar minimize maximize close restore drag resize edge snapping focus order layout save tray other apps launch bounds overlay dock permission foreground service usage access recents allow refuse finder popup card hide apps drag into grid right click dock edit replace move left right back home stay dex theme separate custom preset follow launcher colors glass style recents pile fan column row stack pop out animation windows overview task switcher folder preview add app auto arrange clear empty cells recent count show hide recents apps panel shortcut desktop widgets clock battery storage memory uptime calendar text note control music look border radius opacity dock border style resize add remove clear recent apps app shortcut folder pick change switch replace home recents native cyber spinning disc sound bars checklist alarm hud segmented arcs accessibility navigation swipe up clear one by one oldest key ctrl k j",
    "addons" to "ADD-ONS addons add-on optional extras installed manager slots theme desktop enable disable",
    "cyber_glass" to "CYBER GLASS addon add-on cyberpunk neon lime accent blur opacity corner notched angled round hazard stripe frame liquid glass hud widgets alarm radial menu radial slots quick controls wifi wi-fi bluetooth torch flashlight volume brightness haptic tick ring performance per widget override spinning disc profile export import system notification exact snooze radial look shape hexagon octagon polygon opacity size beep beeps tech neon sound",
    "palette" to "PALETTE & THEME colors custom themes edit copy duplicate snapshot reset saturation tone mode style neo skeuomorphism flat outline wallpaper suggested combos tab themes per tab accent background share hex code clipboard paste",
    "glass_layout" to "ICON SHAPE & GLASS tablet dock rail split card radius grid gap blur strength tint opacity main card background card hide show wallpaper window border width shadow depth style neo skeuomorphism flat outline",
    "home_pages" to "HOME PAGES scroll direction horizontal vertical swipe page bar",
    "key_mapping" to "KEY MAPPING controller buttons reset defaults bind swap",
    "game_intro" to "GAME INTRO startup animation effect color speed angle custom video",
    "game_rules" to "GAME RULES deck start view games favorites all apps favorites first add more games tile y star",
    "glass_icons" to "GLASS ICONS layer color per app override mono foreground",
    "wallpaper" to "WALLPAPER style strength pick image",
    "app_index" to "APP INDEX apps layout grid waterfall carousel show icons",
    "cleaner" to "CLEANER SCREEN hide titles subtitles controller help bar status labels app names text scale font size",
    "prompts" to "CONTROLLER PROMPTS family style live state preview hints gamepad",
    "focus_ring" to "FOCUS RING focus outline controller border width color",
    "artifact" to "ARTIFACT IMAGE default hero image remove art",
    "media_wave" to "MEDIA WAVE sound background animation style color speed height album",
    "sound" to "SOUND // FEEDBACK tap volume haptics vibrate style preview thock clack digital tech neon beep beeps chirp radial",
    "packs" to "PACKS // SAFE MODE active pack files import reset defaults last message status",
    "backup" to "PROFILE BACKUP profile backup export import save load restore restore version versioned file desktop grid dock windows widgets HOME pages themes wallpapers key mappings full setup",
    "folders" to "FOLDERS home add edit apps",
    "web_apps" to "WEB APPS browser brave chrome youtube pwa site link url shortcut add remove edit rename open with icon image picture logo",
    "hidden" to "HIDDEN APPS unhide show",
    "changelog" to "CHANGELOG release notes version updates history what is new",
)

internal fun configSectionMatches(id: String, needle: String): Boolean {
    if (needle.isBlank()) return false
    val text = ConfigSectionSearch.firstOrNull { it.first == id }?.second ?: id
    val query = needle.trim().lowercase()
    // Each word must match, so "wave height" and "height wave" both find the wave section.
    return query.split(' ').filter { it.isNotBlank() }.all { word -> text.contains(word) }
}

private fun configQueryHasMatch(query: String): Boolean =
    ConfigSectionSearch.any { configSectionMatches(it.first, query) }

/** Settings sections that match a desktop search query, as id to label. */
internal fun configSearchSections(query: String): List<Pair<String, String>> =
    ConfigSectionSearch
        .filter { configSectionMatches(it.first, query) }
        .map { it.first to configSidebarLabel(it.first) }

private val ConfigSidebarLabels = mapOf(
    "effects" to "Effects",
    "page_transitions" to "Page transitions",
    "system" to "System links",
    "addons" to "Add-ons",
    "cyber_glass" to "Cyber Glass",
    "desktop" to "Desktop mode",
    "palette" to "Palette & theme",
    "glass_layout" to "Shape & glass",
    "home_pages" to "Home pages",
    "key_mapping" to "Key mapping",
    "game_intro" to "Game intro",
    "game_rules" to "Game rules",
    "glass_icons" to "Glass icons",
    "wallpaper" to "Wallpaper",
    "app_index" to "App index",
    "cleaner" to "Cleaner screen",
    "prompts" to "Controller prompts",
    "focus_ring" to "Focus ring",
    "artifact" to "Artifact image",
    "media_wave" to "Media wave",
    "sound" to "Sound & feedback",
    "packs" to "Packs",
    "backup" to "Profile",
    "folders" to "Folders",
    "web_apps" to "Web apps",
    "hidden" to "Hidden apps",
    "changelog" to "Changelog",
)

internal fun configSidebarLabel(id: String): String =
    ConfigSidebarLabels[id] ?: id.replaceFirstChar { it.uppercase() }

private fun configVisibleIds(matchingIds: List<String>?): List<String> =
    ConfigSectionSearch.map { it.first }.filter { matchingIds == null || it in matchingIds }

@Composable
private fun SettingsNoMatch(query: String) {
    val palette = LocalLynPalette.current
    Text(
        text = "NO SETTINGS MATCH \"" + query.trim().uppercase() + "\"",
        color = palette.mutedText,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
}

/** Settings search: a dark field with an amber frame, so it stands out from the cards. */
@Composable
private fun SettingsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    active: Boolean,
    onActivate: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    val frame = if (active) palette.accentCoral else palette.accentAmber.copy(alpha = 0.75f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .then(
                if (active) {
                    Modifier.clip(shape)
                } else {
                    Modifier
                        .focusRequester(focusRequester)
                        .navFocus(shape)
                        .clip(shape)
                        .navClickable(onClickLabel = "Search settings") { onActivate() }
                },
            )
            .background(palette.bg.copy(alpha = 0.72f))
            .border(if (active) 2.dp else 1.5.dp, frame, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchGlyph(tint = palette.accentAmber, iconSize = 15.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (active) {
                if (value.isEmpty()) {
                    Text(
                        text = "Search settings",
                        color = palette.mutedText,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = "Search settings" },
                )
            } else {
                Text(
                    text = value.ifEmpty { "Search settings" },
                    color = if (value.isEmpty()) palette.mutedText else palette.textOnDark,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value.isNotEmpty()) {
            Text(
                text = "CLEAR",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .navFocus(RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .navClickable(onClickLabel = "Clear search") { onValueChange("") }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

/** Left sidebar list, like the navigation column in the reference image. */
@Composable
private fun SettingsSidebar(
    matchingIds: List<String>?,
    selectedId: String,
    onSelect: (String) -> Unit,
    firstFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val ids = configVisibleIds(matchingIds)
    // The scroll viewport sits inside the rounded panel, so list items never clip at the top or bottom edge.
    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
            .padding(vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape((radius - 6.dp).coerceAtLeast(6.dp)))
                .verticalScroll(rememberPageScroll("config_sidebar"))
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ids.forEachIndexed { index, id ->
                val active = id == selectedId
                val label = configSidebarLabel(id)
                val shape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (index == 0 && firstFocusRequester != null) {
                                Modifier.focusRequester(firstFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .navFocus(shape)
                        .clip(shape)
                        .background(if (active) palette.accentCoral.copy(alpha = 0.18f) else Color.Transparent)
                        .then(
                            if (active) {
                                Modifier.border(1.dp, palette.accentCoral.copy(alpha = 0.55f), shape)
                            } else {
                                Modifier
                            },
                        )
                        .navClickable(onClickLabel = "Open $label") { onSelect(id) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    SectionGlyph(id = id, tint = if (active) palette.accentCoral else palette.mutedText)
                    Text(
                        text = label,
                        color = if (active) palette.textOnDark else palette.mutedText,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Compact section picker for phones and narrow windows. */
@Composable
private fun SettingsChipRow(
    matchingIds: List<String>?,
    selectedId: String,
    onSelect: (String) -> Unit,
    firstFocusRequester: FocusRequester? = null,
) {
    val palette = LocalLynPalette.current
    val ids = configVisibleIds(matchingIds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ids.forEachIndexed { index, id ->
            val active = id == selectedId
            val label = configSidebarLabel(id)
            val shape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .then(
                        if (index == 0 && firstFocusRequester != null) {
                            Modifier.focusRequester(firstFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .heightIn(min = 44.dp)
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.18f))
                    .navClickable(onClickLabel = "Open $label") { onSelect(id) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SectionGlyph(
                    id = id,
                    tint = if (active) palette.bg else palette.mutedText,
                    sizeDp = 13,
                )
                Text(
                    text = label,
                    color = if (active) palette.bg else palette.textOnDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Small line glyph per CONFIG section, in the style of the reference sidebar icons. */
@Composable
private fun SectionGlyph(
    id: String,
    tint: Color,
    sizeDp: Int = 15,
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val s = size.minDimension
        val stroke = 1.4.dp.toPx().coerceAtMost(s * 0.14f)
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val c = Offset(size.width / 2f, size.height / 2f)
        when (id) {
            "effects" -> {
                // Sparkle star.
                val r = s * 0.42f
                val path = Path()
                path.moveTo(c.x, c.y - r)
                path.lineTo(c.x + r * 0.30f, c.y - r * 0.30f)
                path.lineTo(c.x + r, c.y)
                path.lineTo(c.x + r * 0.30f, c.y + r * 0.30f)
                path.lineTo(c.x, c.y + r)
                path.lineTo(c.x - r * 0.30f, c.y + r * 0.30f)
                path.lineTo(c.x - r, c.y)
                path.lineTo(c.x - r * 0.30f, c.y - r * 0.30f)
                path.close()
                drawPath(path, tint, style = style)
            }
            "palette", "wallpaper", "artifact" -> {
                drawCircle(tint, radius = s * 0.36f, center = c, style = style)
                drawCircle(tint, radius = s * 0.11f, center = c)
            }
            "media_wave", "sound" -> {
                // Wave line.
                val path = Path()
                val half = s * 0.42f
                var first = true
                for (i in 0..12) {
                    val t = i / 12f
                    val x = c.x - half + t * half * 2f
                    val y = c.y + kotlin.math.sin(t * 2f * kotlin.math.PI.toFloat() * 1.5f) * s * 0.20f
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                }
                drawPath(path, tint, style = style)
            }
            "key_mapping", "prompts", "game_intro" -> {
                // Small pad with two dots.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.42f, c.y - s * 0.24f),
                    size = Size(s * 0.84f, s * 0.48f),
                    cornerRadius = CornerRadius(s * 0.22f, s * 0.22f),
                    style = style,
                )
                drawCircle(tint, radius = s * 0.06f, center = Offset(c.x - s * 0.14f, c.y - s * 0.02f))
                drawCircle(tint, radius = s * 0.06f, center = Offset(c.x + s * 0.14f, c.y - s * 0.02f))
            }
            "home_pages", "packs", "backup", "changelog", "web_apps" -> {
                // Page rect with a second line.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.32f, c.y - s * 0.38f),
                    size = Size(s * 0.64f, s * 0.76f),
                    cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                    style = style,
                )
                drawLine(
                    color = tint,
                    start = Offset(c.x - s * 0.16f, c.y - s * 0.10f),
                    end = Offset(c.x + s * 0.16f, c.y - s * 0.10f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(c.x - s * 0.16f, c.y + s * 0.10f),
                    end = Offset(c.x + s * 0.10f, c.y + s * 0.10f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            "cleaner", "hidden" -> {
                // Eye.
                drawOval(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.42f, c.y - s * 0.24f),
                    size = Size(s * 0.84f, s * 0.48f),
                    style = style,
                )
                drawCircle(tint, radius = s * 0.10f, center = c)
            }
            "desktop" -> {
                // Screen with a stand.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(c.x - s * 0.38f, c.y - s * 0.34f),
                    size = Size(s * 0.76f, s * 0.46f),
                    cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
                    style = style,
                )
                drawLine(tint, Offset(c.x, c.y + s * 0.12f), Offset(c.x, c.y + s * 0.32f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(c.x - s * 0.20f, c.y + s * 0.32f), Offset(c.x + s * 0.20f, c.y + s * 0.32f), stroke, StrokeCap.Round)
            }
            "folders", "glass_icons" -> {
                // Grid of four tiles.
                val r = s * 0.15f
                val d = s * 0.22f
                listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).forEach { (dx, dy) ->
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(c.x + dx * d - r, c.y + dy * d - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
                        style = style,
                    )
                }
            }
            else -> {
                // Sliders: two lines with knobs.
                val half = s * 0.42f
                drawLine(
                    color = tint,
                    start = Offset(c.x - half, c.y - s * 0.16f),
                    end = Offset(c.x + half, c.y - s * 0.16f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(tint, radius = s * 0.10f, center = Offset(c.x - s * 0.10f, c.y - s * 0.16f))
                drawLine(
                    color = tint,
                    start = Offset(c.x - half, c.y + s * 0.16f),
                    end = Offset(c.x + half, c.y + s * 0.16f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(tint, radius = s * 0.10f, center = Offset(c.x + s * 0.12f, c.y + s * 0.16f))
            }
        }
    }
}

/** One CONFIG section. Only the active section shows its content. */
@Composable
private fun ConfigSection(
    id: String,
    title: String,
    subtitle: String,
    activeId: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (id != activeId) return
    val palette = LocalLynPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = configSidebarLabel(id),
            color = palette.textOnDark,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = palette.mutedText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun ConfigCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(18.dp),
        content = content,
    )
}

@Composable
private fun FieldLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            // A clear frame on the chosen chip helps touch use on bright wallpapers.
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, palette.accentAmber, RoundedCornerShape(999.dp))
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.2f))
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) fg else fg.copy(alpha = 0.4f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
        Text(
            text = format(local),
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
        )
    }
    Slider(
        value = local,
        onValueChange = { local = it.coerceIn(range.start, range.endInclusive) },
        onValueChangeFinished = { onCommit(local) },
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = palette.accentCoral,
            activeTrackColor = palette.accentCoral,
            inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(12.dp))
            .navSlider(local, range) { next ->
                local = next
                onCommit(next)
            }
            .semantics { contentDescription = label },
    )
}

@Composable
private fun ConfigRow(
    title: String,
    description: String,
    actionLabel: String,
    radiusDp: Float,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radiusDp.dp))
            .navFocus(RoundedCornerShape(radiusDp.dp))
            .navClickable(onClickLabel = title) { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                color = palette.mutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentCoral)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/**
 * Opens the Android screen for an optional desktop extra: overlay, usage access or the
 * desktop navigation accessibility service. Falls back to the top-level settings page.
 */
private fun openDesktopPermission(context: Context, which: String) {
    val intent = when (which) {
        "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        else -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Opens a system settings page. Falls back to the top-level settings page. */
private fun openSystemSettings(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
