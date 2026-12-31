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
import com.example.lynlauncher.plugin.BackupMediaOptions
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
import java.io.File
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
    onExportBackup: (BackupMediaOptions) -> Unit,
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
    var keyMapOpen by remember { mutableStateOf(false) }
    var exportOptionsOpen by remember { mutableStateOf(false) }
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
                subtitle = "Effects and performance.",
                activeId = activeSectionId,
            ) {
            EffectsSection(state = state, viewModel = viewModel)            }

            ConfigSection(
                id = "addons",
                title = "ADD-ONS",
                subtitle = "Optional extras.",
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
                subtitle = "Cyberpunk accents for launcher and desktop.",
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
                subtitle = "Page transition motion.",
                activeId = activeSectionId,
            ) {
            PageTransitionsSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "system",
                title = "SYSTEM LINKS",
                subtitle = "Launcher and notifications.",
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
                subtitle = "Home and permissions.",
                activeId = activeSectionId,
            ) {
                SetupSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "desktop",
                title = "DESKTOP MODE",
                subtitle = "Second layout with dock and grid.",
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
                        text = "Second layout over the wallpaper. HOME stays as it is.",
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
                        text = "SHORTCUT: CTRL+ALT+D OR ${state.keyMappings.actionLabel(ControlActions.DESKTOP)}.",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "The LYN dock button opens the desktop menu. Ctrl+Space opens search.",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DESKTOP GRID")
                    Text(
                        text = "Columns for the desktop grid. AUTO fits the screen. Widgets snap to the chosen grid.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        DesktopSettings.GRID_COLUMN_OPTIONS.forEach { count ->
                            PillChip(
                                label = if (count == DesktopSettings.AUTO_GRID_COLUMNS) "AUTO" else count.toString(),
                                selected = state.desktop.gridColumns == count,
                            ) {
                                viewModel.setDesktopGridColumns(count)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DESKTOP LAYOUT LOCK")
                    Text(
                        text = "Blocks icon drags and widget moves until you unlock it. The dock menu has a quick lock and unlock row.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(label = "LOCKED", selected = state.desktop.layoutLocked) {
                            viewModel.setDesktopLayoutLock(true)
                        }
                        PillChip(label = "UNLOCKED", selected = !state.desktop.layoutLocked) {
                            viewModel.setDesktopLayoutLock(false)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("APP FINDER CARD")
                    Text(
                        text = "Popup card with all apps and folders. Drag items onto the desktop or dock.",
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
                        text = "Drop an app on a pinned dock icon to make a folder. Right-click items for options.",
                        color = palette.mutedText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("DESKTOP SHORTCUTS")
                    Text(
                        text = "Hold Ctrl and press a key in desktop mode.",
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
                        text = "Open the finder card.",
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
                        text = "Open the app grid.",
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
                        text = "Open the Cyber Glass radial menu.",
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
                        text = "Open the LYN dock panel.",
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
                        text = "Clear all recent apps.",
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
                        text = "Clear the oldest recent app.",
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
                        text = "Add widgets from the dock panel. Long press a widget to change its look or remove it.",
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
                        text = "Add HOME and RECENTS buttons to the dock. RECENTS needs the accessibility service.",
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
                        text = "Older recent apps open from the pile at the end of the dock.",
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
                        text = "Recent apps shown in the dock.",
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
                        text = "Show recent apps in the dock.",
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
                        text = "Clear recent apps from the dock and pile.",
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
                        text = "FAN: arc. COLUMN: up. ROW: across.",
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
                        text = "Animate the pile when it opens.",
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
                        text = "Separate theme for desktop mode. FOLLOW LAUNCHER uses the active theme.",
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
                        text = "LYN panels open as desktop windows. Drag the title bar to move, the corner to resize.",
                        color = palette.mutedText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                ConfigCard {
                    FieldLabel("OTHER APPS")
                    Text(
                        text = "Optional. LYN explains each permission before asking.",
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
                        text = "Open other apps in freeform windows when Android supports it.",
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
                        text = "Show the dock over other apps. Needs overlay permission.",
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
                        text = "Read recent apps from Android. Needs usage access.",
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
                    description = "Reset desktop dock, grid and recents.",
                    actionLabel = "RESET",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = { confirmDesktopReset = true },
                )
            }

            ConfigSection(
                id = "palette",
                title = "PALETTE & THEME",
                subtitle = "Colors and custom themes.",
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
                subtitle = "Shapes, cards and glass.",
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
                    text = "Tablets only. Phones use the split dock.",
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
                    text = "Glass card around each screen. Blur applies in Frosted, Liquid and IDGAF.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                CleanToggle(
                    title = "BACKGROUND CARD",
                    description = "Show the glass card around each screen.",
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
                subtitle = "Page direction.",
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
                    text = "Swipe pages evenly in the chosen direction. Each page keeps its own cards.",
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
                    text = "Tap an action, then press a button or key.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                PillButton(
                    label = "OPEN KEY MAP & TEST",
                    bg = palette.accentAmber,
                    fg = palette.bg,
                    onClick = { keyMapOpen = true },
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
                subtitle = "Startup animation.",
                activeId = activeSectionId,
            ) {

            val gameIntro = state.gameIntro
            ConfigCard {
                CleanToggle(
                    title = "STARTUP ANIMATION",
                    description = "Play a short logo intro when GAME opens.",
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
                    text = "Any key or tap skips the intro.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                FieldLabel("CUSTOM VIDEO // 4 SEC MAX")
                Text(
                    text = if (gameIntro.videoPath != null) "Custom video set." else "Built-in logo animation.",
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
                    text = "Up to 4 seconds. Stored on this phone.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "game_rules",
                title = "GAME RULES",
                subtitle = "Deck layout.",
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
                    text = "Games: Android games and manual picks. Favorites: starred only. All apps: everything.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(10.dp))
                CleanToggle(
                    title = "FAVORITES FIRST",
                    description = "Show starred games first.",
                    checked = state.design.gameFavoritesFirst,
                    onChange = viewModel::setGameFavoritesFirst,
                )
                CleanToggle(
                    title = "ADD MORE GAMES TILE",
                    description = "Show the add-games tile at the end.",
                    checked = state.design.gameShowAdd,
                    onChange = viewModel::setGameShowAdd,
                )
            }
            }

            ConfigSection(
                id = "glass_icons",
                title = "GLASS ICONS",
                subtitle = "App icon look.",
                activeId = activeSectionId,
            ) {

            val glassPerformance = LocalLynEffects.current.performance

            ConfigCard {
                CleanToggle(
                    title = "GLASS ICONS",
                    description = "Frosted glass tile behind app icons.",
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
                    text = "Mono uses the monochrome layer. Foreground uses the color layer.",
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
                subtitle = "Style and image.",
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
                subtitle = "APPS layout.",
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
                    text = "Grid: squares. Waterfall: staggered tiles. Carousel: one large card.",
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
                    text = "Columns in the app grid, waterfall and folder grid.",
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
                            text = "Off shows app titles only.",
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
                subtitle = "Hide interface text.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                Text(
                    text = "Hide interface parts. Errors stay visible.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(6.dp))
                CleanToggle(
                    title = "HIDE SCREEN TITLES",
                    description = "Hide the tab header.",
                    checked = state.design.hideTitles,
                    onChange = viewModel::setHideTitles,
                )
                CleanToggle(
                    title = "HIDE SUBTITLES",
                    description = "Hide the line under each header.",
                    checked = state.design.hideSubtitles,
                    onChange = viewModel::setHideSubtitles,
                )
                CleanToggle(
                    title = "HIDE CONTROLLER HELP BAR",
                    description = "Hide prompt bar and hint lines.",
                    checked = state.design.hideControllerHelp,
                    onChange = viewModel::setHideControllerHelp,
                )
                CleanToggle(
                    title = "HIDE STATUS LABELS",
                    description = "Hide small labels and counts.",
                    checked = state.design.hideStatusLabels,
                    onChange = viewModel::setHideStatusLabels,
                )
                CleanToggle(
                    title = "HIDE APP NAMES",
                    description = "Hide labels under icons.",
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
                    text = "Scales launcher text only.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "prompts",
                title = "CONTROLLER PROMPTS",
                subtitle = "Controller hints.",
                activeId = activeSectionId,
            ) {

            ControllerPromptsSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "focus_ring",
                title = "FOCUS RING",
                subtitle = "Focus outline.",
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
                subtitle = "Hero image.",
                activeId = activeSectionId,
            ) {

            ConfigRow(
                title = "DEFAULT HERO IMAGE",
                description = "Default image for HERO cards.",
                actionLabel = "PICK",
                radiusDp = geometry.cardRadiusDp,
                onClick = onPickArt,
            )

            if (state.artPath != null) {
                ConfigRow(
                    title = "REMOVE ART",
                    description = "Remove the picked image.",
                    actionLabel = "REMOVE",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = viewModel::onRemoveArt,
                )
            }
            }

            ConfigSection(
                id = "media_wave",
                title = "MEDIA WAVE",
                subtitle = "MEDIA panel wave.",
                activeId = activeSectionId,
            ) {
            ConfigCard {
                MediaWaveControls(controls = controls, viewModel = viewModel)
            }
            }

            ConfigSection(
                id = "sound",
                title = "SOUND // FEEDBACK",
                subtitle = "Sounds and haptics.",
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
                    text = "Tap to use. Preview plays one sound.",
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
                subtitle = "Packs and reset.",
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
                    text = "Packs are data only. No code runs.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }

            ConfigRow(
                title = "PACK IMPORT",
                description = "Load pack files or a zip up to 2 MB.",
                actionLabel = "IMPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportPack,
            )

            ConfigRow(
                title = "RESET TO DEFAULTS",
                description = "Reset packs, folders, wallpaper, design and sounds.",
                actionLabel = "RESET",
                radiusDp = geometry.cardRadiusDp,
                onClick = { confirmReset = true },
            )

            ConfigCard {
                FieldLabel("LAST MESSAGE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.message ?: "Bad pack values fall back to defaults.",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            }

            ConfigSection(
                id = "backup",
                title = "PROFILE",
                subtitle = "Save and restore setup.",
                activeId = activeSectionId,
            ) {

            ConfigRow(
                title = "EXPORT PROFILE",
                description = "Save setup and pick optional media.",
                actionLabel = "EXPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = { exportOptionsOpen = true },
            )

            ConfigRow(
                title = "IMPORT PROFILE",
                description = "Preview a saved profile before restore.",
                actionLabel = "LOAD",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportBackup,
            )

            ConfigRow(
                title = "RESTORE LAST SNAPSHOT",
                description = if (state.snapshotSavedAt > 0L) {
                    "Restore the snapshot from v${state.snapshotFromVersion}."
                } else {
                    "No snapshot saved yet."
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
                subtitle = "Home folders.",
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
                    text = "Folder edits override the pack layout. Dock pins stay from the pack.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "web_apps",
                title = "WEB APPS // ${apps.count { it.isWebApp }}",
                subtitle = "Web shortcuts.",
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
                subtitle = "Hidden apps.",
                activeId = activeSectionId,
            ) {

            ConfigCard {
                if (hiddenApps.isEmpty() && packHiddenApps.isEmpty()) {
                    Text(
                        text = "No hidden apps. Long press an app to hide or rename it.",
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

        if (keyMapOpen) {
            KeyMapDialog(
                state = state,
                viewModel = viewModel,
                onDismiss = { keyMapOpen = false },
            )
        }

        if (exportOptionsOpen) {
            val webIconCount = remember(exportOptionsOpen) {
                WebApps.list(context).count { WebApps.iconFile(context, it.id) != null }
            }
            BackupExportDialog(
                heroCount = state.heroArts.values.count { path -> File(path).isFile },
                webIconCount = webIconCount,
                hasIntroVideo = state.gameIntro.videoPath?.let { File(it).isFile } == true,
                onDismiss = { exportOptionsOpen = false },
                onExport = { options ->
                    exportOptionsOpen = false
                    onExportBackup(options)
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

