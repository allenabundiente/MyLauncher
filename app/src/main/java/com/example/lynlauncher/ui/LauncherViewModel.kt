package com.example.lynlauncher.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.util.Base64
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.pm.PackageInfoCompat
import com.example.lynlauncher.data.ArtStorage
import com.example.lynlauncher.data.DecorFiles
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.data.LaunchGuard
import com.example.lynlauncher.cyberglass.CyberAlarmScheduler
import com.example.lynlauncher.cyberglass.CyberGlassSettings
import com.example.lynlauncher.cyberglass.CyberWidgets
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.desktop.DesktopDockService
import com.example.lynlauncher.feedback.FeedbackEngine
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.AppOverride
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BackupMediaOptions
import com.example.lynlauncher.plugin.BackupPreview
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.ControlTiles
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.HomePage
import com.example.lynlauncher.plugin.KeyMappings
import com.example.lynlauncher.plugin.KeyMappingsCodec
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.plugin.CardOverride
import com.example.lynlauncher.plugin.ControllerPromptFamilies
import com.example.lynlauncher.plugin.ControllerPromptStyles
import com.example.lynlauncher.plugin.CustomTheme
import com.example.lynlauncher.plugin.DecorFonts
import com.example.lynlauncher.plugin.DecorItem
import com.example.lynlauncher.plugin.DecorKinds
import com.example.lynlauncher.plugin.DecorStore
import com.example.lynlauncher.plugin.DecorTextColors
import com.example.lynlauncher.plugin.DockFolder
import com.example.lynlauncher.plugin.DesktopItem
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.WidgetTints
import com.example.lynlauncher.plugin.DesktopWindow
import com.example.lynlauncher.plugin.DesktopWindows
import com.example.lynlauncher.plugin.RecentPileStyles
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.plugin.DockSettings
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.FocusRingColors
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GameIntroColors
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.GameRules
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.HeroArts
import com.example.lynlauncher.plugin.HomePageThemes
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.ImportResult
import com.example.lynlauncher.plugin.LauncherPackLoader
import com.example.lynlauncher.plugin.LoadedPacks
import com.example.lynlauncher.plugin.PackAppRule
import com.example.lynlauncher.plugin.PackFileStatus
import com.example.lynlauncher.plugin.PackIconRules
import com.example.lynlauncher.plugin.PackIcons
import com.example.lynlauncher.plugin.PackFiles
import com.example.lynlauncher.plugin.LynDesign
import com.example.lynlauncher.plugin.LynGameIntro
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.MediaWaves
import com.example.lynlauncher.plugin.PageTransitions
import com.example.lynlauncher.plugin.SoundStyles
import com.example.lynlauncher.plugin.TabThemes
import com.example.lynlauncher.plugin.ThemeColorRole
import com.example.lynlauncher.plugin.ThemeCombo
import com.example.lynlauncher.plugin.ThemeModes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.ThemeTones
import com.example.lynlauncher.plugin.ValueClamp
import com.example.lynlauncher.plugin.WallpaperStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt

/** State from packs, design choices, folders, art, wallpaper and sound settings. */
/** Theme, geometry and custom theme choices. */
@Immutable
data class ThemeUiState(
    val palette: LynPalette = LynPalette(),
    val packPalette: LynPalette = LynPalette(),
    val geometry: LynGeometry = LynGeometry(),
    val cardOverrides: Map<String, CardOverride> = emptyMap(),
    val design: LynDesign = LynDesign(),
    val customThemes: List<CustomTheme> = emptyList(),
)

/** HOME layout: pages, page choice, scroll direction, folders and hero card images. */
@Immutable
data class HomeUiState(
    val folders: List<FolderSpec> = emptyList(),
    val homePages: Map<String, List<HomePage>> = emptyMap(),
    val homePageIndex: Map<String, Int> = emptyMap(),
    val homeOrientation: String = HomeOrientations.HORIZONTAL,
    val heroArts: Map<String, String> = emptyMap(),
)

/** Dock buttons: order, hidden tabs and icon size. */
@Immutable
data class DockUiState(
    val pins: List<DockPin> = DockPin.DEFAULT_PINS,
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val iconDp: Float = DockSettings.DEFAULT_ICON_DP,
)

/**
 * Desktop Mode: a second layout with its own dock, desktop grid and recent apps.
 * Stored apart from the normal launcher prefs, so toggling never changes the normal layout.
 */
@Immutable
data class DesktopUiState(
    val enabled: Boolean = false,
    /** Null means the default dock: favorite apps, then the first apps. */
    val dockPins: List<String>? = null,
    /** Pinned dock icons that hold extra apps. Tap the dock icon to open its apps. */
    val dockFolders: List<DockFolder> = emptyList(),
    /** Apps that LYN launched, newest first. Launcher-tracked: no Usage access needed. */
    val recents: List<String> = emptyList(),
    /** Null means the default desktop grid: folders, then apps. */
    val grid: List<DesktopItem>? = null,
    /** Desktop grid density: AUTO_GRID_COLUMNS or a fixed column count. Widgets snap to it. */
    val gridColumns: Int = DesktopSettings.AUTO_GRID_COLUMNS,
    /** When true, desktop icon drags and widget moves and resizes are blocked. */
    val layoutLocked: Boolean = false,
    /** Desktop windows: open state, minimized, bounds, maximized and focus order. */
    val windows: List<DesktopWindow> = DesktopWindows.defaults(),
    /** LYN widgets placed on the desktop surface. */
    val widgets: List<DesktopWidget> = emptyList(),
    /** Optional: ask Android for freeform launch bounds, only on tablets that support it. */
    val freeformBounds: Boolean = false,
    /** Optional: small persistent dock over other apps. Needs the overlay permission. */
    val overlayDock: Boolean = false,
    /** Optional: read recent apps with Usage access. Off: recents are the apps LYN launched. */
    val usageRecents: Boolean = false,
    /** Package names from Usage access, newest first. Empty when access is missing. */
    val usageRecentPackages: List<String> = emptyList(),
    /** Optional: popup app finder card. The desktop grid holds only placed items. */
    val finder: Boolean = false,
    /** Key code combined with Ctrl to open or close the finder card. Default F. */
    val finderKey: Int = KeyEvent.KEYCODE_F,
    /** Key code combined with Ctrl to open or close the full APPS grid. Default E. */
    val appsKey: Int = KeyEvent.KEYCODE_E,
    /** Key code combined with Ctrl to open or close the LYN dock panel. Default L. */
    val panelKey: Int = KeyEvent.KEYCODE_L,
    /** Key code combined with Ctrl to open or close the Cyber Glass radial menu. Default R. */
    val radialKey: Int = KeyEvent.KEYCODE_R,
    /** Key code combined with Ctrl to clear every dock recent app. Default K. */
    val clearRecentsKey: Int = KeyEvent.KEYCODE_K,
    /** Key code combined with Ctrl to clear the oldest dock recent app. Default J. */
    val clearOneRecentKey: Int = KeyEvent.KEYCODE_J,
    /** How many recent apps show straight in the dock. The rest sit in the pile. */
    val recentCount: Int = DesktopSettings.DEFAULT_DOCK_RECENT_ICONS,
    /** Show recent apps and the pile in the dock. */
    val showRecents: Boolean = true,
    /** Show the native HOME and RECENTS shortcut buttons in the dock. */
    val navButtons: Boolean = true,
    /** Style for the dock recent-app pile pop-out: FAN, COLUMN or ROW. */
    val pileStyle: String = RecentPileStyles.FAN,
    /** Pile pop-out animation. Off: the pile opens and closes at once. */
    val pileAnimation: Boolean = true,
    /** Draw the dock bar border, like the WIDGET LOOK border control. */
    val dockBorderEnabled: Boolean = true,
    /** Border opacity for the dock bar, from 0.05 to 1. */
    val dockBorderOpacity: Float = 1f,
    /** Dock bar base card opacity, 0 clear to 1 solid. The default 0 keeps the dock clear. */
    val dockBackgroundOpacity: Float = 0f,
    /** Dock bar base card tint id for the hologram look. See [WidgetTints]. */
    val dockTint: String = WidgetTints.NONE,
    /** Desktop dock icon scale, 0.7 to 1.4. The default 1 keeps the current icon size. */
    val dockIconScale: Float = 1f,
    /** Dex (desktop mode) theme id, or DesktopTheme.FOLLOW for the active launcher theme. */
    val theme: String = DesktopTheme.FOLLOW,
)

/** Launcher state, split by area so each screen reads only what it needs. */
@Immutable
data class LauncherUiState(
    val theme: ThemeUiState = ThemeUiState(),
    val home: HomeUiState = HomeUiState(),
    val dock: DockUiState = DockUiState(),
    val desktop: DesktopUiState = DesktopUiState(),
    val keyMappings: KeyMappings = KeyMappings(),
    val appOverrides: Map<String, AppOverride> = emptyMap(),
    /** Per-app rules from the active layout pack, keyed by package name. User overrides win. */
    val packApps: Map<String, PackAppRule> = emptyMap(),
    /** Icon pack package and custom app icon names from the active theme pack. */
    val packIcons: PackIcons = PackIcons(),
    val artPath: String? = null,
    val artVersion: Int = 0,
    val wallpaperPath: String? = null,
    val wallpaperVersion: Int = 0,
    val gameIntro: LynGameIntro = LynGameIntro(),
    /** Optional Cyber Glass add-on settings. Both toggles are off by default. */
    val cyberGlass: CyberGlassSettings = CyberGlassSettings(),
    /** Free-form PNG and text decorations, keyed by "home:<pageId>:<orientation>" or "desktop:<orientation>". */
    val decorLayouts: Map<String, List<DecorItem>> = emptyMap(),
    /** True while the shared decoration editor overlay is open on HOME or desktop. */
    val decorEditMode: Boolean = false,
    val decorSelectedId: String? = null,
    /** Layout keys with at least one decoration change that can be undone. */
    val decorUndoKeys: Set<String> = emptySet(),
    val packSource: String = "BUILT-IN PACK",
    val packFiles: List<PackFileStatus> = emptyList(),
    /** True while the key map tester is open, so desktop Ctrl shortcuts do not run. */
    val keyMapTestActive: Boolean = false,
    val message: String? = null,
    /** Automatic profile snapshot saved before the first start of a new version. */
    val snapshotSavedAt: Long = 0L,
    val snapshotFromVersion: String = "",
    /** Summary of a picked profile, shown before import replaces current data. */
    val backupPreview: BackupPreview? = null,
) {
    // Flat views keep screen code short and stable while the state is stored by area.
    val palette: LynPalette get() = theme.palette
    val packPalette: LynPalette get() = theme.packPalette
    val geometry: LynGeometry get() = theme.geometry
    val cardOverrides: Map<String, CardOverride> get() = theme.cardOverrides
    val design: LynDesign get() = theme.design
    val customThemes: List<CustomTheme> get() = theme.customThemes
    val folders: List<FolderSpec> get() = home.folders
    val homePages: Map<String, List<HomePage>> get() = home.homePages
    val homePageIndex: Map<String, Int> get() = home.homePageIndex
    val homeOrientation: String get() = home.homeOrientation
    val heroArts: Map<String, String> get() = home.heroArts
    val dockPins: List<DockPin> get() = dock.pins
    val dockOrder: List<String> get() = dock.order
    val dockHidden: Set<String> get() = dock.hidden
    val dockIconDp: Float get() = dock.iconDp
}

/** Sound, haptics and MEDIA wave settings. Kept apart so slider drags do not recompose every screen. */
@Immutable
data class LauncherControls(
    val soundVolume: Float = 0.65f,
    val hapticsEnabled: Boolean = true,
    val soundStyle: String = SoundStyles.DEFAULT,
    val mediaWaveEnabled: Boolean = true,
    val mediaWaveStyle: String = MediaWaves.WAVE,
    val mediaWaveColor: String = MediaWaves.COLOR_THEME,
    val mediaWaveSpeed: Float = 1f,
    val mediaWaveHeight: Float = 0.7f,
)

/**
 * Loads packs, design choices and art, imports packs and backups,
 * saves folders, and keeps the feedback engine in sync.
 */
private data class DesktopShortcutKeys(
    val finder: Int,
    val apps: Int,
    val panel: Int,
    val clearRecents: Int,
    val clearOneRecent: Int,
    val radial: Int,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = appContext.getSharedPreferences("lyn_prefs", Context.MODE_PRIVATE)
    private val loader = LauncherPackLoader(appContext)
    private val snapshotFile = File(appContext.filesDir, "profile_snapshot.json")
    private var pendingBackupBytes: ByteArray? = null

    val feedback = FeedbackEngine(appContext)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _controls = MutableStateFlow(LauncherControls())
    val controls: StateFlow<LauncherControls> = _controls.asStateFlow()

    private var packs: LoadedPacks = LoadedPacks()

    init {
        val loaded = loader.load()
        packs = loaded
        PackIconRules.set(loaded.icons)
        val savedVolume = prefs.getFloat(KEY_VOLUME, Float.NaN)
        val volume = if (savedVolume.isNaN()) loaded.sound.globalVolume else ValueClamp.volume(savedVolume)
        val haptics = prefs.getBoolean(KEY_HAPTICS, true)
        val soundStyle = SoundStyles.clean(prefs.getString(KEY_SOUND_STYLE, null))
        val mediaWaveEnabled = prefs.getBoolean(KEY_WAVE_ENABLED, true)
        val mediaWaveStyle = MediaWaves.cleanStyle(prefs.getString(KEY_WAVE_STYLE, null))
        val mediaWaveColor = MediaWaves.cleanColor(prefs.getString(KEY_WAVE_COLOR, null))
        val mediaWaveSpeed = MediaWaves.cleanSpeed(prefFloat(KEY_WAVE_SPEED, 1f))
        val mediaWaveHeight = MediaWaves.cleanHeight(prefFloat(KEY_WAVE_HEIGHT, 0.7f))
        val artPath = prefs.getString(KEY_ART, null)?.takeIf { File(it).isFile }
        val heroArts = HeroArts.decodePrefs(prefs.getString(KEY_HERO_ARTS, null))
            .filterValues { path -> File(path).isFile && File(path).parentFile == appContext.filesDir }
        val wallpaperPath = prefs.getString(KEY_WALLPAPER, null)?.takeIf { File(it).isFile }
        val legacyBento = BentoLayouts.decodePrefs(prefs.getString(KEY_BENTO, null))
        val homePages = BentoPages.decode(
            prefs.getString(KEY_HOME_PAGES, null)?.let { runCatching { JSONObject(it) }.getOrNull() },
            legacyBento,
        )
        val homePageIndex = readPageIndex()
        val homeOrientation = HomeOrientations.clean(prefs.getString(KEY_HOME_ORIENTATION, null))
        val keyMappings = KeyMappingsCodec.decodePrefs(prefs.getString(KEY_KEYMAP, null))
        val appOverrides = AppOverrides.decodePrefs(prefs.getString(KEY_APPS, null))
        val customThemes = ThemeProfiles.decodePrefs(prefs.getString(KEY_THEMES, null))
        val design = readDesign(loaded, customThemes)
        val gameIntro = readGameIntro()
        val cyberGlass = CyberGlassSettings.decode(prefs.getString(KEY_CYBER_GLASS, null))
        val decorLayouts = DecorStore.decode(prefs.getString(KEY_DECOR_LAYOUTS, null))
        val desktopKeys = readDesktopKeys()
        val desktop = DesktopUiState(
            enabled = prefs.getBoolean(KEY_DESKTOP_ON, false),
            dockPins = DesktopSettings.decodeKeyList(prefs.getString(KEY_DESKTOP_DOCK, null), DesktopSettings.MAX_DOCK),
            dockFolders = DesktopSettings.decodeDockFolders(prefs.getString(KEY_DESKTOP_DOCK_FOLDERS, null)),
            recents = DesktopSettings.decodeKeyList(prefs.getString(KEY_DESKTOP_RECENTS, null), DesktopSettings.MAX_DOCK)
                ?: emptyList(),
            grid = DesktopSettings.decodeGrid(prefs.getString(KEY_DESKTOP_GRID, null)),
            gridColumns = DesktopSettings.cleanGridColumns(
                prefs.getInt(KEY_DESKTOP_GRID_COLUMNS, DesktopSettings.AUTO_GRID_COLUMNS),
            ),
            layoutLocked = prefs.getBoolean(KEY_DESKTOP_LAYOUT_LOCK, false),
            windows = DesktopWindows.decode(prefs.getString(KEY_DESKTOP_WINDOWS, null)),
            widgets = DesktopWidgets.decode(prefs.getString(KEY_DESKTOP_WIDGETS, null)),
            freeformBounds = prefs.getBoolean(KEY_DESKTOP_FREEFORM, false),
            overlayDock = prefs.getBoolean(KEY_DESKTOP_OVERLAY, false),
            usageRecents = prefs.getBoolean(KEY_DESKTOP_USAGE, false),
            finder = prefs.getBoolean(KEY_DESKTOP_FINDER, false),
            finderKey = desktopKeys.finder,
            appsKey = desktopKeys.apps,
            panelKey = desktopKeys.panel,
            radialKey = desktopKeys.radial,
            clearRecentsKey = desktopKeys.clearRecents,
            clearOneRecentKey = desktopKeys.clearOneRecent,
            recentCount = DesktopSettings.cleanRecentCount(
                prefs.getInt(KEY_DESKTOP_RECENT_COUNT, DesktopSettings.DEFAULT_DOCK_RECENT_ICONS),
            ),
            showRecents = prefs.getBoolean(KEY_DESKTOP_SHOW_RECENTS, true),
            navButtons = prefs.getBoolean(KEY_DESKTOP_NAV_BUTTONS, true),
            pileStyle = RecentPileStyles.clean(prefs.getString(KEY_DESKTOP_PILE_STYLE, null)),
            pileAnimation = prefs.getBoolean(KEY_DESKTOP_PILE_ANIMATION, true),
            dockBorderEnabled = prefs.getBoolean(KEY_DESKTOP_DOCK_BORDER, true),
            dockBorderOpacity = prefs.getFloat(KEY_DESKTOP_DOCK_BORDER_OPACITY, 1f)
                .takeIf { it.isFinite() }?.coerceIn(0.05f, 1f) ?: 1f,
            dockBackgroundOpacity = prefs.getFloat(KEY_DESKTOP_DOCK_OPACITY, Float.NaN)
                .takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                ?: if (prefs.getBoolean(KEY_DESKTOP_DOCK_BACKGROUND, false)) 1f else 0f,
            dockTint = WidgetTints.clean(prefs.getString(KEY_DESKTOP_DOCK_TINT, null)),
            dockIconScale = prefs.getFloat(KEY_DESKTOP_DOCK_ICON_SCALE, 1f)
                .takeIf { it.isFinite() }?.coerceIn(0.7f, 1.4f) ?: 1f,
            theme = DesktopTheme.clean(prefs.getString(KEY_DESKTOP_THEME, null), customThemes),
        )

        val snapshotExists = snapshotFile.isFile && snapshotFile.length() > 0
        feedback.applySoundPack(SoundStyles.withProfiles(loaded.sound, soundStyle), haptics)
        feedback.setVolume(volume)
        _controls.value = LauncherControls(
            soundVolume = volume,
            hapticsEnabled = haptics,
            soundStyle = soundStyle,
            mediaWaveEnabled = mediaWaveEnabled,
            mediaWaveStyle = mediaWaveStyle,
            mediaWaveColor = mediaWaveColor,
            mediaWaveSpeed = mediaWaveSpeed,
            mediaWaveHeight = mediaWaveHeight,
        )
        _uiState.value = LauncherUiState(
            theme = ThemeUiState(
                palette = ThemeProfiles.paletteFor(design.preset, loaded.palette, customThemes, systemDark()),
                packPalette = loaded.palette,
                geometry = readGeometry(loaded),
                cardOverrides = if (design.preset == LynPalettes.PACK) loaded.cardOverrides else emptyMap(),
                design = design,
                customThemes = customThemes,
            ),
            home = HomeUiState(
                folders = loaded.folders,
                homePages = homePages,
                homePageIndex = homePageIndex,
                homeOrientation = homeOrientation,
                heroArts = heroArts,
            ),
            dock = DockUiState(
                pins = loaded.dockPins,
                order = DockSettings.cleanOrder(readDockOrder()),
                hidden = DockSettings.cleanHidden(readDockHidden()),
                iconDp = DockSettings.cleanIcon(prefFloat(KEY_DOCK_ICON, DockSettings.DEFAULT_ICON_DP)),
            ),
            desktop = desktop,
            keyMappings = keyMappings,
            appOverrides = appOverrides,
            packApps = loaded.appRules,
            packIcons = loaded.icons,
            artPath = artPath,
            wallpaperPath = wallpaperPath,
            gameIntro = gameIntro,
            cyberGlass = cyberGlass,
            decorLayouts = decorLayouts,
            packSource = if (loaded.imported) "IMPORTED PACK" else "BUILT-IN PACK",
            packFiles = loader.packStatus(),
            snapshotSavedAt = if (snapshotExists) LaunchGuard.snapshotSavedAt(appContext) else 0L,
            snapshotFromVersion = if (snapshotExists) LaunchGuard.snapshotFromVersion(appContext) else "",
        )
    }

    // ---- art and wallpaper ----

    /** Target of the next image picker result: null for the default hero art, or a HeroArts key. */
    private var pendingArtTarget: String? = null

    /** Remembers which image the picker result belongs to. Must be called before the picker opens. */
    fun beginArtPick(targetKey: String?) {
        pendingArtTarget = HeroArts.cleanKey(targetKey)
    }

    /**
     * Copies the picked image into app storage. With a pending card key the image is saved for
     * that HERO card only, so each hero card can show a different image.
     */
    fun onArtPicked(uri: Uri) {
        val target = pendingArtTarget
        pendingArtTarget = null
        viewModelScope.launch {
            if (target != null) {
                val path = withContext(Dispatchers.IO) {
                    ArtStorage.save(appContext, uri, fileName = HeroArts.fileName(target))
                }
                if (path != null) {
                    saveHeroArts(_uiState.value.heroArts + (target to path), message = "HERO IMAGE SAVED")
                } else {
                    _uiState.update { it.copy(message = "IMAGE NOT SAVED: PICK AN IMAGE UNDER 8 MB") }
                }
                return@launch
            }
            val path = withContext(Dispatchers.IO) { ArtStorage.save(appContext, uri) }
            if (path != null) {
                prefs.edit().putString(KEY_ART, path).apply()
                _uiState.update {
                    it.copy(
                        artPath = path,
                        artVersion = it.artVersion + 1,
                        message = "ART SAVED",
                    )
                }
            } else {
                _uiState.update { it.copy(message = "IMAGE NOT SAVED: PICK AN IMAGE UNDER 8 MB") }
            }
        }
    }

    private fun saveHeroArts(next: Map<String, String>, message: String? = null) {
        prefs.edit().putString(KEY_HERO_ARTS, HeroArts.encode(next).toString()).apply()
        _uiState.update {
            it.copy(
                home = it.home.copy(heroArts = next),
                artVersion = it.artVersion + 1,
                message = message ?: it.message,
            )
        }
    }

    fun onRemoveArt() {
        ArtStorage.delete(appContext, _uiState.value.artPath)
        prefs.edit().remove(KEY_ART).apply()
        _uiState.update {
            it.copy(artPath = null, artVersion = it.artVersion + 1, message = "ART REMOVED")
        }
    }

    /** Copies the picked image into app storage and uses it as the custom wallpaper. */
    fun onWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                ArtStorage.save(appContext, uri, fileName = "wallpaper_image", maxBytes = 12 * 1024 * 1024)
            }
            if (path == null) {
                _uiState.update { it.copy(message = "IMAGE NOT SAVED: PICK AN IMAGE UNDER 12 MB") }
                return@launch
            }
            // The new image reuses the same file name, so oldPath can equal path. Keep the new file.
            val oldPath = _uiState.value.wallpaperPath
            if (oldPath != null && oldPath != path) ArtStorage.delete(appContext, oldPath)
            prefs.edit()
                .putString(KEY_WALLPAPER, path)
                .putString(KEY_WALL_STYLE, WallpaperStyles.CUSTOM)
                .apply()
            val design = _uiState.value.design.copy(wallpaperStyle = WallpaperStyles.CUSTOM)
            _uiState.update { it.copy(wallpaperPath = path, wallpaperVersion = it.wallpaperVersion + 1) }
            publish(packs, design, message = "WALLPAPER SET")
        }
    }

    // ---- free-form decorations (PNG + text layers) ----

    private var decorSaveJob: Job? = null
    private val decorUndo = HashMap<String, ArrayDeque<List<DecorItem>>>()
    private val decorGestureStart = HashMap<String, List<DecorItem>>()

    private fun scheduleDecorSave() {
        if (decorSaveJob?.isActive == true) return
        decorSaveJob = viewModelScope.launch {
            delay(220)
            prefs.edit().putString(KEY_DECOR_LAYOUTS, DecorStore.encode(_uiState.value.decorLayouts).toString()).apply()
            decorSaveJob = null
        }
    }

    /** Writes pending decoration changes right away, for example when edit mode closes. */
    private fun flushDecorSave() {
        decorSaveJob?.cancel()
        decorSaveJob = null
        prefs.edit().putString(KEY_DECOR_LAYOUTS, DecorStore.encode(_uiState.value.decorLayouts).toString()).apply()
    }

    fun setDecorEditMode(on: Boolean) {
        if (!on) {
            flushDecorSave()
            decorUndo.clear()
            decorGestureStart.clear()
            val usedFiles = _uiState.value.decorLayouts.values.flatten()
                .filter { it.kind == DecorKinds.IMAGE && it.file.isNotEmpty() }
                .map { it.file }
                .toSet()
            viewModelScope.launch(Dispatchers.IO) { DecorFiles.cleanupUnused(appContext, usedFiles) }
        }
        _uiState.update {
            it.copy(
                decorEditMode = on,
                decorSelectedId = null,
                decorUndoKeys = emptySet(),
                message = if (on) "DECOR EDIT: DRAG, PINCH, ROTATE. DONE LOCKS THE LAYOUT." else "DECOR LOCKED",
            )
        }
    }

    fun setDecorSelected(id: String?) {
        _uiState.update { it.copy(decorSelectedId = id) }
    }

    fun setKeyMapTestActive(on: Boolean) {
        _uiState.update { it.copy(keyMapTestActive = on) }
    }

    private fun pushDecorUndo(key: String, snapshot: List<DecorItem>) {
        val stack = decorUndo.getOrPut(key) { ArrayDeque() }
        val saved = snapshot.toList()
        if (stack.lastOrNull() != saved) {
            stack.addLast(saved)
            while (stack.size > 24) stack.removeFirst()
        }
        val keys = decorUndo.filterValues { it.isNotEmpty() }.keys.toSet()
        if (_uiState.value.decorUndoKeys != keys) _uiState.update { it.copy(decorUndoKeys = keys) }
    }

    /** Starts one drag, pinch or rotate gesture so it becomes one undo step. */
    fun beginDecorGesture(key: String) {
        val cleanKey = DecorStore.cleanKey(key)
        if (cleanKey.isEmpty() || decorGestureStart.containsKey(cleanKey)) return
        decorGestureStart[cleanKey] = _uiState.value.decorLayouts[cleanKey].orEmpty().toList()
    }

    fun endDecorGesture(key: String) {
        val cleanKey = DecorStore.cleanKey(key)
        val start = decorGestureStart.remove(cleanKey) ?: return
        val current = _uiState.value.decorLayouts[cleanKey].orEmpty()
        if (current != start) {
            pushDecorUndo(cleanKey, start)
            scheduleDecorSave()
        }
    }

    /** Restores the layout before the last decoration change. */
    fun undoDecor(key: String) {
        val cleanKey = DecorStore.cleanKey(key)
        val stack = decorUndo[cleanKey]
        val previous = stack?.removeLastOrNull()
        if (previous == null) {
            _uiState.update { it.copy(message = "NOTHING TO UNDO") }
            return
        }
        if (stack.isEmpty()) decorUndo.remove(cleanKey)
        val next = previous.take(DecorStore.MAX_ITEMS_PER_LAYOUT).map { DecorStore.cleanItem(it) }
        _uiState.update { state ->
            val layouts = LinkedHashMap(state.decorLayouts)
            if (next.isEmpty()) layouts.remove(cleanKey) else layouts[cleanKey] = next
            state.copy(
                decorLayouts = layouts,
                decorSelectedId = state.decorSelectedId?.takeIf { id -> next.any { it.id == id } },
                decorUndoKeys = decorUndo.filterValues { it.isNotEmpty() }.keys.toSet(),
                message = "UNDO",
            )
        }
        flushDecorSave()
    }

    private fun updateDecorList(
        key: String,
        history: Boolean = true,
        transform: (List<DecorItem>) -> List<DecorItem>,
    ) {
        val cleanKey = DecorStore.cleanKey(key)
        if (cleanKey.isEmpty()) return
        val current = _uiState.value.decorLayouts[cleanKey].orEmpty()
        val next = transform(current).take(DecorStore.MAX_ITEMS_PER_LAYOUT).map { DecorStore.cleanItem(it) }
        if (next == current) return
        if (history) pushDecorUndo(cleanKey, current)
        _uiState.update { state ->
            val layouts = LinkedHashMap(state.decorLayouts)
            if (next.isEmpty()) layouts.remove(cleanKey) else layouts[cleanKey] = next
            state.copy(decorLayouts = layouts)
        }
        scheduleDecorSave()
    }

    /** Copies a picked image into app storage and adds it as a borderless PNG layer. */
    fun importDecorImage(key: String, uri: Uri, containerAspect: Float) {
        viewModelScope.launch {
            _uiState.update { it.copy(message = "IMPORTING PNG...") }
            val imported = withContext(Dispatchers.IO) { DecorFiles.importImage(appContext, uri) }
            if (imported == null) {
                _uiState.update { it.copy(message = "PNG NOT ADDED: PICK AN IMAGE UNDER 60 MP") }
                return@launch
            }
            val cleanKey = DecorStore.cleanKey(key)
            val existing = _uiState.value.decorLayouts[cleanKey].orEmpty()
            val aspect = if (containerAspect.isFinite() && containerAspect > 0.05f) containerAspect else 1f
            val imageAspect = (imported.width.toFloat() / imported.height.coerceAtLeast(1)).coerceIn(0.05f, 20f)
            val rawW = 0.42f
            val rawH = rawW * aspect / imageAspect
            val h = rawH.coerceIn(0.10f, 0.75f)
            val w = (if (rawH > 0.75f || rawH < 0.10f) h * imageAspect / aspect else rawW).coerceIn(0.08f, 0.92f)
            val slot = existing.size % 5
            val item = DecorStore.cleanItem(
                DecorItem(
                    id = DecorStore.newId(),
                    kind = DecorKinds.IMAGE,
                    x = (0.5f + (slot - 2) * 0.035f).coerceIn(0f, 1f),
                    y = (0.5f + ((slot % 3) - 1) * 0.035f).coerceIn(0f, 1f),
                    w = w,
                    h = h,
                    file = imported.name,
                    locked = false,
                ),
            )
            updateDecorList(cleanKey) { it + item }
            _uiState.update { it.copy(decorSelectedId = item.id, message = "PNG ADDED · DRAG, PINCH, ROTATE") }
        }
    }

    /** Adds a free text layer with a bundled open-license font. */
    fun addDecorText(key: String) {
        val cleanKey = DecorStore.cleanKey(key)
        val existing = _uiState.value.decorLayouts[cleanKey].orEmpty()
        val slot = existing.size % 5
        val item = DecorStore.cleanItem(
            DecorItem(
                id = DecorStore.newId(),
                kind = DecorKinds.TEXT,
                x = (0.5f + (slot - 2) * 0.035f).coerceIn(0f, 1f),
                y = 0.42f,
                w = 0.55f,
                h = 0.16f,
                text = "LYN",
                font = DecorFonts.ORBITRON,
                colorRole = DecorTextColors.TEXT,
                locked = false,
            ),
        )
        updateDecorList(cleanKey) { it + item }
        _uiState.update { it.copy(decorSelectedId = item.id, message = "TEXT ADDED · TAP TO EDIT") }
    }

    fun updateDecorItem(key: String, item: DecorItem, recordHistory: Boolean = true) {
        updateDecorList(key, history = recordHistory) { list -> list.map { if (it.id == item.id) item else it } }
    }

    /** Moves one item in the shared image/text layer list. +1 moves it forward (above), -1 back (below). */
    fun moveDecorItem(key: String, id: String, delta: Int) {
        updateDecorList(key) { list ->
            val index = list.indexOfFirst { it.id == id }
            val target = (index + delta).coerceIn(0, list.lastIndex)
            if (index < 0 || target == index) return@updateDecorList list
            val next = list.toMutableList()
            val moved = next.removeAt(index)
            next.add(target, moved)
            next
        }
    }

    fun duplicateDecorItem(key: String, id: String) {
        var newId: String? = null
        updateDecorList(key) { list ->
            val index = list.indexOfFirst { it.id == id }
            if (index < 0) return@updateDecorList list
            val source = list[index]
            val copy = DecorStore.cleanItem(
                source.copy(
                    id = DecorStore.newId(),
                    x = (source.x + 0.04f).coerceIn(0f, 1f),
                    y = (source.y + 0.04f).coerceIn(0f, 1f),
                    locked = false,
                ),
            )
            newId = copy.id
            val next = list.toMutableList()
            next.add(index + 1, copy)
            next
        }
        newId?.let { selected -> _uiState.update { it.copy(decorSelectedId = selected) } }
    }

    fun removeDecorItem(key: String, id: String) {
        val cleanKey = DecorStore.cleanKey(key)
        val removed = _uiState.value.decorLayouts[cleanKey]?.firstOrNull { it.id == id } ?: return
        updateDecorList(cleanKey) { list -> list.filterNot { it.id == id } }
        _uiState.update {
            it.copy(
                decorSelectedId = if (it.decorSelectedId == id) null else it.decorSelectedId,
                message = "DECORATION REMOVED",
            )
        }
        // Keep the PNG file while the editor is open so UNDO can bring the layer back.
        // The file is removed when the editor closes if no layout uses it.
        if (removed.kind == DecorKinds.IMAGE && removed.file.isNotEmpty()) {
            _uiState.update { it.copy(message = "DECORATION REMOVED · UNDO AVAILABLE") }
        }
    }

    // ---- design setters ----

    fun setPreset(id: String) {
        val themes = _uiState.value.customThemes
        val clean = ThemeProfiles.cleanSelectedId(id, themes)
        prefs.edit().putString(KEY_PRESET, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(preset = clean),
            message = "PALETTE: ${ThemeProfiles.selectedLabel(clean, themes)}",
        )
    }

    /** Sets or clears the theme of one tab. [TabThemes.FOLLOW] makes the tab follow the global palette. */
    fun setTabTheme(tabId: String, themeId: String) {
        val state = _uiState.value
        val tab = tabId.trim().lowercase()
        if (tab !in TabThemes.TABS) return
        val themes = state.customThemes
        val clean = TabThemes.cleanSelection(themeId, themes)
        val next = LinkedHashMap(state.design.tabThemes)
        if (clean == TabThemes.FOLLOW) next.remove(tab) else next[tab] = clean
        prefs.edit().putString(KEY_TAB_THEMES, TabThemes.encodePrefs(next)).apply()
        publish(
            packs,
            state.design.copy(tabThemes = next),
            message = "${TabThemes.label(tab)} THEME: ${TabThemes.labelFor(clean, themes)}",
        )
    }

    /** Sets or clears the theme of one HOME page. [HomePageThemes.FOLLOW] follows the HOME tab theme. */
    fun setHomePageTheme(pageId: String, themeId: String) {
        val state = _uiState.value
        val page = HomePageThemes.cleanPageId(pageId) ?: return
        val themes = state.customThemes
        val clean = HomePageThemes.cleanSelection(themeId, themes)
        val next = LinkedHashMap(state.design.homePageThemes)
        if (clean == HomePageThemes.FOLLOW) next.remove(page) else next[page] = clean
        val saved = HomePageThemes.clean(next, themes)
        prefs.edit().putString(KEY_HOME_PAGE_THEMES, HomePageThemes.encodePrefs(saved)).apply()
        publish(
            packs,
            state.design.copy(homePageThemes = saved),
            message = "PAGE THEME: ${if (clean == HomePageThemes.FOLLOW) "GLOBAL" else ThemeProfiles.selectedLabel(clean, themes)}",
        )
    }

    // ---- theme sharing and snapshots ----

    /** Theme to share: the active custom theme, or a snapshot of the active preset. */
    private fun shareableActiveTheme(): CustomTheme {
        val state = _uiState.value
        val existing = state.customThemes.firstOrNull { it.id == state.design.preset }
        if (existing != null) return existing
        val label = ThemeProfiles.selectedLabel(state.design.preset, state.customThemes)
        val palette = ThemeProfiles.paletteFor(
            state.design.preset,
            state.packPalette,
            state.customThemes,
            systemDark(),
        )
        val basePreset = state.design.preset.takeIf {
            it == LynPalettes.PACK || LynPalettes.PRESETS.any { preset -> preset.id == it }
        } ?: LynPalettes.PACK
        return ThemeProfiles.fromPalette(
            id = "share",
            name = "$label COPY",
            basePreset = basePreset,
            palette = palette,
            style = ThemeProfiles.styleFor(state.design.preset, state.customThemes),
        )
    }

    /** Copies the active theme as a text code with hex colors to the clipboard. */
    fun copyThemeCode() {
        val code = ThemeProfiles.encodeShare(shareableActiveTheme())
        val ok = runCatching {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@runCatching false
            clipboard.setPrimaryClip(ClipData.newPlainText("LYN THEME", code))
            true
        }.getOrDefault(false)
        _uiState.update {
            it.copy(message = if (ok) "THEME CODE COPIED" else "THEME CODE NOT COPIED")
        }
    }

    /** Adds a theme from the theme code in the clipboard as a new custom theme. */
    fun pasteThemeCode() {
        val state = _uiState.value
        val clip = runCatching {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(appContext)?.toString()
        }.getOrNull()
        val decoded = ThemeProfiles.decodeShare(clip)
        if (decoded == null) {
            _uiState.update { it.copy(message = "NO THEME CODE IN CLIPBOARD") }
            return
        }
        val themes = state.customThemes
        if (themes.size >= ThemeProfiles.MAX_THEMES) {
            _uiState.update { it.copy(message = "THEME LIMIT REACHED (${ThemeProfiles.MAX_THEMES})") }
            return
        }
        val baseLabel = ThemeProfiles.sanitizeName(decoded.name) ?: "SHARED THEME"
        val name = ThemeProfiles.sanitizeName("$baseLabel COPY") ?: "SHARED THEME"
        val theme = decoded.copy(id = ThemeProfiles.newId(themes), name = name)
        saveTheme(theme, themes + theme, "THEME PASTED FROM CLIPBOARD")
    }

    /** Saves a snapshot of the active theme as a custom theme, so later changes do not touch it. */
    fun snapshotTheme() {
        val state = _uiState.value
        val copy = createThemeCopy(state, state.design.preset) ?: return
        saveTheme(copy, state.customThemes + copy, "THEME SNAPSHOT SAVED")
    }

    // ---- theme editor ----

    private fun systemDark(): Boolean =
        (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun createThemeCopy(state: LauncherUiState, sourcePreset: String): CustomTheme? {
        val themes = state.customThemes
        if (themes.size >= ThemeProfiles.MAX_THEMES) {
            _uiState.update { it.copy(message = "THEME LIMIT REACHED (${ThemeProfiles.MAX_THEMES})") }
            return null
        }
        val existing = themes.firstOrNull { it.id == sourcePreset }
        val baseLabel = existing?.name ?: ThemeProfiles.selectedLabel(sourcePreset, themes)
        val id = ThemeProfiles.newId(themes)
        val name = ThemeProfiles.sanitizeName("$baseLabel COPY") ?: "CUSTOM COPY"
        if (existing != null) return existing.copy(id = id, name = name)
        val resolved = ThemeProfiles.paletteFor(sourcePreset, state.packPalette, themes, systemDark())
        val basePreset = sourcePreset.takeIf {
            it == LynPalettes.PACK || LynPalettes.PRESETS.any { preset -> preset.id == it }
        } ?: LynPalettes.PACK
        return ThemeProfiles.fromPalette(
            id = id,
            name = name,
            basePreset = basePreset,
            palette = resolved,
            style = LynPalettes.styleFor(sourcePreset),
        )
    }

    fun editPalette() {
        val state = _uiState.value
        val existing = state.customThemes.firstOrNull { it.id == state.design.preset }
        if (existing != null) {
            _uiState.update { it.copy(message = "EDITING ${existing.name}") }
            return
        }
        val copy = createThemeCopy(state, state.design.preset) ?: return
        saveTheme(copy, state.customThemes + copy, "PALETTE COPY CREATED")
    }

    fun duplicatePalette() {
        val state = _uiState.value
        val copy = createThemeCopy(state, state.design.preset) ?: return
        saveTheme(copy, state.customThemes + copy, "PALETTE DUPLICATED")
    }

    fun resetPalette() {
        val state = _uiState.value
        val existing = state.customThemes.firstOrNull { it.id == state.design.preset }
        if (existing == null) {
            setPreset(LynPalettes.PACK)
            _uiState.update { it.copy(message = "PALETTE RESET") }
            return
        }
        val basePalette = ThemeProfiles.paletteFor(
            existing.basePreset,
            state.packPalette,
            state.customThemes,
            systemDark(),
        )
        // Reset colors to the base palette but keep the chosen design style.
        val reset = ThemeProfiles.fromPalette(
            id = existing.id,
            name = existing.name,
            basePreset = existing.basePreset,
            palette = basePalette,
            style = existing.style,
        )
        val next = state.customThemes.map { if (it.id == existing.id) reset else it }
        saveTheme(reset, next, "PALETTE RESET")
    }

    private fun updateEditableTheme(message: String, transform: (CustomTheme) -> CustomTheme) {
        val state = _uiState.value
        val existing = state.customThemes.firstOrNull { it.id == state.design.preset }
        if (existing != null) {
            val updated = transform(existing)
            val next = state.customThemes.map { if (it.id == existing.id) updated else it }
            saveTheme(updated, next, message)
            return
        }
        val copy = createThemeCopy(state, state.design.preset) ?: return
        val updated = transform(copy)
        saveTheme(updated, state.customThemes + updated, message)
    }

    private fun saveTheme(theme: CustomTheme, themes: List<CustomTheme>, message: String) {
        prefs.edit()
            .putString(KEY_THEMES, ThemeProfiles.encode(themes).toString())
            .putString(KEY_PRESET, theme.id)
            .apply()
        _uiState.update { it.copy(theme = it.theme.copy(customThemes = themes)) }
        publish(
            packs,
            _uiState.value.design.copy(preset = theme.id),
            message = message,
            customThemes = themes,
        )
    }

    fun setThemeMode(mode: String) {
        updateEditableTheme("THEME MODE: ${ThemeModes.label(mode)}") {
            it.copy(mode = ThemeModes.clean(mode))
        }
    }

    fun setThemeTone(tone: String) {
        updateEditableTheme("THEME TONE: ${ThemeTones.label(tone)}") {
            it.copy(tone = ThemeTones.clean(tone))
        }
    }

    /** Sets the overall design style of the active theme: glass, neo, flat or outline. */
    fun setThemeStyle(style: String) {
        updateEditableTheme("THEME STYLE: ${ThemeStyles.label(style)}") {
            it.copy(style = ThemeStyles.clean(style))
        }
    }

    fun setThemeSaturation(value: Float) {
        updateEditableTheme("THEME SATURATION") {
            it.copy(saturation = value.coerceIn(0f, 1f))
        }
    }

    fun setThemeColor(role: String, color: Color) {
        val cleanRole = ThemeColorRole.clean(role)
        updateEditableTheme("THEME COLOR: ${ThemeColorRole.label(cleanRole)}") { theme ->
            when (cleanRole) {
                ThemeColorRole.SECONDARY -> theme.copy(secondary = color)
                ThemeColorRole.ACCENT -> theme.copy(accent = color)
                else -> theme.copy(primary = color)
            }
        }
    }

    fun applyThemeCombo(combo: ThemeCombo) {
        updateEditableTheme("THEME COMBO: ${combo.label}") {
            it.copy(primary = combo.primary, secondary = combo.secondary, accent = combo.accent)
        }
    }

    fun setWallpaperStyle(style: String) {
        val clean = WallpaperStyles.clean(style)
        prefs.edit().putString(KEY_WALL_STYLE, clean).apply()
        publish(packs, _uiState.value.design.copy(wallpaperStyle = clean), message = "WALLPAPER: ${clean.uppercase()}")
    }

    fun setWallpaperStrength(value: Float) {
        val clean = ValueClamp.wallpaperStrength(value)
        prefs.edit().putFloat(KEY_WALL_STRENGTH, clean).apply()
        publish(packs, _uiState.value.design.copy(wallpaperStrength = clean))
    }

    /** Turns the wallpaper blur off (crisp wallpaper) without changing panel glass blur. */
    fun setWallpaperBlur(on: Boolean) {
        prefs.edit().putBoolean(KEY_WALLPAPER_BLUR, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(wallpaperBlur = on),
            message = if (on) "WALLPAPER BLUR: ON" else "WALLPAPER BLUR: OFF · CRISP WALLPAPER",
        )
    }

    fun setIconShape(shape: String) {
        val clean = IconShapes.clean(shape)
        prefs.edit().putString(KEY_ICON_SHAPE, clean).apply()
        publish(packs, _uiState.value.design.copy(iconShape = clean), message = "ICON SHAPE: ${clean.uppercase()}")
    }

    /** Saves the effect dial step. Battery saver and heat can still lower it at runtime. */
    fun setEffectPreset(id: String) {
        val clean = EffectPresets.clean(id)
        prefs.edit().putString(KEY_EFFECTS, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(effectPreset = clean),
            message = "EFFECTS: ${EffectPresets.label(clean)}",
        )
    }

    /** Saves the override flag. When on, the chosen step runs even with battery saver or heat. */
    fun setEffectForce(on: Boolean) {
        prefs.edit().putBoolean(KEY_EFFECT_FORCE, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(effectForce = on),
            message = if (on) "FORCE EFFECTS: ON" else "FORCE EFFECTS: OFF",
        )
    }

    /** Saves super performance mode. Turning it on frees cached images to lower memory use. */
    fun setSuperPerformance(on: Boolean) {
        prefs.edit().putBoolean(KEY_SUPER_PERFORMANCE, on).apply()
        if (on) {
            clearAppIconCaches()
            LynWallpaper.clearBlurCache()
        }
        publish(
            packs,
            _uiState.value.design.copy(superPerformance = on),
            message = if (on) "SUPER PERFORMANCE: ON" else "SUPER PERFORMANCE: OFF",
        )
    }

    fun setPageTransitionEffect(id: String) {
        val clean = PageTransitions.cleanEffect(id)
        prefs.edit().putString(KEY_PAGE_TRANSITION_EFFECT, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(pageTransitionEffect = clean),
            message = "PAGE TRANSITION: ${PageTransitions.label(clean)}",
        )
    }

    fun setPageTransitionQuality(id: String) {
        val clean = PageTransitions.cleanQuality(id)
        prefs.edit().putString(KEY_PAGE_TRANSITION_QUALITY, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(pageTransitionQuality = clean),
            message = "PAGE TRANSITION QUALITY: ${PageTransitions.qualityLabel(clean)}",
        )
    }

    fun setPageTransitionSpeed(ms: Float) {
        val clean = PageTransitions.cleanSpeed(ms)
        prefs.edit().putFloat(KEY_PAGE_TRANSITION_SPEED, clean).apply()
        _uiState.update {
            it.copy(
                theme = it.theme.copy(design = it.design.copy(pageTransitionSpeedMs = clean)),
                message = "PAGE TRANSITION SPEED: ${clean.roundToInt()} MS",
            )
        }
    }

    fun setPromptFamily(id: String) {
        val clean = ControllerPromptFamilies.clean(id)
        prefs.edit().putString(KEY_PROMPT_FAMILY, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(promptFamily = clean),
            message = "PROMPT FAMILY: ${ControllerPromptFamilies.label(clean)}",
        )
    }

    fun setPromptStyle(id: String) {
        val clean = ControllerPromptStyles.clean(id)
        prefs.edit().putString(KEY_PROMPT_STYLE, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(promptStyle = clean),
            message = "PROMPT STYLE: ${ControllerPromptStyles.label(clean)}",
        )
    }

    fun setAppIndexLayout(id: String) {
        val clean = AppIndexLayouts.clean(id)
        prefs.edit().putString(KEY_APP_INDEX_LAYOUT, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(appIndexLayout = clean),
            message = "APP INDEX: ${AppIndexLayouts.label(clean)}",
        )
    }

    fun setAppIndexShowIcons(show: Boolean) {
        prefs.edit().putBoolean(KEY_APP_INDEX_ICONS, show).apply()
        publish(
            packs,
            _uiState.value.design.copy(appIndexShowIcons = show),
            message = if (show) "APP INDEX: ICONS ON" else "APP INDEX: TITLES ONLY",
        )
    }

    fun setGridColumns(columns: Int) {
        val clean = GridColumns.clean(columns)
        prefs.edit().putString(KEY_GRID_COLUMNS, clean.toString()).apply()
        publish(
            packs,
            _uiState.value.design.copy(gridColumns = clean),
            message = "GRID COLUMNS: $clean",
        )
    }

    /** Turns the optional glass icon tiles on or off. Off by default. */
    fun setGlassIcons(on: Boolean) {
        prefs.edit().putBoolean(KEY_GLASS_ICONS, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(glassIcons = on),
            message = if (on) "GLASS ICONS: ON" else "GLASS ICONS: OFF",
        )
    }

    fun setGlassIconLayer(id: String) {
        val clean = GlassIconLayers.clean(id)
        prefs.edit().putString(KEY_GLASS_LAYER, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(glassIconLayer = clean),
            message = "GLASS ICON LAYER: ${GlassIconLayers.label(clean)}",
        )
    }

    fun setGlassIconColor(id: String) {
        val clean = GlassIconColors.clean(id)
        prefs.edit().putString(KEY_GLASS_COLOR, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(glassIconColor = clean),
            message = "GLASS ICON COLOR: ${GlassIconColors.label(clean)}",
        )
    }

    fun setGlassIconOverride(key: String, mode: String) {
        if (key.isBlank()) return
        val clean = GlassIconOverrides.clean(mode)
        val next = _uiState.value.design.glassIconOverrides.toMutableMap()
        if (clean == GlassIconOverrides.DEFAULT) next.remove(key) else next[key] = clean
        val saved = next.toMap()
        prefs.edit().putString(KEY_GLASS_OVERRIDES, glassOverridesToJson(saved).toString()).apply()
        publish(
            packs,
            _uiState.value.design.copy(glassIconOverrides = saved),
            message = "GLASS ICON OVERRIDE: ${GlassIconOverrides.label(clean)}",
        )
    }

    private fun setCleanFlag(
        key: String,
        hide: Boolean,
        label: String,
        transform: (LynDesign) -> LynDesign,
    ) {
        prefs.edit().putBoolean(key, hide).apply()
        publish(
            packs,
            transform(_uiState.value.design),
            message = "CLEANER SCREEN: $label ${if (hide) "HIDDEN" else "SHOWN"}",
        )
    }

    fun setHideTitles(hide: Boolean) =
        setCleanFlag(KEY_CLEAN_TITLES, hide, "TITLES") { it.copy(hideTitles = hide) }

    fun setHideSubtitles(hide: Boolean) =
        setCleanFlag(KEY_CLEAN_SUBTITLES, hide, "SUBTITLES") { it.copy(hideSubtitles = hide) }

    fun setHideControllerHelp(hide: Boolean) =
        setCleanFlag(KEY_CLEAN_HELP, hide, "HELP BAR") { it.copy(hideControllerHelp = hide) }

    fun setHideStatusLabels(hide: Boolean) =
        setCleanFlag(KEY_CLEAN_STATUS, hide, "STATUS LABELS") { it.copy(hideStatusLabels = hide) }

    fun setHideAppNames(hide: Boolean) =
        setCleanFlag(KEY_CLEAN_APP_NAMES, hide, "APP NAMES") { it.copy(hideAppNames = hide) }

    fun setTextScale(value: Float) {
        val clean = ValueClamp.textScale(value)
        prefs.edit().putFloat(KEY_TEXT_SCALE, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(textScale = clean),
            message = "TEXT SCALE: ${(clean * 100).roundToInt()}%",
        )
    }

    fun setFocusRingColor(id: String) {
        val clean = FocusRingColors.clean(id)
        prefs.edit().putString(KEY_FOCUS_COLOR, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(focusRingColor = clean),
            message = "FOCUS RING COLOR: ${FocusRingColors.label(clean)}",
        )
    }

    fun setFocusRingWidth(value: Float) {
        val clean = ValueClamp.focusRingWidth(value)
        prefs.edit().putFloat(KEY_FOCUS_WIDTH, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(focusRingWidthDp = clean),
            message = "FOCUS RING WIDTH: ${(clean * 10).roundToInt() / 10f} DP",
        )
    }

    fun setCardRadius(value: Float) {
        val clean = ValueClamp.cardRadius(value)
        prefs.edit().putFloat(KEY_GEO_RADIUS, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(cardRadiusDp = clean))) }
    }

    fun setGridGap(value: Float) {
        val clean = ValueClamp.gridGap(value)
        prefs.edit().putFloat(KEY_GEO_GAP, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(gridGapDp = clean))) }
    }

    fun setGlassOpacity(value: Float) {
        val clean = ValueClamp.glassOpacity(value)
        prefs.edit().putFloat(KEY_GEO_GLASS, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(glassOpacity = clean))) }
    }

    fun setGlassBlur(value: Float) {
        val clean = ValueClamp.glassBlur(value)
        prefs.edit().putFloat(KEY_GEO_BLUR, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(glassBlur = clean))) }
    }

    fun setGlassTint(value: Float) {
        val clean = ValueClamp.glassTint(value)
        prefs.edit().putFloat(KEY_GEO_TINT, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(glassTint = clean))) }
    }

    fun setMainCardOpacity(value: Float) {
        val clean = ValueClamp.mainCardOpacity(value)
        prefs.edit().putFloat(KEY_GEO_MAIN_OPACITY, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(mainCardOpacity = clean))) }
    }

    fun setMainCardBlur(value: Float) {
        val clean = ValueClamp.mainCardBlur(value)
        prefs.edit().putFloat(KEY_GEO_MAIN_BLUR, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(mainCardBlur = clean))) }
    }

    // ---- GAME rules ----

    fun setGameDeck(id: String) {
        val clean = GameRules.cleanDeck(id)
        prefs.edit().putString(KEY_GAME_DECK, clean).apply()
        publish(
            packs,
            _uiState.value.design.copy(gameDeck = clean),
            message = "GAME DECK START: ${GameRules.label(clean)}",
        )
    }

    fun setGameFavoritesFirst(on: Boolean) {
        prefs.edit().putBoolean(KEY_GAME_FAV_FIRST, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(gameFavoritesFirst = on),
            message = if (on) "GAME FAVORITES FIRST: ON" else "GAME FAVORITES FIRST: OFF",
        )
    }

    fun setGameShowAdd(on: Boolean) {
        prefs.edit().putBoolean(KEY_GAME_SHOW_ADD, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(gameShowAdd = on),
            message = if (on) "ADD MORE GAMES TILE: ON" else "ADD MORE GAMES TILE: OFF",
        )
    }

    /** Shows or hides the large glass window card around each screen. */
    fun setBackgroundCard(on: Boolean) {
        prefs.edit().putBoolean(KEY_WINDOW_CARD, on).apply()
        publish(
            packs,
            _uiState.value.design.copy(backgroundCard = on),
            message = if (on) "BACKGROUND CARD: ON" else "BACKGROUND CARD: OFF",
        )
    }

    fun setBorderWidth(value: Float) {
        val clean = ValueClamp.borderWidth(value)
        prefs.edit().putFloat(KEY_GEO_BORDER, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(borderWidthDp = clean))) }
    }

    fun setShadowScale(value: Float) {
        val clean = ValueClamp.shadowScale(value)
        prefs.edit().putFloat(KEY_GEO_SHADOW, clean).apply()
        _uiState.update { it.copy(theme = it.theme.copy(geometry = it.geometry.copy(shadowScale = clean))) }
    }

    /** Sets the tablet dock mode. Mirrors geometry.dockMode from the theme pack until changed here. */
    fun setDockMode(mode: String) {
        val clean = when (mode) {
            LynGeometry.DOCK_BOTTOM_SPLIT -> LynGeometry.DOCK_BOTTOM_SPLIT
            else -> LynGeometry.DOCK_RAIL_LEFT
        }
        prefs.edit().putString(KEY_GEO_DOCK, clean).apply()
        _uiState.update {
            it.copy(
                theme = it.theme.copy(geometry = it.geometry.copy(dockMode = clean)),
                message = if (clean == LynGeometry.DOCK_BOTTOM_SPLIT) {
                    "TABLET DOCK: BOTTOM SPLIT"
                } else {
                    "TABLET DOCK: LEFT RAIL"
                },
            )
        }
    }

    // ---- dock layout ----

    /** Tab ids in the user dock order, with hidden tabs kept in place. */
    private fun currentDockTabs(): List<String> =
        DockPin.orderedTabs(_uiState.value.dockPins, _uiState.value.dockOrder)

    /** Moves one dock button by [delta] places. Returns true when the order changed. */
    fun moveDockTab(tabId: String, delta: Int): Boolean {
        val state = _uiState.value
        val tabs = currentDockTabs().toMutableList()
        val from = tabs.indexOf(tabId)
        if (from < 0) return false
        val to = (from + delta).coerceIn(0, tabs.lastIndex)
        if (to == from) return false
        val item = tabs.removeAt(from)
        tabs.add(to, item)
        prefs.edit().putString(KEY_DOCK_ORDER, tabs.joinToString(",")).apply()
        _uiState.update { it.copy(dock = it.dock.copy(order = tabs), message = "DOCK ORDER SAVED") }
        return true
    }

    /** Shows or hides one dock button. At least one button always stays shown. */
    fun setDockTabVisible(tabId: String, visible: Boolean) {
        val state = _uiState.value
        if (tabId !in DockPin.TAB_IDS) return
        val next = state.dockHidden.toMutableSet()
        if (visible) {
            next.remove(tabId)
        } else {
            val shown = DockPin.arrange(state.dockPins, state.dockOrder, state.dockHidden)
            if (shown.size <= 1) {
                _uiState.update { it.copy(message = "KEEP ONE DOCK BUTTON") }
                return
            }
            next.add(tabId)
        }
        val clean = DockSettings.cleanHidden(next)
        prefs.edit().putString(KEY_DOCK_HIDDEN, clean.joinToString(",")).apply()
        _uiState.update {
            it.copy(
                dock = it.dock.copy(hidden = clean),
                message = "${TabThemes.label(tabId)} DOCK BUTTON: ${if (visible) "SHOWN" else "HIDDEN"}",
            )
        }
    }

    fun setDockIconSize(dp: Float) {
        val clean = DockSettings.cleanIcon(dp)
        prefs.edit().putFloat(KEY_DOCK_ICON, clean).apply()
        _uiState.update {
            it.copy(dock = it.dock.copy(iconDp = clean), message = "DOCK ICON SIZE: ${clean.roundToInt()} DP")
        }
    }

    /** Restores the pack dock: pack order, all tabs shown and the default icon size. */
    fun resetDock() {
        prefs.edit()
            .remove(KEY_DOCK_ORDER)
            .remove(KEY_DOCK_HIDDEN)
            .remove(KEY_DOCK_ICON)
            .apply()
        _uiState.update {
            it.copy(
                dock = it.dock.copy(order = emptyList(), hidden = emptySet(), iconDp = DockSettings.DEFAULT_ICON_DP),
                message = "DOCK RESET",
            )
        }
    }

    private fun readDockOrder(): List<String> =
        prefs.getString(KEY_DOCK_ORDER, null)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun readDockHidden(): Set<String> =
        prefs.getString(KEY_DOCK_HIDDEN, null)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

    // ---- desktop mode ----

    /** Turns Desktop Mode on or off and remembers the choice across restarts. */
    fun setDesktopEnabled(on: Boolean, message: String? = null) {
        val current = _uiState.value.desktop
        if (current.enabled == on) {
            if (message != null) _uiState.update { it.copy(message = message) }
            return
        }
        prefs.edit().putBoolean(KEY_DESKTOP_ON, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(enabled = on),
                message = message ?: if (on) "DESKTOP MODE: ON" else "DESKTOP MODE: OFF",
            )
        }
    }

    /** Switches between the desktop layout and the normal launcher. */
    fun toggleDesktopMode() {
        setDesktopEnabled(!_uiState.value.desktop.enabled)
    }

    /** Saves the desktop dock pins, in order. Null puts the default pins back. */
    fun saveDesktopDock(keys: List<String>?) {
        val clean = keys?.let { DesktopSettings.cleanKeyList(it, DesktopSettings.MAX_DOCK) }
        prefs.edit().apply {
            if (clean == null) {
                remove(KEY_DESKTOP_DOCK)
            } else {
                putString(KEY_DESKTOP_DOCK, DesktopSettings.encodeKeyList(clean))
            }
        }.apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(dockPins = clean)) }
    }

    /** Saves dock folders, validated: valid anchors, unique apps and no empty folders. */
    fun saveDesktopDockFolders(folders: List<DockFolder>) {
        val clean = DesktopSettings.cleanDockFolders(folders)
        prefs.edit().apply {
            if (clean.isEmpty()) {
                remove(KEY_DESKTOP_DOCK_FOLDERS)
            } else {
                putString(KEY_DESKTOP_DOCK_FOLDERS, DesktopSettings.encodeDockFolders(clean))
            }
        }.apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(dockFolders = clean)) }
    }

    /** Saves the desktop recent apps, newest first. */
    fun saveDesktopRecents(keys: List<String>) {
        val clean = DesktopSettings.cleanKeyList(keys, DesktopSettings.MAX_DOCK)
        prefs.edit().putString(KEY_DESKTOP_RECENTS, DesktopSettings.encodeKeyList(clean)).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(recents = clean)) }
    }

    /** Package names hidden from Usage access recents after a clear or a remove. */
    private fun hiddenUsagePackages(): List<String> =
        prefs.getString(KEY_DESKTOP_HIDDEN_USAGE, null)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?: emptyList()

    /**
     * Clears the desktop recent apps shown in the dock and the pile. Usage access recents are
     * cleared too: apps last used before now stay hidden until they are used again.
     */
    fun clearDesktopRecents() {
        val now = System.currentTimeMillis()
        saveDesktopRecents(emptyList())
        prefs.edit()
            .putLong(KEY_DESKTOP_USAGE_CLEARED_AT, now)
            .remove(KEY_DESKTOP_HIDDEN_USAGE)
            .remove(KEY_DESKTOP_USAGE_HIDDEN_AT)
            .apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(usageRecentPackages = emptyList()),
                message = "RECENT APPS CLEARED",
            )
        }
    }

    /**
     * Removes one recent app from the dock and pile. A Usage access recent stays hidden until
     * that app is used again. Returns false when the app is not in the recents.
     */
    fun removeDesktopRecent(key: String): Boolean {
        val clean = DesktopSettings.cleanAppKey(key)
        if (clean == null) {
            _uiState.update { it.copy(message = "NO RECENT APPS") }
            return false
        }
        val current = _uiState.value.desktop
        val hadLauncher = clean in current.recents
        val pkg = AppOverrides.keyPackage(clean)
        val hiddenNow = hiddenUsagePackages()
        val hadUsage = current.usageRecents && pkg.isNotBlank() && pkg in current.usageRecentPackages
        val hideUsage = current.usageRecents && pkg.isNotBlank() && pkg !in hiddenNow && (hadUsage || hadLauncher)
        if (!hadLauncher && !hadUsage && !hideUsage) {
            _uiState.update { it.copy(message = "NO RECENT APPS") }
            return false
        }
        val nextRecents = if (hadLauncher) current.recents.filterNot { it == clean } else current.recents
        if (hadLauncher) {
            prefs.edit().putString(KEY_DESKTOP_RECENTS, DesktopSettings.encodeKeyList(nextRecents)).apply()
        }
        if (hideUsage) {
            val nextHidden = (hiddenNow + pkg).distinct().take(64)
            prefs.edit()
                .putString(KEY_DESKTOP_HIDDEN_USAGE, nextHidden.joinToString(","))
                .putLong(KEY_DESKTOP_USAGE_HIDDEN_AT, System.currentTimeMillis())
                .apply()
        }
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(
                    recents = nextRecents,
                    usageRecentPackages = if (hideUsage) {
                        it.desktop.usageRecentPackages.filterNot { p -> p == pkg }
                    } else {
                        it.desktop.usageRecentPackages
                    },
                ),
                message = "ONE RECENT APP REMOVED",
            )
        }
        return true
    }

    /** Removes the oldest launcher recent app. Returns false when there is none. */
    fun removeOldestDesktopRecent(): Boolean {
        val current = _uiState.value.desktop.recents
        if (current.isEmpty()) {
            _uiState.update { it.copy(message = "NO RECENT APPS") }
            return false
        }
        saveDesktopRecents(current.dropLast(1))
        _uiState.update { it.copy(message = "ONE RECENT APP REMOVED") }
        return true
    }

    /** Puts a launched app at the front of the desktop recent list. */
    fun recordRecentApp(packageName: String, activityName: String) {
        val key = DesktopSettings.cleanAppKey(AppOverrides.key(packageName, activityName)) ?: return
        val pkg = AppOverrides.keyPackage(key)
        val hidden = hiddenUsagePackages()
        if (pkg in hidden) {
            val rest = hidden.filterNot { it == pkg }
            prefs.edit().apply {
                if (rest.isEmpty()) {
                    remove(KEY_DESKTOP_HIDDEN_USAGE)
                } else {
                    putString(KEY_DESKTOP_HIDDEN_USAGE, rest.joinToString(","))
                }
            }.apply()
        }
        val current = _uiState.value.desktop.recents
        if (current.firstOrNull() == key) return
        saveDesktopRecents(listOf(key) + current.filterNot { it == key })
    }

    /** Saves the desktop grid cells, validated and clamped. Null puts the default grid back. */
    fun saveDesktopGrid(items: List<DesktopItem>?) {
        val clean = items?.let { DesktopSettings.cleanGrid(it) }
        prefs.edit().apply {
            if (clean == null) {
                remove(KEY_DESKTOP_GRID)
            } else {
                putString(KEY_DESKTOP_GRID, DesktopSettings.encodeGrid(clean))
            }
        }.apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(grid = clean)) }
    }

    /** Saves desktop windows, validated and clamped. Bad panels and bounds fall back safely. */
    fun saveDesktopWindows(windows: List<DesktopWindow>) {
        val clean = DesktopWindows.clean(windows)
        prefs.edit().putString(KEY_DESKTOP_WINDOWS, DesktopWindows.encode(clean)).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(windows = clean)) }
    }

    /** Saves desktop widgets, validated and clamped. Bad types and bounds are dropped or clamped. */
    fun saveDesktopWidgets(widgets: List<DesktopWidget>) {
        val clean = DesktopWidgets.clean(widgets)
        val keptIds = clean.mapTo(HashSet()) { it.id }
        clearCyberWidgetStyles(_uiState.value.desktop.widgets.map { it.id }.filterNot { it in keptIds })
        prefs.edit().apply {
            if (clean.isEmpty()) {
                remove(KEY_DESKTOP_WIDGETS)
            } else {
                putString(KEY_DESKTOP_WIDGETS, DesktopWidgets.encode(clean))
            }
        }.apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(widgets = clean)) }
        syncCyberAlarms()
    }

    /** Removes every desktop widget. */
    fun clearDesktopWidgets() {
        clearCyberWidgetStyles(_uiState.value.desktop.widgets.map { it.id })
        prefs.edit().remove(KEY_DESKTOP_WIDGETS).apply()
        _uiState.update {
            it.copy(desktop = it.desktop.copy(widgets = emptyList()), message = "DESKTOP WIDGETS REMOVED")
        }
        syncCyberAlarms()
    }

    /**
     * Arms the system alarm plan for every on Cyber alarm widget, on the desktop and on HOME
     * pages. HOME keys use the layout variant so they never clash with desktop widget ids.
     */
    private fun syncCyberAlarms() {
        val state = _uiState.value
        val homeAlarms = state.homePages.flatMap { (layoutVariant, pages) ->
            pages.flatMap { page ->
                page.cards.mapNotNull { card ->
                    if (card.type != CyberWidgets.CG_ALARM) return@mapNotNull null
                    DesktopWidget(
                        id = CyberWidgets.homeKey(layoutVariant, card.id),
                        type = card.type,
                        x = 0f,
                        y = 0f,
                        w = 1f,
                        h = 1f,
                        alarm = card.alarm,
                        alarmOn = card.alarmOn,
                    )
                }
            }
        }
        CyberAlarmScheduler.sync(appContext, state.desktop.widgets + homeAlarms)
    }

    /** Turns on freeform launch bounds for other apps. Needs Android 11+ and freeform support. */
    fun setDesktopFreeformBounds(on: Boolean) {
        val allowed = on && DesktopExtras.canSetLaunchBounds(appContext)
        if (on && !allowed) {
            _uiState.update { it.copy(message = "FREEFORM WINDOWS NOT AVAILABLE") }
            return
        }
        prefs.edit().putBoolean(KEY_DESKTOP_FREEFORM, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(freeformBounds = allowed),
                message = if (allowed) "OPEN APPS IN WINDOWS: ON" else "OPEN APPS IN WINDOWS: OFF",
            )
        }
    }

    /** Turns the optional dock over other apps on or off. Starts only with the overlay permission. */
    fun setDesktopOverlayDock(on: Boolean) {
        if (on && !DesktopExtras.overlayGranted(appContext)) {
            prefs.edit().putBoolean(KEY_DESKTOP_OVERLAY, false).apply()
            DesktopDockService.stop(appContext)
            _uiState.update {
                it.copy(
                    desktop = it.desktop.copy(overlayDock = false),
                    message = "OVERLAY PERMISSION NOT GRANTED",
                )
            }
            return
        }
        prefs.edit().putBoolean(KEY_DESKTOP_OVERLAY, on).apply()
        if (on) DesktopDockService.start(appContext) else DesktopDockService.stop(appContext)
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(overlayDock = on),
                message = if (on) "DOCK OVER OTHER APPS: ON" else "DOCK OVER OTHER APPS: OFF",
            )
        }
    }

    /**
     * Turns the optional app finder popup card on or off. No permission is needed.
     * Switching clears the saved desktop grid: on starts empty with apps in the card,
     * off restores the default full desktop grid, so no app is left hidden.
     */
    fun setDesktopFinder(on: Boolean) {
        val current = _uiState.value.desktop
        if (current.finder == on) return
        prefs.edit()
            .putBoolean(KEY_DESKTOP_FINDER, on)
            .remove(KEY_DESKTOP_GRID)
            .apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(finder = on, grid = null),
                message = if (on) "APP FINDER CARD: ON" else "APP FINDER CARD: OFF",
            )
        }
    }

    // ---- Cyber Glass add-on ----

    /** Saves the Cyber Glass add-on settings, cleaned and clamped. Both toggles are off by default. */
    fun setCyberGlass(settings: CyberGlassSettings) {
        val clean = CyberGlassSettings.clean(settings)
        prefs.edit().apply {
            if (clean == CyberGlassSettings.DEFAULT) {
                remove(KEY_CYBER_GLASS)
            } else {
                putString(KEY_CYBER_GLASS, CyberGlassSettings.encode(clean))
            }
        }.apply()
        _uiState.update { it.copy(cyberGlass = clean) }
    }

    /** Clears per-widget Cyber style entries for removed desktop widgets or HOME cards. */
    private fun clearCyberWidgetStyles(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val current = _uiState.value.cyberGlass
        val kept = current.widgetStyles.filterKeys { it !in keys }
        if (kept.size == current.widgetStyles.size) return
        setCyberGlass(current.copy(widgetStyles = kept))
    }

    /** Sets the Dex theme id, or FOLLOW to follow the active launcher theme. Bad ids fall back to FOLLOW. */
    fun setDesktopTheme(id: String) {
        val clean = DesktopTheme.clean(id, _uiState.value.customThemes)
        prefs.edit().apply {
            if (clean == DesktopTheme.FOLLOW) {
                remove(KEY_DESKTOP_THEME)
            } else {
                putString(KEY_DESKTOP_THEME, clean)
            }
        }.apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(theme = clean),
                message = if (clean == DesktopTheme.FOLLOW) "DEX THEME: FOLLOW LAUNCHER" else "DEX THEME SET",
            )
        }
        // The dock over other apps follows the Dex theme. A start re-reads the theme and restyles it.
        if (_uiState.value.desktop.overlayDock) DesktopDockService.start(appContext)
    }

    /** Sets the dock recent-app pile style. Bad values fall back to FAN. */
    fun setDesktopPileStyle(style: String) {
        val clean = RecentPileStyles.clean(style)
        prefs.edit().putString(KEY_DESKTOP_PILE_STYLE, clean).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(pileStyle = clean),
                message = "RECENT PILE STYLE: ${RecentPileStyles.label(clean)}",
            )
        }
    }

    /** Turns the dock recent-app pile pop-out animation on or off. */
    fun setDesktopPileAnimation(on: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_PILE_ANIMATION, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(pileAnimation = on),
                message = if (on) "RECENT PILE ANIMATION: ON" else "RECENT PILE ANIMATION: OFF",
            )
        }
    }

    /** Sets how many recent apps show straight in the dock, clamped from 1 to 5. */
    fun setDesktopRecentCount(count: Int) {
        val clean = DesktopSettings.cleanRecentCount(count)
        prefs.edit().putInt(KEY_DESKTOP_RECENT_COUNT, clean).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(recentCount = clean),
                message = "DOCK RECENT ICONS: $clean",
            )
        }
    }

    /** Sets desktop grid density: AUTO or 4 to 8 columns. Widgets snap to the same grid. */
    fun setDesktopGridColumns(columns: Int) {
        val clean = DesktopSettings.cleanGridColumns(columns)
        prefs.edit().apply {
            if (clean == DesktopSettings.AUTO_GRID_COLUMNS) {
                remove(KEY_DESKTOP_GRID_COLUMNS)
            } else {
                putInt(KEY_DESKTOP_GRID_COLUMNS, clean)
            }
        }.apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(gridColumns = clean),
                message = if (clean == DesktopSettings.AUTO_GRID_COLUMNS) {
                    "DESKTOP GRID: AUTO"
                } else {
                    "DESKTOP GRID: $clean COLUMNS"
                },
            )
        }
    }

    /** Locks the desktop layout: blocks icon drags and widget moves until it is unlocked. */
    fun setDesktopLayoutLock(on: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_LAYOUT_LOCK, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(layoutLocked = on),
                message = if (on) "DESKTOP LAYOUT LOCKED" else "DESKTOP LAYOUT UNLOCKED",
            )
        }
    }

    /** Shows or hides the recent apps and the pile in the dock. Apps are still recorded. */
    fun setDesktopShowRecents(on: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_SHOW_RECENTS, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(showRecents = on),
                message = if (on) "DOCK RECENTS: ON" else "DOCK RECENTS: OFF",
            )
        }
    }

    /** Shows or hides the native HOME and RECENTS shortcut buttons in the desktop dock. */
    fun setDesktopNavButtons(on: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_NAV_BUTTONS, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(navButtons = on),
                message = if (on) "NAV BUTTONS: ON" else "NAV BUTTONS: OFF",
            )
        }
    }

    /** Turns the dock bar border on or off, like the WIDGET LOOK border control. */
    fun setDesktopDockBorder(on: Boolean) {
        prefs.edit().putBoolean(KEY_DESKTOP_DOCK_BORDER, on).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockBorderEnabled = on),
                message = if (on) "DOCK BORDER: ON" else "DOCK BORDER: OFF",
            )
        }
    }

    /** Sets the dock bar border opacity, clamped from 0.05 to 1. */
    fun setDesktopDockBorderOpacity(value: Float) {
        val clean = value.takeIf { it.isFinite() }?.coerceIn(0.05f, 1f) ?: 1f
        prefs.edit().putFloat(KEY_DESKTOP_DOCK_BORDER_OPACITY, clean).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockBorderOpacity = clean),
                message = "DOCK BORDER OPACITY: ${(clean * 100).toInt()}%",
            )
        }
    }

    /** Sets the dock bar base card opacity, clamped from 0 to 1. 0 keeps the dock clear. */
    fun setDesktopDockOpacity(value: Float) {
        val clean = value.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        prefs.edit()
            .putFloat(KEY_DESKTOP_DOCK_OPACITY, clean)
            .remove(KEY_DESKTOP_DOCK_BACKGROUND)
            .apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockBackgroundOpacity = clean),
                message = "DOCK CARD OPACITY: ${(clean * 100).toInt()}%",
            )
        }
        refreshOverlayDock()
    }

    /** Sets the dock bar base card tint for the hologram look. Only the base card changes. */
    fun setDesktopDockTint(tint: String) {
        val clean = WidgetTints.clean(tint)
        val current = _uiState.value.desktop
        // A tint needs a visible base card: raise opacity from 0 when a tint is picked.
        val opacity = if (clean != WidgetTints.NONE && current.dockBackgroundOpacity < 0.05f) {
            1f
        } else {
            current.dockBackgroundOpacity
        }
        val edit = prefs.edit().putString(KEY_DESKTOP_DOCK_TINT, clean)
        if (opacity != current.dockBackgroundOpacity) {
            edit.putFloat(KEY_DESKTOP_DOCK_OPACITY, opacity).remove(KEY_DESKTOP_DOCK_BACKGROUND)
        }
        edit.apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockTint = clean, dockBackgroundOpacity = opacity),
                message = "DOCK CARD TINT: ${WidgetTints.label(clean)}",
            )
        }
        refreshOverlayDock()
    }

    /** Sets the dock base card opacity and tint together, for the card look presets. */
    fun setDesktopDockLook(opacity: Float, tint: String) {
        val cleanOpacity = opacity.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val cleanTint = WidgetTints.clean(tint)
        prefs.edit()
            .putFloat(KEY_DESKTOP_DOCK_OPACITY, cleanOpacity)
            .putString(KEY_DESKTOP_DOCK_TINT, cleanTint)
            .remove(KEY_DESKTOP_DOCK_BACKGROUND)
            .apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockBackgroundOpacity = cleanOpacity, dockTint = cleanTint),
                message = "DOCK CARD LOOK: ${(cleanOpacity * 100).toInt()}% ${WidgetTints.label(cleanTint)}",
            )
        }
        refreshOverlayDock()
    }

    /** Sets the desktop dock icon scale, clamped from 0.7 to 1.4. 1 keeps the default size. */
    fun setDesktopDockIconScale(value: Float) {
        val clean = value.takeIf { it.isFinite() }?.coerceIn(0.7f, 1.4f) ?: 1f
        prefs.edit().putFloat(KEY_DESKTOP_DOCK_ICON_SCALE, clean).apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(dockIconScale = clean),
                message = "DOCK ICON SIZE: ${(clean * 100).toInt()}%",
            )
        }
    }

    /** Restarts the dock over other apps so it shows the current card opacity and tint. */
    private fun refreshOverlayDock() {
        if (_uiState.value.desktop.overlayDock) DesktopDockService.start(appContext)
    }

    /** Sets the Ctrl key for the finder card. Space stays with desktop search. Bad keys are refused. */
    fun setDesktopFinderKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR THE APP FINDER"
        if (keyCode == current.appsKey || keyCode == current.panelKey || keyCode == current.radialKey ||
            keyCode == current.clearRecentsKey || keyCode == current.clearOneRecentKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_FINDER_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(finderKey = keyCode)) }
        return "FINDER KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Sets the Ctrl key for the full APPS grid. Bad and duplicate keys are refused. */
    fun setDesktopAppsKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR THE APPS GRID"
        if (keyCode == current.finderKey || keyCode == current.panelKey || keyCode == current.radialKey ||
            keyCode == current.clearRecentsKey || keyCode == current.clearOneRecentKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_APPS_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(appsKey = keyCode)) }
        return "APPS KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Sets the Ctrl key for the LYN dock panel. Bad and duplicate keys are refused. */
    fun setDesktopPanelKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR THE LYN PANEL"
        if (keyCode == current.finderKey || keyCode == current.appsKey || keyCode == current.radialKey ||
            keyCode == current.clearRecentsKey || keyCode == current.clearOneRecentKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_PANEL_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(panelKey = keyCode)) }
        return "PANEL KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Sets the Ctrl key for the Cyber Glass radial menu. Bad and duplicate keys are refused. */
    fun setDesktopRadialKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR THE RADIAL MENU"
        if (keyCode == current.finderKey || keyCode == current.appsKey || keyCode == current.panelKey ||
            keyCode == current.clearRecentsKey || keyCode == current.clearOneRecentKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_RADIAL_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(radialKey = keyCode)) }
        return "RADIAL KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Sets the Ctrl key to clear every dock recent app. Bad and duplicate keys are refused. */
    fun setDesktopClearRecentsKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR CLEAR RECENTS"
        if (keyCode == current.finderKey || keyCode == current.appsKey || keyCode == current.panelKey ||
            keyCode == current.radialKey || keyCode == current.clearOneRecentKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_CLEAR_RECENTS_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(clearRecentsKey = keyCode)) }
        return "CLEAR RECENTS KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Sets the Ctrl key to clear the oldest dock recent app. Bad and duplicate keys are refused. */
    fun setDesktopClearOneRecentKey(keyCode: Int): String {
        val current = _uiState.value.desktop
        if (!isDesktopShortcutKey(keyCode)) return "KEY NOT ALLOWED FOR CLEAR ONE RECENT"
        if (keyCode == current.finderKey || keyCode == current.appsKey || keyCode == current.panelKey ||
            keyCode == current.radialKey || keyCode == current.clearRecentsKey
        ) {
            return "KEY ALREADY USED BY ANOTHER DESKTOP SHORTCUT"
        }
        prefs.edit().putInt(KEY_DESKTOP_CLEAR_ONE_RECENT_KEY, keyCode).apply()
        _uiState.update { it.copy(desktop = it.desktop.copy(clearOneRecentKey = keyCode)) }
        return "CLEAR ONE RECENT KEY: CTRL+${KeyNames.label(keyCode)}"
    }

    /** Reads the desktop shortcut keys, with defaults when saved values are bad or clash. */
    private fun readDesktopKeys(): DesktopShortcutKeys {
        val keys = cleanDesktopShortcutKeys(
            listOf(
                prefs.getInt(KEY_DESKTOP_FINDER_KEY, KeyEvent.KEYCODE_F),
                prefs.getInt(KEY_DESKTOP_APPS_KEY, KeyEvent.KEYCODE_E),
                prefs.getInt(KEY_DESKTOP_PANEL_KEY, KeyEvent.KEYCODE_L),
                prefs.getInt(KEY_DESKTOP_CLEAR_RECENTS_KEY, KeyEvent.KEYCODE_K),
                prefs.getInt(KEY_DESKTOP_CLEAR_ONE_RECENT_KEY, KeyEvent.KEYCODE_J),
                prefs.getInt(KEY_DESKTOP_RADIAL_KEY, KeyEvent.KEYCODE_R),
            ),
        )
        return DesktopShortcutKeys(keys[0], keys[1], keys[2], keys[3], keys[4], keys[5])
    }

    /**
     * Cleans the finder, APPS, panel, clear recents, clear one recent and radial Ctrl keys.
     * Bad or duplicate values fall back to unused keys, so every shortcut keeps its own key.
     */
    private fun cleanDesktopShortcutKeys(raw: List<Int>): List<Int> {
        val defaults = listOf(
            KeyEvent.KEYCODE_F,
            KeyEvent.KEYCODE_E,
            KeyEvent.KEYCODE_L,
            KeyEvent.KEYCODE_K,
            KeyEvent.KEYCODE_J,
            KeyEvent.KEYCODE_R,
        )
        val fallbacks = listOf(
            KeyEvent.KEYCODE_G, KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_H, KeyEvent.KEYCODE_M,
            KeyEvent.KEYCODE_N, KeyEvent.KEYCODE_O, KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_S,
            KeyEvent.KEYCODE_T, KeyEvent.KEYCODE_U, KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_W,
            KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_Y, KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_B,
            KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_I, KeyEvent.KEYCODE_A,
        )
        val used = HashSet<Int>()
        return raw.mapIndexed { index, code ->
            var pick = if (isDesktopShortcutKey(code)) code else defaults[index]
            if (!used.add(pick)) {
                pick = defaults[index]
                if (!used.add(pick)) {
                    val alt = fallbacks.firstOrNull { it !in used && isDesktopShortcutKey(it) }
                    if (alt != null) {
                        pick = alt
                        used.add(alt)
                    }
                }
            }
            pick
        }
    }

    /** A real key, not a system key, not Space (center search) and not a bare modifier. */
    private fun isDesktopShortcutKey(code: Int): Boolean {
        if (!ControlActions.isAssignable(code)) return false
        return when (code) {
            KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_CTRL_LEFT,
            KeyEvent.KEYCODE_CTRL_RIGHT,
            KeyEvent.KEYCODE_SHIFT_LEFT,
            KeyEvent.KEYCODE_SHIFT_RIGHT,
            KeyEvent.KEYCODE_ALT_LEFT,
            KeyEvent.KEYCODE_ALT_RIGHT,
            KeyEvent.KEYCODE_META_LEFT,
            KeyEvent.KEYCODE_META_RIGHT -> false
            else -> true
        }
    }

    /** Turns optional recent apps from Usage access on or off. Works only with usage access. */
    fun setDesktopUsageRecents(on: Boolean) {
        if (on && !DesktopExtras.usageGranted(appContext)) {
            prefs.edit().putBoolean(KEY_DESKTOP_USAGE, false).apply()
            _uiState.update {
                it.copy(
                    desktop = it.desktop.copy(usageRecents = false, usageRecentPackages = emptyList()),
                    message = "USAGE ACCESS NOT GRANTED",
                )
            }
            return
        }
        prefs.edit().apply {
            putBoolean(KEY_DESKTOP_USAGE, on)
            if (!on) {
                remove(KEY_DESKTOP_USAGE_CLEARED_AT)
                remove(KEY_DESKTOP_HIDDEN_USAGE)
                remove(KEY_DESKTOP_USAGE_HIDDEN_AT)
            }
        }.apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(
                    usageRecents = on,
                    usageRecentPackages = if (on) it.desktop.usageRecentPackages else emptyList(),
                ),
                message = if (on) "USAGE RECENTS: ON" else "USAGE RECENTS: OFF",
            )
        }
        if (on) refreshUsageRecents()
    }

    /** Reads recent apps off the main thread. No usage access means an empty list. */
    fun refreshUsageRecents() {
        if (!_uiState.value.desktop.usageRecents) return
        if (!DesktopExtras.usageGranted(appContext)) {
            _uiState.update { it.copy(desktop = it.desktop.copy(usageRecentPackages = emptyList())) }
            return
        }
        viewModelScope.launch {
            val clearedAt = prefs.getLong(KEY_DESKTOP_USAGE_CLEARED_AT, 0L)
            val hiddenAt = prefs.getLong(KEY_DESKTOP_USAGE_HIDDEN_AT, 0L)
            val hidden = hiddenUsagePackages()
            val entries = withContext(Dispatchers.IO) {
                DesktopExtras.usageRecentEntries(appContext, clearedAt)
            }
            val keptHidden = hidden.toMutableList()
            val packages = entries.filter { entry ->
                if (entry.first !in hidden) {
                    true
                } else if (entry.second > hiddenAt) {
                    keptHidden.remove(entry.first)
                    true
                } else {
                    false
                }
            }.map { it.first }
            if (keptHidden != hidden) {
                prefs.edit().apply {
                    if (keptHidden.isEmpty()) {
                        remove(KEY_DESKTOP_HIDDEN_USAGE)
                    } else {
                        putString(KEY_DESKTOP_HIDDEN_USAGE, keptHidden.joinToString(","))
                    }
                }.apply()
            }
            _uiState.update {
                it.copy(desktop = it.desktop.copy(usageRecentPackages = packages))
            }
        }
    }

    /**
     * Re-reads the optional desktop extras after the launcher returns to the foreground.
     * A removed permission or a dock closed from its own X turns the saved option off.
     */
    fun refreshDesktopExtras() {
        val savedFreeform = prefs.getBoolean(KEY_DESKTOP_FREEFORM, false)
        val freeformOn = savedFreeform && DesktopExtras.canSetLaunchBounds(appContext)
        val overlayPref = prefs.getBoolean(KEY_DESKTOP_OVERLAY, false)
        val usagePref = prefs.getBoolean(KEY_DESKTOP_USAGE, false)
        val overlayOn = overlayPref && DesktopExtras.overlayGranted(appContext)
        val usageOn = usagePref && DesktopExtras.usageGranted(appContext)
        val edits = prefs.edit()
        var dirty = false
        if (savedFreeform != freeformOn) {
            edits.putBoolean(KEY_DESKTOP_FREEFORM, freeformOn)
            dirty = true
        }
        if (overlayPref != overlayOn) {
            edits.putBoolean(KEY_DESKTOP_OVERLAY, overlayOn)
            dirty = true
        }
        if (usagePref != usageOn) {
            edits.putBoolean(KEY_DESKTOP_USAGE, usageOn)
            dirty = true
        }
        if (dirty) edits.apply()
        if (overlayOn) DesktopDockService.start(appContext) else DesktopDockService.stop(appContext)
        // Apps opened from the overlay dock were saved to the recent list while LYN was away.
        val savedRecents = DesktopSettings.decodeKeyList(
            prefs.getString(KEY_DESKTOP_RECENTS, null),
            DesktopSettings.MAX_DOCK,
        ) ?: emptyList()
        val current = _uiState.value.desktop
        if (current.freeformBounds != freeformOn || current.overlayDock != overlayOn ||
            current.usageRecents != usageOn || current.recents != savedRecents
        ) {
            _uiState.update {
                it.copy(
                    desktop = it.desktop.copy(
                        recents = savedRecents,
                        freeformBounds = freeformOn,
                        overlayDock = overlayOn,
                        usageRecents = usageOn,
                        usageRecentPackages = if (usageOn) it.desktop.usageRecentPackages else emptyList(),
                    ),
                )
            }
        }
        if (usageOn) refreshUsageRecents()
    }

    /** Puts the desktop dock, grid, recent apps and windows back to defaults. Desktop on or off stays. */
    fun resetDesktopLayout() {
        prefs.edit()
            .remove(KEY_DESKTOP_DOCK)
            .remove(KEY_DESKTOP_DOCK_FOLDERS)
            .remove(KEY_DESKTOP_RECENTS)
            .remove(KEY_DESKTOP_GRID)
            .remove(KEY_DESKTOP_GRID_COLUMNS)
            .remove(KEY_DESKTOP_LAYOUT_LOCK)
            .remove(KEY_DESKTOP_WINDOWS)
            .remove(KEY_DESKTOP_WIDGETS)
            .remove(KEY_DESKTOP_PILE_STYLE)
            .remove(KEY_DESKTOP_PILE_ANIMATION)
            .remove(KEY_DESKTOP_DOCK_BORDER)
            .remove(KEY_DESKTOP_DOCK_BORDER_OPACITY)
            .remove(KEY_DESKTOP_DOCK_BACKGROUND)
            .remove(KEY_DESKTOP_DOCK_OPACITY)
            .remove(KEY_DESKTOP_DOCK_TINT)
            .remove(KEY_DESKTOP_DOCK_ICON_SCALE)
            .remove(KEY_DESKTOP_USAGE_CLEARED_AT)
            .remove(KEY_DESKTOP_HIDDEN_USAGE)
            .remove(KEY_DESKTOP_USAGE_HIDDEN_AT)
            .remove(KEY_DESKTOP_RECENT_COUNT)
            .remove(KEY_DESKTOP_SHOW_RECENTS)
            .remove(KEY_DESKTOP_NAV_BUTTONS)
            .apply()
        _uiState.update {
            it.copy(
                desktop = it.desktop.copy(
                    dockPins = null,
                    dockFolders = emptyList(),
                    recents = emptyList(),
                    grid = null,
                    gridColumns = DesktopSettings.AUTO_GRID_COLUMNS,
                    layoutLocked = false,
                    windows = DesktopWindows.defaults(),
                    widgets = emptyList(),
                    pileStyle = RecentPileStyles.FAN,
                    pileAnimation = true,
                    recentCount = DesktopSettings.DEFAULT_DOCK_RECENT_ICONS,
                    showRecents = true,
                    navButtons = true,
                    dockBorderEnabled = true,
                    dockBorderOpacity = 1f,
                    dockBackgroundOpacity = 0f,
                    dockTint = WidgetTints.NONE,
                    dockIconScale = 1f,
                    usageRecentPackages = emptyList(),
                ),
                message = "DESKTOP LAYOUT RESET",
            )
        }
    }

    // ---- sound ----

    fun setVolume(value: Float) {
        val clamped = ValueClamp.volume(value)
        prefs.edit().putFloat(KEY_VOLUME, clamped).apply()
        feedback.setVolume(clamped)
        _controls.update { it.copy(soundVolume = clamped) }
    }

    fun setHaptics(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        feedback.setHaptics(enabled)
        _controls.update { it.copy(hapticsEnabled = enabled) }
    }

    /** Switches the interaction sounds to a built-in style and loads its sounds. */
    fun setSoundStyle(id: String) {
        val clean = SoundStyles.clean(id)
        prefs.edit().putString(KEY_SOUND_STYLE, clean).apply()
        feedback.applySoundPack(SoundStyles.withProfiles(packs.sound, clean), _controls.value.hapticsEnabled)
        _controls.update { it.copy(soundStyle = clean) }
        _uiState.update { it.copy(message = "SOUND STYLE: ${SoundStyles.label(clean)}") }
    }

    /** Applies the loaded pack with the chosen sound style. */
    private fun applySound(
        loaded: LoadedPacks,
        styleId: String = _controls.value.soundStyle,
        haptics: Boolean = _controls.value.hapticsEnabled,
    ) {
        feedback.applySoundPack(SoundStyles.withProfiles(loaded.sound, styleId), haptics)
    }

    // ---- MEDIA tab sound wave ----

    fun setMediaWaveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WAVE_ENABLED, enabled).apply()
        _controls.update { it.copy(mediaWaveEnabled = enabled) }
    }

    fun setMediaWaveStyle(style: String) {
        val clean = MediaWaves.cleanStyle(style)
        prefs.edit().putString(KEY_WAVE_STYLE, clean).apply()
        _controls.update { it.copy(mediaWaveStyle = clean) }
    }

    fun setMediaWaveColor(color: String) {
        val clean = MediaWaves.cleanColor(color)
        prefs.edit().putString(KEY_WAVE_COLOR, clean).apply()
        _controls.update { it.copy(mediaWaveColor = clean) }
    }

    fun setMediaWaveSpeed(speed: Float) {
        val clean = MediaWaves.cleanSpeed(speed)
        prefs.edit().putFloat(KEY_WAVE_SPEED, clean).apply()
        _controls.update { it.copy(mediaWaveSpeed = clean) }
    }

    fun setMediaWaveHeight(height: Float) {
        val clean = MediaWaves.cleanHeight(height)
        prefs.edit().putFloat(KEY_WAVE_HEIGHT, clean).apply()
        _controls.update { it.copy(mediaWaveHeight = clean) }
    }

    // ---- game mode intro ----

    fun setIntroEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_INTRO_ENABLED, on).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(enabled = on),
                message = if (on) "GAME INTRO: ON" else "GAME INTRO: OFF",
            )
        }
    }

    fun setIntroEffect(id: String) {
        val clean = GameIntroEffects.clean(id)
        prefs.edit().putString(KEY_INTRO_EFFECT, clean).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(effect = clean),
                message = "INTRO EFFECT: ${GameIntroEffects.label(clean)}",
            )
        }
    }

    fun setIntroColor(color: Color) {
        val hex = ThemeProfiles.hex(color)
        prefs.edit().putString(KEY_INTRO_COLOR, hex).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(color = color),
                message = "INTRO COLOR: $hex",
            )
        }
    }

    fun setIntroSpeed(value: Float) {
        val clean = ValueClamp.introSpeed(value)
        prefs.edit().putFloat(KEY_INTRO_SPEED, clean).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(speed = clean),
                message = "INTRO SPEED: ${(clean * 100).toInt()}%",
            )
        }
    }

    fun setIntroAngle(value: Float) {
        val clean = ValueClamp.introAngle(value)
        prefs.edit().putFloat(KEY_INTRO_ANGLE, clean).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(angleDeg = clean),
                message = "INTRO ANGLE: ${clean.toInt()} DEG",
            )
        }
    }

    /** Copies a picked video into app storage. Only videos up to 4 seconds are accepted. */
    fun onIntroVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { ArtStorage.saveIntroVideo(appContext, uri) }
            val path = result.path
            if (path == null) {
                _uiState.update { it.copy(message = "VIDEO NOT SAVED: ${result.error ?: "UNKNOWN ERROR"}") }
                return@launch
            }
            val old = _uiState.value.gameIntro.videoPath
            if (old != null && old != path) ArtStorage.delete(appContext, old)
            prefs.edit().putString(KEY_INTRO_VIDEO, path).apply()
            _uiState.update {
                it.copy(
                    gameIntro = it.gameIntro.copy(videoPath = path),
                    message = "INTRO VIDEO SAVED",
                )
            }
        }
    }

    fun removeIntroVideo() {
        ArtStorage.delete(appContext, _uiState.value.gameIntro.videoPath)
        prefs.edit().remove(KEY_INTRO_VIDEO).apply()
        _uiState.update {
            it.copy(
                gameIntro = it.gameIntro.copy(videoPath = null),
                message = "INTRO VIDEO REMOVED",
            )
        }
    }

    // ---- packs and folders ----

    /** Imports a JSON pack or a zip of packs, then reloads theme, layout and sound. */
    fun importPack(uri: Uri) {
        viewModelScope.launch {
            val result: ImportResult = withContext(Dispatchers.IO) { loader.importPack(uri) }
            if (!result.ok) {
                _uiState.update { it.copy(message = result.message) }
                return@launch
            }
            // A new theme pack should set the look it carries, so drop manual design overrides.
            if (PackFiles.THEME in result.files) clearDesignOverrides()
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            // A layout pack set its web app shortcuts only after the whole pack passed checks.
            if (PackFiles.LAYOUT in result.files) {
                loaded.webApps?.let { webApps -> WebApps.replace(appContext, webApps) }
            }
            applySound(loaded)
            publish(loaded, readDesign(loaded), message = result.message, status = status)
        }
    }

    fun removePack(name: String) {
        if (name !in PackFiles.ALL) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { loader.removeImported(name) }
            if (name == PackFiles.THEME) clearDesignOverrides()
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            applySound(loaded)
            publish(loaded, readDesign(loaded), message = "PACK REMOVED: $name", status = status)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            decorSaveJob?.cancel()
            decorSaveJob = null
            withContext(Dispatchers.IO) {
                loader.resetAll()
                DecorFiles.deleteAll(appContext)
            }
            ArtStorage.delete(appContext, prefs.getString(KEY_WALLPAPER, null))
            ArtStorage.delete(appContext, _uiState.value.gameIntro.videoPath)
            _uiState.value.heroArts.values.forEach { path -> ArtStorage.delete(appContext, path) }
            prefs.edit()
                .remove(KEY_PRESET)
                .remove(KEY_WALL_STYLE)
                .remove(KEY_WALL_STRENGTH)
                .remove(KEY_ICON_SHAPE)
                .remove(KEY_EFFECTS)
                .remove(KEY_EFFECT_FORCE)
                .remove(KEY_PROMPT_FAMILY)
                .remove(KEY_PROMPT_STYLE)
                .remove(KEY_APP_INDEX_LAYOUT)
                .remove(KEY_APP_INDEX_ICONS)
                .remove(KEY_GRID_COLUMNS)
                .remove(KEY_GLASS_ICONS)
                .remove(KEY_GLASS_LAYER)
                .remove(KEY_GLASS_COLOR)
                .remove(KEY_GLASS_OVERRIDES)
                .remove(KEY_CLEAN_TITLES)
                .remove(KEY_CLEAN_SUBTITLES)
                .remove(KEY_CLEAN_HELP)
                .remove(KEY_CLEAN_STATUS)
                .remove(KEY_CLEAN_APP_NAMES)
                .remove(KEY_TEXT_SCALE)
                .remove(KEY_FOCUS_COLOR)
                .remove(KEY_FOCUS_WIDTH)
                .remove(KEY_TAB_THEMES)
                .remove(KEY_HOME_PAGE_THEMES)
                .remove(KEY_WINDOW_CARD)
                .remove(KEY_GAME_DECK)
                .remove(KEY_GAME_FAV_FIRST)
                .remove(KEY_GAME_SHOW_ADD)
                .remove(KEY_GEO_RADIUS)
                .remove(KEY_GEO_GAP)
                .remove(KEY_GEO_GLASS)
                .remove(KEY_GEO_BLUR)
                .remove(KEY_GEO_TINT)
                .remove(KEY_GEO_BORDER)
                .remove(KEY_GEO_SHADOW)
                .remove(KEY_GEO_DOCK)
                .remove(KEY_DOCK_ORDER)
                .remove(KEY_DOCK_HIDDEN)
                .remove(KEY_DOCK_ICON)
                .remove(KEY_WALLPAPER)
                .remove(KEY_BENTO)
                .remove(KEY_HOME_PAGES)
                .remove(KEY_HOME_PAGE_INDEX)
                .remove(KEY_HOME_ORIENTATION)
                .remove(KEY_KEYMAP)
                .remove(KEY_HERO_ARTS)
                .remove(KEY_APPS)
                .remove(KEY_THEMES)
                .remove(KEY_VOLUME)
                .remove(KEY_HAPTICS)
                .remove(KEY_SOUND_STYLE)
                .remove(KEY_WAVE_ENABLED)
                .remove(KEY_WAVE_STYLE)
                .remove(KEY_WAVE_COLOR)
                .remove(KEY_WAVE_SPEED)
                .remove(KEY_WAVE_HEIGHT)
                .remove(KEY_INTRO_ENABLED)
                .remove(KEY_INTRO_EFFECT)
                .remove(KEY_INTRO_COLOR)
                .remove(KEY_INTRO_SPEED)
                .remove(KEY_INTRO_ANGLE)
                .remove(KEY_INTRO_VIDEO)
                .remove(KEY_SUPER_PERFORMANCE)
                .remove(KEY_PAGE_TRANSITION_EFFECT)
                .remove(KEY_PAGE_TRANSITION_SPEED)
                .remove(KEY_PAGE_TRANSITION_QUALITY)
                .remove(KEY_DESKTOP_ON)
                .remove(KEY_DESKTOP_DOCK)
                .remove(KEY_DESKTOP_DOCK_FOLDERS)
                .remove(KEY_DESKTOP_RECENTS)
                .remove(KEY_DESKTOP_GRID)
                .remove(KEY_DESKTOP_GRID_COLUMNS)
                .remove(KEY_DESKTOP_LAYOUT_LOCK)
                .remove(KEY_DESKTOP_WINDOWS)
                .remove(KEY_DESKTOP_WIDGETS)
                .remove(KEY_DESKTOP_FREEFORM)
                .remove(KEY_DESKTOP_OVERLAY)
                .remove(KEY_DESKTOP_USAGE)
                .remove(KEY_DESKTOP_FINDER)
                .remove(KEY_DESKTOP_FINDER_KEY)
                .remove(KEY_DESKTOP_APPS_KEY)
                .remove(KEY_DESKTOP_PANEL_KEY)
                .remove(KEY_DESKTOP_RADIAL_KEY)
                .remove(KEY_DESKTOP_CLEAR_RECENTS_KEY)
                .remove(KEY_DESKTOP_CLEAR_ONE_RECENT_KEY)
                .remove(KEY_DESKTOP_RECENT_COUNT)
                .remove(KEY_DESKTOP_SHOW_RECENTS)
                .remove(KEY_DESKTOP_NAV_BUTTONS)
                .remove(KEY_DESKTOP_PILE_STYLE)
                .remove(KEY_DESKTOP_PILE_ANIMATION)
                .remove(KEY_DESKTOP_DOCK_BORDER)
                .remove(KEY_DESKTOP_DOCK_BORDER_OPACITY)
                .remove(KEY_DESKTOP_DOCK_BACKGROUND)
                .remove(KEY_DESKTOP_DOCK_OPACITY)
                .remove(KEY_DESKTOP_DOCK_TINT)
                .remove(KEY_DESKTOP_DOCK_ICON_SCALE)
                .remove(KEY_DESKTOP_USAGE_CLEARED_AT)
                .remove(KEY_DESKTOP_HIDDEN_USAGE)
                .remove(KEY_DESKTOP_USAGE_HIDDEN_AT)
                .remove(KEY_DESKTOP_THEME)
                .remove(KEY_CYBER_GLASS)
                .remove(KEY_DECOR_LAYOUTS)
                .apply()
            CyberAlarmScheduler.sync(appContext, emptyList())
            DesktopDockService.stop(appContext)
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            feedback.applySoundPack(SoundStyles.withProfiles(loaded.sound, SoundStyles.DEFAULT), true)
            feedback.setVolume(loaded.sound.globalVolume)
            _controls.value = LauncherControls(soundVolume = loaded.sound.globalVolume, soundStyle = SoundStyles.DEFAULT)
            _uiState.update {
                it.copy(
                    wallpaperPath = null,
                    wallpaperVersion = it.wallpaperVersion + 1,
                    home = it.home.copy(
                        homePages = emptyMap(),
                        homePageIndex = emptyMap(),
                        homeOrientation = HomeOrientations.HORIZONTAL,
                        heroArts = emptyMap(),
                    ),
                    keyMappings = KeyMappings.DEFAULT,
                    artVersion = it.artVersion + 1,
                    appOverrides = emptyMap(),
                    theme = it.theme.copy(customThemes = emptyList()),
                    gameIntro = LynGameIntro(),
                    cyberGlass = CyberGlassSettings(),
                    decorLayouts = emptyMap(),
                    decorEditMode = false,
                    decorSelectedId = null,
                    dock = it.dock.copy(order = emptyList(), hidden = emptySet(), iconDp = DockSettings.DEFAULT_ICON_DP),
                    desktop = DesktopUiState(),
                )
            }
            publish(loaded, readDesign(loaded), message = "RESET TO DEFAULTS", status = status)
        }
    }

    /** Saves edited HOME folders as a user layout file. */
    fun saveFolders(folders: List<FolderSpec>) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { loader.saveUserFolders(folders) }
            if (!ok) {
                _uiState.update { it.copy(message = "FOLDERS NOT SAVED: INVALID FOLDER DATA") }
                return@launch
            }
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            publish(loaded, _uiState.value.design, message = "FOLDERS SAVED", status = status)
        }
    }

    // ---- home pages and bento layout ----

    fun pagesFor(variant: String): List<HomePage> {
        val state = _uiState.value
        return state.homePages[variant]?.takeIf { it.isNotEmpty() }
            ?: BentoPages.defaultPages(variant, state.folders)
    }

    fun pageIndexFor(variant: String): Int {
        val pages = pagesFor(variant)
        return (_uiState.value.homePageIndex[variant] ?: 0).coerceIn(0, pages.lastIndex)
    }

    private fun bentoCardsFor(variant: String): List<BentoCard> {
        val pages = pagesFor(variant)
        return pages[pageIndexFor(variant)].cards
    }

    private fun saveHomePages(pages: Map<String, List<HomePage>>, indices: Map<String, Int>) {
        val indexObj = JSONObject()
        indices.forEach { (variant, index) -> indexObj.put(variant, index) }
        prefs.edit()
            .putString(KEY_HOME_PAGES, BentoPages.encode(pages).toString())
            .putString(KEY_BENTO, BentoLayouts.encode(BentoPages.firstPages(pages)).toString())
            .putString(KEY_HOME_PAGE_INDEX, indexObj.toString())
            .apply()
        _uiState.update { it.copy(home = it.home.copy(homePages = pages, homePageIndex = indices)) }
        syncCyberAlarms()
    }

    /** Saves the cards of the current page of one layout variant. */
    private fun saveCurrentCards(variant: String, cards: List<BentoCard>) {
        val clean = BentoLayouts.normalize(cards, BentoLayouts.columns(variant))
        val pages = pagesFor(variant).toMutableList()
        val index = pageIndexFor(variant)
        pages[index] = pages[index].copy(cards = clean)
        val nextPages = _uiState.value.homePages + (variant to pages)
        saveHomePages(nextPages, _uiState.value.homePageIndex)
    }

    fun setHomePage(variant: String, index: Int) {
        val pages = pagesFor(variant)
        val target = index.coerceIn(0, pages.lastIndex)
        val nextPages = _uiState.value.homePages + (variant to pages)
        val nextIndices = _uiState.value.homePageIndex + (variant to target)
        saveHomePages(nextPages, nextIndices)
    }

    fun shiftHomePage(variant: String, delta: Int) {
        val pages = pagesFor(variant)
        if (pages.size <= 1) return
        val target = (pageIndexFor(variant) + delta).coerceIn(0, pages.lastIndex)
        if (target != pageIndexFor(variant)) setHomePage(variant, target)
    }

    /** Adds an empty page after the current page. Returns the new page index, or -1 on failure. */
    fun addHomePage(variant: String): Int {
        val pages = pagesFor(variant).toMutableList()
        if (pages.size >= BentoPages.MAX_PAGES) {
            _uiState.update { it.copy(message = "PAGE LIMIT REACHED (${BentoPages.MAX_PAGES})") }
            return -1
        }
        val id = BentoPages.newPageId(pages)
        val insertAt = (pageIndexFor(variant) + 1).coerceIn(0, pages.size)
        pages.add(insertAt, HomePage(id, emptyList()))
        val nextIndices = _uiState.value.homePageIndex + (variant to insertAt)
        saveHomePages(_uiState.value.homePages + (variant to pages), nextIndices)
        _uiState.update { it.copy(message = "PAGE ADDED") }
        return insertAt
    }

    /** Deletes a page. The last page cannot be deleted. */
    fun deleteHomePage(variant: String, pageId: String): Boolean {
        val pages = pagesFor(variant)
        if (pages.size <= 1) {
            _uiState.update { it.copy(message = "KEEP AT LEAST ONE PAGE") }
            return false
        }
        val removed = pages.firstOrNull { it.id == pageId } ?: return false
        val next = pages.filterNot { it.id == pageId }
        // Hero images belong to the cards of this page, so they go with it.
        val arts = _uiState.value.heroArts
        val dropped = arts.filterKeys { key ->
            key.startsWith("$variant:") && removed.cards.any { key == HeroArts.key(variant, it.id) }
        }
        dropped.values.forEach { path -> ArtStorage.delete(appContext, path) }
        val newArts = if (dropped.isEmpty()) arts else arts - dropped.keys
        if (dropped.isNotEmpty()) {
            prefs.edit().putString(KEY_HERO_ARTS, HeroArts.encode(newArts).toString()).apply()
            _uiState.update { it.copy(home = it.home.copy(heroArts = newArts), artVersion = it.artVersion + 1) }
        }
        val nextIndices = _uiState.value.homePageIndex + (variant to pageIndexFor(variant).coerceIn(0, next.lastIndex))
        saveHomePages(_uiState.value.homePages + (variant to next), nextIndices)
        clearCyberWidgetStyles(removed.cards.map { CyberWidgets.homeKey(variant, it.id) })
        // A page theme belongs to that page, so it goes with the page.
        val pageThemes = _uiState.value.design.homePageThemes
        if (removed.id in pageThemes) {
            val trimmed = HomePageThemes.clean(pageThemes - removed.id, _uiState.value.customThemes)
            prefs.edit().putString(KEY_HOME_PAGE_THEMES, HomePageThemes.encodePrefs(trimmed)).apply()
            _uiState.update { it.copy(theme = it.theme.copy(design = it.design.copy(homePageThemes = trimmed))) }
        }
        _uiState.update { it.copy(message = "PAGE DELETED") }
        return true
    }

    /** Moves a page by [delta] steps. Returns true when the order changed. */
    fun moveHomePage(variant: String, pageId: String, delta: Int): Boolean {
        val pages = pagesFor(variant).toMutableList()
        val from = pages.indexOfFirst { it.id == pageId }
        if (from < 0) return false
        val to = (from + delta).coerceIn(0, pages.lastIndex)
        if (to == from) return false
        val currentId = pages[pageIndexFor(variant)].id
        val item = pages.removeAt(from)
        pages.add(to, item)
        val nextIndex = pages.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val nextIndices = _uiState.value.homePageIndex + (variant to nextIndex)
        saveHomePages(_uiState.value.homePages + (variant to pages), nextIndices)
        _uiState.update { it.copy(message = "PAGE MOVED") }
        return true
    }

    fun setHomeOrientation(mode: String) {
        val clean = HomeOrientations.clean(mode)
        prefs.edit().putString(KEY_HOME_ORIENTATION, clean).apply()
        _uiState.update {
            it.copy(
                home = it.home.copy(homeOrientation = clean),
                message = "HOME SCROLL: ${HomeOrientations.label(clean)}",
            )
        }
    }

    fun moveBentoCard(variant: String, id: String, col: Int, row: Int) {
        val columns = BentoLayouts.columns(variant)
        val current = bentoCardsFor(variant)
        val card = current.firstOrNull { it.id == id } ?: return
        val clamped = BentoLayouts.clamp(card.copy(col = col, row = row), columns) ?: return
        if (clamped.col == card.col && clamped.row == card.row) return
        if (BentoLayouts.overlapsAny(current, clamped)) {
            _uiState.update { it.copy(message = "NO ROOM THERE") }
            return
        }
        saveCurrentCards(variant, current.map { if (it.id == id) clamped else it })
    }

    fun resizeBentoCard(variant: String, id: String, colSpan: Int, rowSpan: Int) {
        val columns = BentoLayouts.columns(variant)
        val current = bentoCardsFor(variant)
        val card = current.firstOrNull { it.id == id } ?: return
        val clamped = BentoLayouts.clamp(card.copy(colSpan = colSpan, rowSpan = rowSpan), columns) ?: return
        if (clamped.colSpan == card.colSpan && clamped.rowSpan == card.rowSpan) return
        if (BentoLayouts.overlapsAny(current, clamped)) {
            _uiState.update { it.copy(message = "NO ROOM FOR THAT SIZE") }
            return
        }
        saveCurrentCards(variant, current.map { if (it.id == id) clamped else it })
    }

    fun addBentoCard(
        variant: String,
        type: String,
        folderId: String? = null,
        packageName: String? = null,
        activityName: String? = null,
        cardVariant: String? = null,
        text: String? = null,
    ): Boolean {
        if (type !in BentoCardTypes.ALL) return false
        val columns = BentoLayouts.columns(variant)
        val current = bentoCardsFor(variant)
        if (current.size >= BentoLayouts.MAX_CARDS) {
            _uiState.update { it.copy(message = "CARD LIMIT REACHED") }
            return false
        }
        val size = BentoCardTypes.defaultSize(type, columns)
        val spot = BentoLayouts.findFreeSpot(current, size.first, size.second, columns)
        if (spot == null) {
            _uiState.update { it.copy(message = "NO FREE SPACE. MOVE OR REMOVE A CARD.") }
            return false
        }
        val usedIds = BentoPages.allCards(pagesFor(variant))
        val isCyber = CyberWidgets.isType(type)
        val variantName = if (isCyber) {
            BentoCardTypes.cleanVariant(type, cardVariant)
        } else {
            BentoCardTypes.cleanVariant(type, cardVariant)
                .takeIf { it != BentoCardTypes.DEFAULT_VARIANT }
        }
        val card = BentoCard(
            id = BentoLayouts.newCardId(type, usedIds),
            type = type,
            col = spot.first,
            row = spot.second,
            colSpan = size.first,
            rowSpan = size.second,
            folderId = folderId,
            packageName = packageName,
            activityName = activityName,
            variant = variantName,
            text = when (type) {
                BentoCardTypes.NOTES -> BentoLayouts.cleanNote(text)
                CyberWidgets.CG_NOTES -> BentoLayouts.cleanNote(text ?: "NEW NOTE")
                else -> null
            },
            controls = if (type == BentoCardTypes.CONTROL_PANEL) ControlTiles.encodeList(ControlTiles.DEFAULT) else null,
            alarm = if (type == CyberWidgets.CG_ALARM) CyberWidgets.DEFAULT_ALARM else null,
            alarmOn = type == CyberWidgets.CG_ALARM,
        )
        if (BentoLayouts.clamp(card, columns) == null) return false
        saveCurrentCards(variant, current + card)
        return true
    }

    fun removeBentoCard(variant: String, id: String) {
        val current = bentoCardsFor(variant)
        if (current.none { it.id == id }) return
        val key = HeroArts.key(variant, id)
        val oldPath = _uiState.value.heroArts[key]
        if (oldPath != null) {
            ArtStorage.delete(appContext, oldPath)
            saveHeroArts(_uiState.value.heroArts - key)
        }
        saveCurrentCards(variant, current.filterNot { it.id == id })
        clearCyberWidgetStyles(listOf(CyberWidgets.homeKey(variant, id)))
    }

    fun resetBentoLayout(variant: String) {
        if (variant !in BentoLayouts.VARIANTS) return
        val removedStyles = pagesFor(variant).flatMap { page ->
            page.cards.map { CyberWidgets.homeKey(variant, it.id) }
        }
        val next = _uiState.value.homePages - variant
        val arts = _uiState.value.heroArts
        val dropped = arts.filterKeys { it.startsWith("$variant:") }
        dropped.values.forEach { path -> ArtStorage.delete(appContext, path) }
        val newArts = if (dropped.isEmpty()) arts else arts - dropped.keys
        val nextIndices = _uiState.value.homePageIndex - variant
        prefs.edit()
            .putString(KEY_HERO_ARTS, HeroArts.encode(newArts).toString())
            .apply()
        saveHomePages(next, nextIndices)
        clearCyberWidgetStyles(removedStyles)
        _uiState.update {
            it.copy(
                home = it.home.copy(heroArts = newArts),
                artVersion = it.artVersion + 1,
                message = "LAYOUT RESET",
            )
        }
    }

    /** Changes the style variant of one card, such as the spinning record for MUSIC. */
    fun setBentoCardVariant(layoutVariant: String, id: String, cardVariant: String) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (!BentoCardTypes.hasVariants(card.type)) return
        val clean = BentoCardTypes.cleanVariant(card.type, cardVariant)
            .takeIf { it != BentoCardTypes.DEFAULT_VARIANT }
        if (clean == card.variant) return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) it.copy(variant = clean) else it })
        _uiState.update {
            it.copy(message = "STYLE: ${BentoCardTypes.variantLabel(card.type, clean)}")
        }
    }

    /** Saves the look of one card only: card opacity, tint, border and corner radius. */
    fun setBentoCardLook(
        layoutVariant: String,
        id: String,
        borderEnabled: Boolean,
        borderOpacity: Float,
        cornerRadiusDp: Float?,
        backgroundOpacity: Float,
        tint: String,
    ) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        val radius = cornerRadiusDp?.let { if (it.isFinite()) it.coerceIn(0f, 40f) else null }
        val opacity = if (borderOpacity.isFinite()) borderOpacity.coerceIn(0f, 1f) else 1f
        val cardOpacity = if (backgroundOpacity.isFinite()) backgroundOpacity.coerceIn(0f, 1f) else 1f
        val updated = card.copy(
            borderEnabled = borderEnabled,
            borderOpacity = opacity,
            cornerRadiusDp = radius,
            backgroundOpacity = cardOpacity,
            tint = WidgetTints.clean(tint),
        )
        if (updated == card) return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) updated else it })
        _uiState.update { it.copy(message = "WIDGET LOOK SAVED") }
    }

    /** Saves the text of a TEXT NOTE card. An empty text shows the write hint again. */
    fun setBentoCardText(layoutVariant: String, id: String, rawText: String?) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (card.type != BentoCardTypes.NOTES) return
        val clean = BentoLayouts.cleanNote(rawText)
        if (clean == card.text && card.note == null) return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) it.copy(text = clean, note = null) else it })
        _uiState.update { it.copy(message = if (clean == null) "NOTE CLEARED" else "NOTE SAVED") }
    }

    /** Saves a rich note: formatting, header, alignment, body runs and checklist items. */
    fun setBentoCardNote(layoutVariant: String, id: String, doc: NoteDoc) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (card.type != BentoCardTypes.NOTES && card.type != CyberWidgets.CG_NOTES) return
        val clean = NoteDocs.normalize(doc)
        val plain = BentoLayouts.cleanNote(NoteDocs.plain(clean))
        val encoded = if (clean.isEmpty) null else BentoLayouts.cleanNoteJson(NoteDocs.encode(clean))
        val updated = card.copy(text = plain, note = encoded)
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) updated else it })
        _uiState.update { it.copy(message = if (plain == null) "NOTE CLEARED" else "NOTE SAVED") }
    }

    /** Flips one checklist item of a Cyber Glass note card on HOME. */
    fun toggleBentoCardNoteItem(layoutVariant: String, id: String, index: Int) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (card.type != CyberWidgets.CG_NOTES) return
        val updated = CyberWidgets.toggleNoteItem(card.note, index) ?: return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) it.copy(note = updated) else it })
    }

    /** Saves the time and on state of a Cyber Glass alarm card on HOME. */
    fun setBentoCardAlarm(layoutVariant: String, id: String, alarm: String, on: Boolean) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (card.type != CyberWidgets.CG_ALARM) return
        val clean = CyberWidgets.cleanAlarm(alarm)
        if (clean == card.alarm && on == card.alarmOn) return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) it.copy(alarm = clean, alarmOn = on) else it })
    }

    /** Saves the chosen tiles and their order for one CONTROL PANEL card. */
    fun setBentoCardControls(layoutVariant: String, id: String, tiles: List<String>) {
        val current = bentoCardsFor(layoutVariant)
        val card = current.firstOrNull { it.id == id } ?: return
        if (card.type != BentoCardTypes.CONTROL_PANEL) return
        val encoded = ControlTiles.encodeList(tiles).ifEmpty { null }
        if (encoded == card.controls) return
        saveCurrentCards(layoutVariant, current.map { if (it.id == id) it.copy(controls = encoded) else it })
        _uiState.update { it.copy(message = "CONTROL TILES SAVED") }
    }

    // ---- controller key mapping ----

    /** Binds [keyCode] to [action]. A key already used by another action swaps with it. */
    fun setKeyMapping(action: String, keyCode: Int): String {
        if (action !in ControlActions.ALL) return "UNKNOWN ACTION"
        val (next, note) = _uiState.value.keyMappings.assign(action, keyCode)
        if (next == _uiState.value.keyMappings) return note ?: "NO CHANGE"
        prefs.edit().putString(KEY_KEYMAP, KeyMappingsCodec.encodePrefsRaw(next)).apply()
        _uiState.update { it.copy(keyMappings = next, message = note) }
        return note ?: "MAPPING SAVED"
    }

    fun resetKeyMappings() {
        prefs.edit().putString(KEY_KEYMAP, KeyMappingsCodec.encodePrefsRaw(KeyMappings.DEFAULT)).apply()
        _uiState.update { it.copy(keyMappings = KeyMappings.DEFAULT, message = "KEY MAPPING RESET") }
    }

    // ---- app icon overrides ----

    /** Hides or shows an app icon. The last shown name is kept for the CONFIG hidden list. */
    fun setAppHidden(packageName: String, activityName: String, displayName: String, hidden: Boolean) {
        if (packageName.isBlank() || activityName.isBlank()) return
        val key = AppOverrides.key(packageName, activityName)
        val current = _uiState.value.appOverrides
        if (hidden && key !in current && current.size >= AppOverrides.MAX_ENTRIES) {
            _uiState.update { it.copy(message = "APP LIST LIMIT REACHED") }
            return
        }
        val existing = current[key] ?: AppOverride()
        // Showing an app that the layout pack hides keeps hidden=false, so the user choice wins.
        val packHides = _uiState.value.packApps[packageName]?.hidden == true
        val updated = if (hidden) {
            existing.copy(hidden = true, name = AppOverrides.sanitizeName(displayName))
        } else {
            existing.copy(hidden = if (packHides) false else null, name = null)
        }
        val next = current.toMutableMap()
        if (updated.isDefault()) {
            next.remove(key)
        } else {
            next[key] = updated
        }
        saveAppOverrides(next, message = if (hidden) "APP HIDDEN" else "APP SHOWN")
    }

    /** Adds an app to the GAME arcade deck by hand, or removes the hand mark. */
    fun setAppGame(packageName: String, activityName: String, isGame: Boolean) {
        if (packageName.isBlank() || activityName.isBlank()) return
        val key = AppOverrides.key(packageName, activityName)
        val current = _uiState.value.appOverrides
        if (isGame && key !in current && current.size >= AppOverrides.MAX_ENTRIES) {
            _uiState.update { it.copy(message = "APP LIST LIMIT REACHED") }
            return
        }
        val existing = current[key] ?: AppOverride()
        val updated = existing.copy(game = isGame)
        val next = current.toMutableMap()
        if (updated.isDefault()) {
            next.remove(key)
        } else {
            next[key] = updated
        }
        saveAppOverrides(next, message = if (isGame) "ADDED TO GAMES" else "REMOVED FROM GAMES")
    }

    /** Marks or unmarks an app as a favorite in the GAME arcade deck. */
    fun setAppFavorite(packageName: String, activityName: String, favorite: Boolean) {
        if (packageName.isBlank() || activityName.isBlank()) return
        val key = AppOverrides.key(packageName, activityName)
        val current = _uiState.value.appOverrides
        if (favorite && key !in current && current.size >= AppOverrides.MAX_ENTRIES) {
            _uiState.update { it.copy(message = "APP LIST LIMIT REACHED") }
            return
        }
        val existing = current[key] ?: AppOverride()
        val updated = existing.copy(favorite = favorite)
        val next = current.toMutableMap()
        if (updated.isDefault()) {
            next.remove(key)
        } else {
            next[key] = updated
        }
        saveAppOverrides(next, message = if (favorite) "FAVORITE ADDED" else "FAVORITE REMOVED")
    }

    /** Sets a custom label. A blank or null label removes the custom name and shows the real app name. */
    fun renameApp(packageName: String, activityName: String, rawLabel: String?) {
        if (packageName.isBlank() || activityName.isBlank()) return
        val key = AppOverrides.key(packageName, activityName)
        val current = _uiState.value.appOverrides
        if (key !in current && current.size >= AppOverrides.MAX_ENTRIES) {
            _uiState.update { it.copy(message = "APP LIST LIMIT REACHED") }
            return
        }
        val existing = current[key] ?: AppOverride()
        val label = AppOverrides.sanitizeLabel(rawLabel)
        val updated = existing.copy(label = label)
        val next = current.toMutableMap()
        if (updated.isDefault()) {
            next.remove(key)
        } else {
            next[key] = updated
        }
        saveAppOverrides(next, message = if (label == null) "APP NAME RESET" else "APP RENAMED")
    }

    private fun saveAppOverrides(next: Map<String, AppOverride>, message: String) {
        prefs.edit().putString(KEY_APPS, AppOverrides.encode(next).toString()).apply()
        _uiState.update { it.copy(appOverrides = next, message = message) }
    }

    // ---- single pack export ----

    /** Pack file chosen for the next "save file" picker result. */
    private var pendingPackExport: String? = null

    /** Remembers which pack file the picker result belongs to. Call before the picker opens. */
    fun beginPackExport(name: String) {
        pendingPackExport = if (name in PackFiles.ALL) name else null
    }

    /** Writes one active pack file (imported or built-in) to the picked file, so packs can be shared. */
    fun exportPack(uri: Uri) {
        val name = pendingPackExport
        pendingPackExport = null
        if (name == null) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = loader.packText(name) ?: return@runCatching false
                    val out = appContext.contentResolver.openOutputStream(uri) ?: return@runCatching false
                    out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    true
                }.getOrDefault(false)
            }
            _uiState.update { it.copy(message = if (ok) "PACK SAVED: $name" else "PACK NOT SAVED: $name") }
        }
    }

    // ---- backup ----

    fun exportBackup(uri: Uri, media: BackupMediaOptions = BackupMediaOptions()) {
        viewModelScope.launch {
            _uiState.update { it.copy(message = "SAVING PROFILE...") }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = buildProfileText(media)
                    val bytes = text.toByteArray(Charsets.UTF_8)
                    if (bytes.size > MAX_BACKUP_INPUT_BYTES) return@runCatching "TOO_LARGE"
                    val out = appContext.contentResolver.openOutputStream(uri) ?: return@runCatching "FAILED"
                    out.use { it.write(bytes) }
                    "SAVED"
                }.getOrDefault("FAILED")
            }
            val message = when (result) {
                "SAVED" -> "PROFILE SAVED"
                "TOO_LARGE" -> "PROFILE NOT SAVED: OVER 72 MB. TURN OFF LARGE MEDIA."
                else -> "PROFILE NOT SAVED"
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    /** Builds the full profile JSON text for export and the automatic update snapshot. */
    private fun buildProfileText(media: BackupMediaOptions = BackupMediaOptions()): String {
                    val state = _uiState.value
                    val controls = _controls.value
                    val root = JSONObject()
                    root.put("volume", controls.soundVolume.toDouble())
                    root.put("haptics", controls.hapticsEnabled)
                    root.put("soundStyle", controls.soundStyle)
                    val design = state.design
                    root.put(
                        "design",
                        JSONObject()
                            .put("preset", design.preset)
                            .put("wallpaperStyle", design.wallpaperStyle)
                            .put("wallpaperStrength", design.wallpaperStrength.toDouble())
                            .put("wallpaperBlur", design.wallpaperBlur)
                            .put("iconShape", design.iconShape)
                            .put("effectPreset", design.effectPreset)
                            .put("effectForce", design.effectForce)
                            .put("superPerformance", design.superPerformance)
                            .put("pageTransitionEffect", design.pageTransitionEffect)
                            .put("pageTransitionSpeedMs", design.pageTransitionSpeedMs.toDouble())
                            .put("pageTransitionQuality", design.pageTransitionQuality)
                            .put("promptFamily", design.promptFamily)
                            .put("promptStyle", design.promptStyle)
                            .put("appIndexLayout", design.appIndexLayout)
                            .put("appIndexShowIcons", design.appIndexShowIcons)
                            .put("gridColumns", design.gridColumns)
                            .put("glassIcons", design.glassIcons)
                            .put("glassIconLayer", design.glassIconLayer)
                            .put("glassIconColor", design.glassIconColor)
                            .put("glassIconOverrides", glassOverridesToJson(design.glassIconOverrides))
                            .put("hideTitles", design.hideTitles)
                            .put("hideSubtitles", design.hideSubtitles)
                            .put("hideControllerHelp", design.hideControllerHelp)
                            .put("hideStatusLabels", design.hideStatusLabels)
                            .put("hideAppNames", design.hideAppNames)
                            .put("textScale", design.textScale.toDouble())
                            .put("focusRingColor", design.focusRingColor)
                            .put("focusRingWidthDp", design.focusRingWidthDp.toDouble())
                            .put("tabThemes", TabThemes.encodeObject(design.tabThemes))
                            .put("homePageThemes", HomePageThemes.encodeObject(design.homePageThemes))
                            .put("backgroundCard", design.backgroundCard)
                            .put("gameDeck", design.gameDeck)
                            .put("gameFavoritesFirst", design.gameFavoritesFirst)
                            .put("gameShowAdd", design.gameShowAdd),
                    )
                    val geometry = state.geometry
                    root.put(
                        "geometry",
                        JSONObject()
                            .put("cardRadiusDp", geometry.cardRadiusDp.toDouble())
                            .put("gridGapDp", geometry.gridGapDp.toDouble())
                            .put("glassOpacity", geometry.glassOpacity.toDouble())
                            .put("glassBlur", geometry.glassBlur.toDouble())
                            .put("glassTint", geometry.glassTint.toDouble())
                            .put("mainCardOpacity", geometry.mainCardOpacity.toDouble())
                            .put("mainCardBlur", geometry.mainCardBlur.toDouble())
                            .put("borderWidthDp", geometry.borderWidthDp.toDouble())
                            .put("shadowScale", geometry.shadowScale.toDouble())
                            .put("dockMode", geometry.dockMode),
                    )
                    root.put(
                        "dock",
                        JSONObject()
                            .put("order", JSONArray(state.dockOrder))
                            .put("hidden", JSONArray(state.dockHidden.toList()))
                            .put("iconDp", state.dockIconDp.toDouble()),
                    )
                    root.put("bento", BentoLayouts.encode(BentoPages.firstPages(state.homePages)))
                    root.put("homePages", BentoPages.encode(state.homePages))
                    root.put(
                        "homePageIndex",
                        JSONObject().also { idx ->
                            BentoLayouts.VARIANTS.forEach { variant ->
                                state.homePageIndex[variant]?.let { index -> idx.put(variant, index.coerceAtLeast(0)) }
                            }
                        },
                    )
                    root.put("homeOrientation", state.homeOrientation)
                    root.put("keyMapping", KeyMappingsCodec.encode(state.keyMappings))
                    root.put("cyberGlass", JSONObject(CyberGlassSettings.encode(state.cyberGlass)))
                    val desktop = state.desktop
                    root.put(
                        "desktop",
                        JSONObject()
                            .put("enabled", desktop.enabled)
                            .put("dockPins", desktop.dockPins?.let { JSONArray(it) } ?: JSONObject.NULL)
                            .put("dockFolders", JSONArray(DesktopSettings.encodeDockFolders(desktop.dockFolders)))
                            .put("recents", JSONArray(DesktopSettings.encodeKeyList(desktop.recents)))
                            .put("grid", desktop.grid?.let { JSONArray(DesktopSettings.encodeGrid(it)) } ?: JSONObject.NULL)
                            .put("gridColumns", desktop.gridColumns)
                            .put("layoutLocked", desktop.layoutLocked)
                            .put("windows", JSONArray(DesktopWindows.encode(desktop.windows)))
                            .put("widgets", JSONArray(DesktopWidgets.encode(desktop.widgets)))
                            .put("freeformBounds", desktop.freeformBounds)
                            .put("overlayDock", desktop.overlayDock)
                            .put("usageRecents", desktop.usageRecents)
                            .put("finder", desktop.finder)
                            .put("finderKey", desktop.finderKey)
                            .put("appsKey", desktop.appsKey)
                            .put("panelKey", desktop.panelKey)
                            .put("radialKey", desktop.radialKey)
                            .put("clearRecentsKey", desktop.clearRecentsKey)
                            .put("clearOneRecentKey", desktop.clearOneRecentKey)
                            .put("recentCount", desktop.recentCount)
                            .put("showRecents", desktop.showRecents)
                            .put("navButtons", desktop.navButtons)
                            .put("pileStyle", desktop.pileStyle)
                            .put("pileAnimation", desktop.pileAnimation)
                            .put("dockBorderEnabled", desktop.dockBorderEnabled)
                            .put("dockBorderOpacity", desktop.dockBorderOpacity.toDouble())
                            .put("dockBackgroundOpacity", desktop.dockBackgroundOpacity.toDouble())
                            .put("dockTint", desktop.dockTint)
                            .put("dockIconScale", desktop.dockIconScale.toDouble())
                            .put("theme", desktop.theme),
                    )
                    val wallpaperFile = state.wallpaperPath?.let { path ->
                        val file = File(path)
                        if (file.isFile && file.parentFile == appContext.filesDir &&
                            file.length() in 1..MAX_PROFILE_WALLPAPER_BYTES
                        ) file else null
                    }
                    val wallpaperData = wallpaperFile?.let { file ->
                        runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull()
                    }
                    root.put(
                        "wallpaperImage",
                        wallpaperData?.let { data ->
                            JSONObject().put("name", "wallpaper_image").put("data", data)
                        } ?: JSONObject.NULL,
                    )
                    root.put(
                        "mediaWave",
                        JSONObject()
                            .put("enabled", controls.mediaWaveEnabled)
                            .put("style", controls.mediaWaveStyle)
                            .put("color", controls.mediaWaveColor)
                            .put("speed", controls.mediaWaveSpeed.toDouble())
                            .put("height", controls.mediaWaveHeight.toDouble()),
                    )
                    root.put("heroArts", HeroArts.encode(state.heroArts))
                    root.put("apps", AppOverrides.encode(state.appOverrides))
                    root.put("themes", ThemeProfiles.encode(state.customThemes))
                    root.put("decorLayouts", DecorStore.encode(state.decorLayouts))
                    root.put("webApps", WebApps.encode(WebApps.list(appContext)))
                    val intro = state.gameIntro
                    root.put(
                        "gameIntro",
                        JSONObject()
                            .put("enabled", intro.enabled)
                            .put("effect", intro.effect)
                            .put("color", ThemeProfiles.hex(intro.color))
                            .put("speed", intro.speed.toDouble())
                            .put("angleDeg", intro.angleDeg.toDouble()),
                    )
                    val mediaObj = JSONObject()
                    if (media.heroArts) {
                        val hero = JSONObject()
                        state.heroArts.forEach { (key, path) ->
                            val safeKey = HeroArts.cleanKey(key) ?: return@forEach
                            val file = File(path)
                            if (file.isFile && file.parentFile == appContext.filesDir &&
                                file.length() in 1..LauncherPackLoader.MAX_MEDIA_HERO_EACH
                            ) {
                                runCatching {
                                    hero.put(safeKey, Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                                }
                            }
                        }
                        if (hero.length() > 0) mediaObj.put("heroArt", hero)
                    }
                    if (media.webIcons) {
                        val icons = JSONObject()
                        WebApps.list(appContext).forEach { web ->
                            val id = WebApps.cleanId(web.id) ?: return@forEach
                            val file = WebApps.iconFile(appContext, id) ?: return@forEach
                            if (file.length() in 1..LauncherPackLoader.MAX_MEDIA_WEB_ICON) {
                                runCatching {
                                    icons.put(id, Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                                }
                            }
                        }
                        if (icons.length() > 0) mediaObj.put("webIcons", icons)
                    }
                    if (media.introVideo) {
                        val video = state.gameIntro.videoPath?.let { File(it) }
                        if (video != null && video.isFile && video.parentFile == appContext.filesDir &&
                            video.length() in 1..LauncherPackLoader.MAX_MEDIA_VIDEO_BYTES
                        ) {
                            runCatching {
                                mediaObj.put("introVideo", Base64.encodeToString(video.readBytes(), Base64.NO_WRAP))
                            }
                        }
                    }
                    return loader.exportBackup(root, if (mediaObj.length() > 0) mediaObj else null)
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
                    input.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        var total = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_BACKUP_INPUT_BYTES) return@use null
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    }
                }.getOrNull()
            }
            if (bytes == null) {
                _uiState.update { it.copy(message = "PROFILE NOT READ: FILE CANNOT BE OPENED OR IS OVER 72 MB") }
                return@launch
            }
            val preview = withContext(Dispatchers.IO) { loader.previewBackup(bytes) }
            if (!preview.ok || preview.preview == null) {
                _uiState.update { it.copy(message = preview.message) }
                return@launch
            }
            pendingBackupBytes = bytes
            _uiState.update { it.copy(backupPreview = preview.preview, message = "PROFILE READY TO RESTORE") }
        }
    }

    /** Applies the profile after the user confirms the preview. */
    fun confirmBackupImport() {
        val bytes = pendingBackupBytes ?: return
        pendingBackupBytes = null
        viewModelScope.launch {
            _uiState.update { it.copy(backupPreview = null, message = "RESTORING PROFILE...") }
            restoreBackupBytes(bytes)
        }
    }

    fun cancelBackupImport() {
        pendingBackupBytes = null
        _uiState.update { it.copy(backupPreview = null, message = "IMPORT CANCELLED") }
    }

    /** Restores the automatic snapshot saved before the first start of this version. */
    fun restoreLastSnapshot() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { snapshotFile.takeIf { it.isFile && it.length() > 0 }?.readBytes() }.getOrNull()
            }
            if (bytes == null) {
                _uiState.update { it.copy(message = "NO SNAPSHOT SAVED") }
                return@launch
            }
            restoreBackupBytes(bytes, successMessage = "SNAPSHOT RESTORED")
        }
    }

    /**
     * Saves the full profile before the first start of a new version. Runs once per update,
     * before the user changes anything. The first install records the version without a snapshot.
     */
    fun ensureUpdateSnapshot() {
        val info = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }.getOrNull() ?: return
        val code = PackageInfoCompat.getLongVersionCode(info)
        val name = info.versionName ?: ""
        val lastCode = LaunchGuard.lastVersionCode(appContext)
        val lastName = LaunchGuard.lastVersionName(appContext)
        if (lastCode == 0L) {
            LaunchGuard.recordVersion(appContext, code, name)
            updateSnapshotState()
            return
        }
        if (lastCode == code) {
            updateSnapshotState()
            return
        }
        val saved = runCatching {
            val bytes = buildProfileText().toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_BACKUP_INPUT_BYTES) return@runCatching false
            val tmp = File(appContext.filesDir, snapshotFile.name + ".tmp")
            tmp.writeBytes(bytes)
            if (snapshotFile.exists()) snapshotFile.delete()
            tmp.renameTo(snapshotFile) && snapshotFile.isFile
        }.getOrDefault(false)
        if (saved) {
            LaunchGuard.recordSnapshot(
                appContext,
                System.currentTimeMillis(),
                lastName.ifBlank { "previous version" },
            )
        }
        LaunchGuard.recordVersion(appContext, code, name)
        updateSnapshotState()
        if (saved) _uiState.update { it.copy(message = "PROFILE SNAPSHOT SAVED BEFORE UPDATE") }
    }

    private fun updateSnapshotState() {
        val exists = snapshotFile.isFile && snapshotFile.length() > 0
        _uiState.update {
            it.copy(
                snapshotSavedAt = if (exists) LaunchGuard.snapshotSavedAt(appContext) else 0L,
                snapshotFromVersion = if (exists) LaunchGuard.snapshotFromVersion(appContext) else "",
            )
        }
    }

    private suspend fun restoreBackupBytes(bytes: ByteArray, successMessage: String? = null) {
            val result = withContext(Dispatchers.IO) { loader.importBackup(bytes) }
            if (!result.ok) {
                _uiState.update { it.copy(message = result.message) }
                return
            }
            val settings = result.settings ?: JSONObject()
            applyBackupSettings(settings)
            var message = result.message
            if (result.wallpaperIncluded) {
                val oldWallpaper = _uiState.value.wallpaperPath
                val wallpaperBytes = result.wallpaperBytes
                val savedPath = wallpaperBytes?.let { data ->
                    withContext(Dispatchers.IO) {
                        ArtStorage.saveBytes(appContext, data, "wallpaper_image", MAX_PROFILE_WALLPAPER_BYTES)
                    }
                }
                if (wallpaperBytes != null && savedPath == null) message = "PROFILE RESTORED WITHOUT WALLPAPER"
                if (oldWallpaper != savedPath) ArtStorage.delete(appContext, oldWallpaper)
                prefs.edit().apply {
                    if (savedPath == null) remove(KEY_WALLPAPER) else putString(KEY_WALLPAPER, savedPath)
                }.apply()
                _uiState.update {
                    it.copy(wallpaperPath = savedPath, wallpaperVersion = it.wallpaperVersion + 1)
                }
            }
            if (result.heroArtBytes.isNotEmpty()) {
                val savedArts = withContext(Dispatchers.IO) {
                    result.heroArtBytes.mapNotNull { (key, data) ->
                        val safeKey = HeroArts.cleanKey(key) ?: return@mapNotNull null
                        val path = ArtStorage.saveBytes(appContext, data, HeroArts.fileName(safeKey))
                        if (path != null) safeKey to path else null
                    }.toMap()
                }
                if (savedArts.isNotEmpty()) {
                    prefs.edit().putString(KEY_HERO_ARTS, HeroArts.encode(savedArts).toString()).apply()
                    _uiState.update {
                        it.copy(home = it.home.copy(heroArts = savedArts), artVersion = it.artVersion + 1)
                    }
                }
                if (savedArts.size < result.heroArtBytes.size) {
                    message = "PROFILE RESTORED WITHOUT SOME HERO ART"
                }
            }
            if (result.webIconBytes.isNotEmpty()) {
                val webIds = WebApps.list(appContext).map { it.id }.toSet()
                val iconData = result.webIconBytes.filterKeys { it in webIds }
                val savedIds = withContext(Dispatchers.IO) {
                    iconData.mapNotNull { (rawId, data) ->
                        val id = WebApps.cleanId(rawId) ?: return@mapNotNull null
                        val path = ArtStorage.saveBytes(
                            appContext,
                            data,
                            "webapp_$id.png",
                            LauncherPackLoader.MAX_MEDIA_WEB_ICON,
                        )
                        if (path != null) id else null
                    }.toSet()
                }
                if (savedIds.isNotEmpty()) {
                    val current = WebApps.list(appContext)
                    WebApps.save(
                        appContext,
                        current.map { web ->
                            if (web.id in savedIds) web.copy(iconRev = (web.iconRev + 1).coerceAtLeast(1)) else web
                        },
                    )
                }
                if (savedIds.size < iconData.size) {
                    message = "PROFILE RESTORED WITHOUT SOME WEB ICONS"
                }
            }
            val introVideoBytes = result.introVideoBytes
            if (introVideoBytes != null) {
                val savedVideo = withContext(Dispatchers.IO) {
                    ArtStorage.saveIntroVideoBytes(appContext, introVideoBytes)
                }
                if (savedVideo) {
                    val path = File(appContext.filesDir, ArtStorage.INTRO_VIDEO_FILE).absolutePath
                    prefs.edit().putString(KEY_INTRO_VIDEO, path).apply()
                    _uiState.update { it.copy(gameIntro = it.gameIntro.copy(videoPath = path)) }
                } else {
                    message = "PROFILE RESTORED WITHOUT INTRO VIDEO"
                }
            }
            val loaded = withContext(Dispatchers.IO) { loader.load() }
            val status = withContext(Dispatchers.IO) { loader.packStatus() }
            packs = loaded
            // Settings web apps win. An old backup with no settings web apps can get them from its layout pack.
            if (!settings.has("webApps")) {
                loaded.webApps?.let { webApps -> WebApps.replace(appContext, webApps) }
            }
            applySound(loaded)
            publish(loaded, readDesign(loaded), message = successMessage ?: message, status = status)
    }

    // ---- internals ----

    private fun applyBackupSettings(settings: JSONObject) {
        val prefsEdit = prefs.edit()
        val current = _uiState.value
        val control = _controls.value

        val volume = if (settings.has("volume")) {
            val raw = settings.optDouble("volume", Double.NaN)
            if (raw.isFinite()) ValueClamp.volume(raw.toFloat()) else control.soundVolume
        } else control.soundVolume
        prefsEdit.putFloat(KEY_VOLUME, volume)
        feedback.setVolume(volume)

        val haptics = if (settings.has("haptics")) settings.optBoolean("haptics", control.hapticsEnabled) else control.hapticsEnabled
        prefsEdit.putBoolean(KEY_HAPTICS, haptics)
        feedback.setHaptics(haptics)

        val soundStyle = if (settings.has("soundStyle")) {
            SoundStyles.clean(settings.optString("soundStyle", control.soundStyle))
        } else control.soundStyle
        prefsEdit.putString(KEY_SOUND_STYLE, soundStyle)

        val themesArray = settings.optJSONArray("themes")
        val customThemes = if (themesArray != null) {
            val decoded = ThemeProfiles.decode(themesArray)
            prefsEdit.putString(KEY_THEMES, ThemeProfiles.encode(decoded).toString())
            decoded
        } else {
            current.customThemes
        }
        val designObj = settings.optJSONObject("design")
        val design = current.design.copy(
            preset = ThemeProfiles.cleanSelectedId(
                designObj?.optString("preset") ?: current.design.preset,
                customThemes,
            ),
            wallpaperStyle = designObj?.optString("wallpaperStyle")?.let { WallpaperStyles.clean(it) } ?: current.design.wallpaperStyle,
            wallpaperStrength = designObj?.optDouble("wallpaperStrength", Double.NaN)?.takeIf { it.isFinite() }
                ?.let { ValueClamp.wallpaperStrength(it.toFloat()) } ?: current.design.wallpaperStrength,
            wallpaperBlur = designObj?.optBoolean("wallpaperBlur", current.design.wallpaperBlur)
                ?: current.design.wallpaperBlur,
            iconShape = designObj?.optString("iconShape")?.let { IconShapes.clean(it) } ?: current.design.iconShape,
            effectPreset = designObj?.optString("effectPreset")?.let { EffectPresets.clean(it) } ?: current.design.effectPreset,
            effectForce = designObj?.optBoolean("effectForce", current.design.effectForce) ?: current.design.effectForce,
            superPerformance = designObj?.optBoolean("superPerformance", current.design.superPerformance) ?: current.design.superPerformance,
            pageTransitionEffect = designObj?.optString("pageTransitionEffect")?.let { PageTransitions.cleanEffect(it) } ?: current.design.pageTransitionEffect,
            pageTransitionSpeedMs = designObj?.optDouble("pageTransitionSpeedMs", Double.NaN)?.takeIf { it.isFinite() }
                ?.let { PageTransitions.cleanSpeed(it.toFloat()) } ?: current.design.pageTransitionSpeedMs,
            pageTransitionQuality = designObj?.optString("pageTransitionQuality")?.let { PageTransitions.cleanQuality(it) } ?: current.design.pageTransitionQuality,
            promptFamily = designObj?.optString("promptFamily")?.let { ControllerPromptFamilies.clean(it) } ?: current.design.promptFamily,
            promptStyle = designObj?.optString("promptStyle")?.let { ControllerPromptStyles.clean(it) } ?: current.design.promptStyle,
            appIndexLayout = designObj?.optString("appIndexLayout")?.let { AppIndexLayouts.clean(it) } ?: current.design.appIndexLayout,
            appIndexShowIcons = designObj?.optBoolean("appIndexShowIcons", current.design.appIndexShowIcons) ?: current.design.appIndexShowIcons,
            gridColumns = designObj?.optString("gridColumns")?.let { GridColumns.clean(it) } ?: current.design.gridColumns,
            glassIcons = designObj?.optBoolean("glassIcons", current.design.glassIcons) ?: current.design.glassIcons,
            glassIconLayer = designObj?.optString("glassIconLayer")?.let { GlassIconLayers.clean(it) } ?: current.design.glassIconLayer,
            glassIconColor = designObj?.optString("glassIconColor")?.let { GlassIconColors.clean(it) } ?: current.design.glassIconColor,
            glassIconOverrides = designObj?.optJSONObject("glassIconOverrides")?.let { glassOverridesFromJson(it) } ?: current.design.glassIconOverrides,
            hideTitles = designObj?.optBoolean("hideTitles", current.design.hideTitles) ?: current.design.hideTitles,
            hideSubtitles = designObj?.optBoolean("hideSubtitles", current.design.hideSubtitles) ?: current.design.hideSubtitles,
            hideControllerHelp = designObj?.optBoolean("hideControllerHelp", current.design.hideControllerHelp) ?: current.design.hideControllerHelp,
            hideStatusLabels = designObj?.optBoolean("hideStatusLabels", current.design.hideStatusLabels) ?: current.design.hideStatusLabels,
            hideAppNames = designObj?.optBoolean("hideAppNames", current.design.hideAppNames) ?: current.design.hideAppNames,
            textScale = designObj?.optDouble("textScale", Double.NaN)?.takeIf { it.isFinite() }
                ?.let { ValueClamp.textScale(it.toFloat()) } ?: current.design.textScale,
            focusRingColor = designObj?.optString("focusRingColor")?.let { FocusRingColors.clean(it) }
                ?: current.design.focusRingColor,
            focusRingWidthDp = designObj?.optDouble("focusRingWidthDp", Double.NaN)?.takeIf { it.isFinite() }
                ?.let { ValueClamp.focusRingWidth(it.toFloat()) } ?: current.design.focusRingWidthDp,
            tabThemes = designObj?.optJSONObject("tabThemes")?.let { TabThemes.decodeObject(it, customThemes) }
                ?: current.design.tabThemes,
            homePageThemes = designObj?.optJSONObject("homePageThemes")?.let { HomePageThemes.decodeObject(it, customThemes) }
                ?: current.design.homePageThemes,
            backgroundCard = designObj?.optBoolean("backgroundCard", current.design.backgroundCard)
                ?: current.design.backgroundCard,
            gameDeck = designObj?.optString("gameDeck")?.let { GameRules.cleanDeck(it) }
                ?: current.design.gameDeck,
            gameFavoritesFirst = designObj?.optBoolean("gameFavoritesFirst", current.design.gameFavoritesFirst)
                ?: current.design.gameFavoritesFirst,
            gameShowAdd = designObj?.optBoolean("gameShowAdd", current.design.gameShowAdd)
                ?: current.design.gameShowAdd,
        )
        prefsEdit.putString(KEY_PRESET, design.preset)
        prefsEdit.putString(KEY_WALL_STYLE, design.wallpaperStyle)
        prefsEdit.putFloat(KEY_WALL_STRENGTH, design.wallpaperStrength)
        prefsEdit.putBoolean(KEY_WALLPAPER_BLUR, design.wallpaperBlur)
        prefsEdit.putString(KEY_ICON_SHAPE, design.iconShape)
        prefsEdit.putString(KEY_EFFECTS, design.effectPreset)
        prefsEdit.putBoolean(KEY_EFFECT_FORCE, design.effectForce)
        prefsEdit.putBoolean(KEY_SUPER_PERFORMANCE, design.superPerformance)
        prefsEdit.putString(KEY_PAGE_TRANSITION_EFFECT, design.pageTransitionEffect)
        prefsEdit.putFloat(KEY_PAGE_TRANSITION_SPEED, design.pageTransitionSpeedMs)
        prefsEdit.putString(KEY_PAGE_TRANSITION_QUALITY, design.pageTransitionQuality)
        prefsEdit.putString(KEY_PROMPT_FAMILY, design.promptFamily)
        prefsEdit.putString(KEY_PROMPT_STYLE, design.promptStyle)
        prefsEdit.putString(KEY_APP_INDEX_LAYOUT, design.appIndexLayout)
        prefsEdit.putBoolean(KEY_APP_INDEX_ICONS, design.appIndexShowIcons)
        prefsEdit.putString(KEY_GRID_COLUMNS, design.gridColumns.toString())
        prefsEdit.putBoolean(KEY_GLASS_ICONS, design.glassIcons)
        prefsEdit.putString(KEY_GLASS_LAYER, design.glassIconLayer)
        prefsEdit.putString(KEY_GLASS_COLOR, design.glassIconColor)
        prefsEdit.putString(KEY_GLASS_OVERRIDES, glassOverridesToJson(design.glassIconOverrides).toString())
        prefsEdit.putBoolean(KEY_CLEAN_TITLES, design.hideTitles)
        prefsEdit.putBoolean(KEY_CLEAN_SUBTITLES, design.hideSubtitles)
        prefsEdit.putBoolean(KEY_CLEAN_HELP, design.hideControllerHelp)
        prefsEdit.putBoolean(KEY_CLEAN_STATUS, design.hideStatusLabels)
        prefsEdit.putBoolean(KEY_CLEAN_APP_NAMES, design.hideAppNames)
        prefsEdit.putFloat(KEY_TEXT_SCALE, design.textScale)
        prefsEdit.putString(KEY_FOCUS_COLOR, design.focusRingColor)
        prefsEdit.putFloat(KEY_FOCUS_WIDTH, design.focusRingWidthDp)
        prefsEdit.putString(KEY_TAB_THEMES, TabThemes.encodePrefs(design.tabThemes))
        prefsEdit.putString(KEY_HOME_PAGE_THEMES, HomePageThemes.encodePrefs(design.homePageThemes))
        prefsEdit.putBoolean(KEY_WINDOW_CARD, design.backgroundCard)
        prefsEdit.putString(KEY_GAME_DECK, design.gameDeck)
        prefsEdit.putBoolean(KEY_GAME_FAV_FIRST, design.gameFavoritesFirst)
        prefsEdit.putBoolean(KEY_GAME_SHOW_ADD, design.gameShowAdd)

        val geoObj = settings.optJSONObject("geometry")
        if (geoObj != null) {
            val geo = current.geometry
            fun read(key: String, fallback: Float, clamp: (Float) -> Float): Float {
                val raw = geoObj.optDouble(key, Double.NaN)
                return if (raw.isFinite()) clamp(raw.toFloat()) else fallback
            }
            prefsEdit.putFloat(KEY_GEO_RADIUS, read("cardRadiusDp", geo.cardRadiusDp, ValueClamp::cardRadius))
            prefsEdit.putFloat(KEY_GEO_GAP, read("gridGapDp", geo.gridGapDp, ValueClamp::gridGap))
            prefsEdit.putFloat(KEY_GEO_GLASS, read("glassOpacity", geo.glassOpacity, ValueClamp::glassOpacity))
            prefsEdit.putFloat(KEY_GEO_BLUR, read("glassBlur", geo.glassBlur, ValueClamp::glassBlur))
            prefsEdit.putFloat(KEY_GEO_TINT, read("glassTint", geo.glassTint, ValueClamp::glassTint))
            prefsEdit.putFloat(KEY_GEO_MAIN_OPACITY, read("mainCardOpacity", geo.mainCardOpacity, ValueClamp::mainCardOpacity))
            prefsEdit.putFloat(KEY_GEO_MAIN_BLUR, read("mainCardBlur", geo.mainCardBlur, ValueClamp::mainCardBlur))
            prefsEdit.putFloat(KEY_GEO_BORDER, read("borderWidthDp", geo.borderWidthDp, ValueClamp::borderWidth))
            prefsEdit.putFloat(KEY_GEO_SHADOW, read("shadowScale", geo.shadowScale, ValueClamp::shadowScale))
            val dockMode = geoObj.optString("dockMode", "")
            if (dockMode == LynGeometry.DOCK_BOTTOM_SPLIT || dockMode == LynGeometry.DOCK_RAIL_LEFT) {
                prefsEdit.putString(KEY_GEO_DOCK, dockMode)
            }
        }
        val dockObj = settings.optJSONObject("dock")
        val dockOrder = dockObj?.optJSONArray("order")?.let { arr ->
            val list = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "")
                if (id.isNotBlank()) list.add(id)
            }
            DockSettings.cleanOrder(list)
        } ?: current.dockOrder
        val dockHidden = dockObj?.optJSONArray("hidden")?.let { arr ->
            val set = LinkedHashSet<String>()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "")
                if (id.isNotBlank()) set.add(id)
            }
            DockSettings.cleanHidden(set)
        } ?: current.dockHidden
        val dockIconDp = dockObj?.optDouble("iconDp", Double.NaN)?.takeIf { it.isFinite() }
            ?.let { DockSettings.cleanIcon(it.toFloat()) } ?: current.dockIconDp
        prefsEdit.putString(KEY_DOCK_ORDER, dockOrder.joinToString(","))
        prefsEdit.putString(KEY_DOCK_HIDDEN, dockHidden.joinToString(","))
        prefsEdit.putFloat(KEY_DOCK_ICON, dockIconDp)
        val legacyBentoObj = settings.optJSONObject("bento")
        val legacyBento = if (legacyBentoObj != null) BentoLayouts.decode(legacyBentoObj) else emptyMap()
        val pagesObj = settings.optJSONObject("homePages")
        val homePages = if (pagesObj != null || legacyBentoObj != null) {
            val decoded = BentoPages.decode(pagesObj, legacyBento)
            prefsEdit.putString(KEY_HOME_PAGES, BentoPages.encode(decoded).toString())
            prefsEdit.putString(KEY_BENTO, BentoLayouts.encode(BentoPages.firstPages(decoded)).toString())
            prefsEdit.remove(KEY_HOME_PAGE_INDEX)
            decoded
        } else {
            current.homePages
        }
        val pageIndexObj = settings.optJSONObject("homePageIndex")
        val decodedPageIndex = if (pageIndexObj != null) {
            val out = LinkedHashMap<String, Int>()
            BentoLayouts.VARIANTS.forEach { variant ->
                if (pageIndexObj.has(variant)) {
                    val last = (homePages[variant]?.lastIndex ?: 0).coerceAtLeast(0)
                    out[variant] = pageIndexObj.optInt(variant, 0).coerceIn(0, last)
                }
            }
            out
        } else null
        val homePageIndex = if (decodedPageIndex != null) {
            val idxObj = JSONObject()
            BentoLayouts.VARIANTS.forEach { variant -> decodedPageIndex[variant]?.let { idxObj.put(variant, it) } }
            prefsEdit.putString(KEY_HOME_PAGE_INDEX, idxObj.toString())
            decodedPageIndex
        } else if (pagesObj != null || legacyBentoObj != null) {
            prefsEdit.remove(KEY_HOME_PAGE_INDEX)
            emptyMap()
        } else current.homePageIndex
        val homeOrientation = settings.optString("homeOrientation", "")
            ?.takeIf { it.isNotBlank() }
            ?.let { HomeOrientations.clean(it) } ?: current.homeOrientation
        prefsEdit.putString(KEY_HOME_ORIENTATION, homeOrientation)
        val keyMappingObj = settings.optJSONObject("keyMapping")
        val keyMappings = if (keyMappingObj != null) {
            val decoded = KeyMappingsCodec.decode(keyMappingObj)
            prefsEdit.putString(KEY_KEYMAP, KeyMappingsCodec.encodePrefsRaw(decoded))
            decoded
        } else {
            current.keyMappings
        }
        val waveObj = settings.optJSONObject("mediaWave")
        val waveEnabled = waveObj?.optBoolean("enabled", control.mediaWaveEnabled) ?: control.mediaWaveEnabled
        val waveStyle = waveObj?.optString("style")?.let { MediaWaves.cleanStyle(it) } ?: control.mediaWaveStyle
        val waveColor = waveObj?.optString("color")?.let { MediaWaves.cleanColor(it) } ?: control.mediaWaveColor
        val waveSpeed = waveObj?.optDouble("speed", Double.NaN)?.takeIf { it.isFinite() }
            ?.let { MediaWaves.cleanSpeed(it.toFloat()) } ?: control.mediaWaveSpeed
        val waveHeight = waveObj?.optDouble("height", Double.NaN)?.takeIf { it.isFinite() }
            ?.let { MediaWaves.cleanHeight(it.toFloat()) } ?: control.mediaWaveHeight
        prefsEdit.putBoolean(KEY_WAVE_ENABLED, waveEnabled)
        prefsEdit.putString(KEY_WAVE_STYLE, waveStyle)
        prefsEdit.putString(KEY_WAVE_COLOR, waveColor)
        prefsEdit.putFloat(KEY_WAVE_SPEED, waveSpeed)
        prefsEdit.putFloat(KEY_WAVE_HEIGHT, waveHeight)
        val heroObj = settings.optJSONObject("heroArts")
        val heroArts = if (heroObj != null) {
            val decoded = HeroArts.decode(heroObj).filterValues { path ->
                File(path).isFile && File(path).parentFile == appContext.filesDir
            }
            prefsEdit.putString(KEY_HERO_ARTS, HeroArts.encode(decoded).toString())
            decoded
        } else {
            current.heroArts
        }
        val appsObj = settings.optJSONObject("apps")
        val appOverrides = if (appsObj != null) {
            val decoded = AppOverrides.decode(appsObj)
            prefsEdit.putString(KEY_APPS, AppOverrides.encode(decoded).toString())
            decoded
        } else {
            current.appOverrides
        }
        val introObj = settings.optJSONObject("gameIntro")
        val gameIntro = if (introObj != null) {
            val cur = current.gameIntro
            val enabled = introObj.optBoolean("enabled", cur.enabled)
            val effect = GameIntroEffects.clean(introObj.optString("effect", cur.effect))
            val color = ThemeProfiles.parseColor(introObj.optString("color", "")) ?: cur.color
            val speed = introObj.optDouble("speed", Double.NaN).takeIf { it.isFinite() }
                ?.let { ValueClamp.introSpeed(it.toFloat()) } ?: cur.speed
            val angle = introObj.optDouble("angleDeg", Double.NaN).takeIf { it.isFinite() }
                ?.let { ValueClamp.introAngle(it.toFloat()) } ?: cur.angleDeg
            // The video file stays on this phone. Import keeps the local video if one exists.
            val video = cur.videoPath?.takeIf { File(it).isFile }
            prefsEdit.putBoolean(KEY_INTRO_ENABLED, enabled)
            prefsEdit.putString(KEY_INTRO_EFFECT, effect)
            prefsEdit.putString(KEY_INTRO_COLOR, ThemeProfiles.hex(color))
            prefsEdit.putFloat(KEY_INTRO_SPEED, speed)
            prefsEdit.putFloat(KEY_INTRO_ANGLE, angle)
            LynGameIntro(
                enabled = enabled,
                effect = effect,
                color = color,
                speed = speed,
                angleDeg = angle,
                videoPath = video,
            )
        } else {
            current.gameIntro
        }
        val cyberObj = settings.optJSONObject("cyberGlass")
        val cyberGlass = if (cyberObj != null) {
            val decoded = CyberGlassSettings.decode(cyberObj.toString())
            if (decoded == CyberGlassSettings.DEFAULT) {
                prefsEdit.remove(KEY_CYBER_GLASS)
            } else {
                prefsEdit.putString(KEY_CYBER_GLASS, CyberGlassSettings.encode(decoded))
            }
            decoded
        } else current.cyberGlass
        val desktopObj = settings.optJSONObject("desktop")
        val desktopState: DesktopUiState? = if (desktopObj != null) {
            val cur = current.desktop
            val dockPins = if (desktopObj.has("dockPins")) {
                desktopObj.optJSONArray("dockPins")?.let { arr ->
                    DesktopSettings.decodeKeyList(arr.toString(), DesktopSettings.MAX_DOCK)
                }
            } else cur.dockPins
            val dockFolders = if (desktopObj.has("dockFolders")) {
                DesktopSettings.decodeDockFolders(desktopObj.optJSONArray("dockFolders")?.toString())
            } else cur.dockFolders
            val recents = if (desktopObj.has("recents")) {
                DesktopSettings.decodeKeyList(
                    desktopObj.optJSONArray("recents")?.toString(),
                    DesktopSettings.MAX_DOCK,
                ) ?: emptyList()
            } else cur.recents
            val grid = if (desktopObj.has("grid")) {
                desktopObj.optJSONArray("grid")?.let { arr -> DesktopSettings.decodeGrid(arr.toString()) }
            } else cur.grid
            val gridColumns = if (desktopObj.has("gridColumns")) {
                DesktopSettings.cleanGridColumns(desktopObj.optInt("gridColumns", cur.gridColumns))
            } else {
                cur.gridColumns
            }
            val layoutLocked = desktopObj.optBoolean("layoutLocked", cur.layoutLocked)
            val windows = if (desktopObj.has("windows")) {
                DesktopWindows.decode(desktopObj.optJSONArray("windows")?.toString())
            } else cur.windows
            val widgets = if (desktopObj.has("widgets")) {
                DesktopWidgets.decode(desktopObj.optJSONArray("widgets")?.toString())
            } else cur.widgets
            val overlayOn = desktopObj.optBoolean("overlayDock", cur.overlayDock) &&
                DesktopExtras.overlayGranted(appContext)
            val usageOn = desktopObj.optBoolean("usageRecents", cur.usageRecents) &&
                DesktopExtras.usageGranted(appContext)
            val freeformOn = desktopObj.optBoolean("freeformBounds", cur.freeformBounds) &&
                DesktopExtras.canSetLaunchBounds(appContext)
            val finderOn = desktopObj.optBoolean("finder", cur.finder)
            val dockBorderOn = desktopObj.optBoolean("dockBorderEnabled", cur.dockBorderEnabled)
            val dockBorderOpacity = (desktopObj.opt("dockBorderOpacity") as? Number)
                ?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0.05f, 1f) ?: cur.dockBorderOpacity
            val dockBackgroundOpacity = (desktopObj.opt("dockBackgroundOpacity") as? Number)
                ?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                ?: if (desktopObj.has("dockBackground")) {
                    if (desktopObj.optBoolean("dockBackground", false)) 1f else 0f
                } else {
                    cur.dockBackgroundOpacity
                }
            val dockTint = if (desktopObj.has("dockTint")) {
                WidgetTints.clean(desktopObj.optString("dockTint", WidgetTints.NONE))
            } else {
                cur.dockTint
            }
            val dockIconScale = (desktopObj.opt("dockIconScale") as? Number)
                ?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0.7f, 1.4f) ?: cur.dockIconScale
            val keys = cleanDesktopKeys(
                desktopObj.optInt("finderKey", cur.finderKey),
                desktopObj.optInt("appsKey", cur.appsKey),
                desktopObj.optInt("panelKey", cur.panelKey),
                desktopObj.optInt("clearRecentsKey", cur.clearRecentsKey),
                desktopObj.optInt("clearOneRecentKey", cur.clearOneRecentKey),
                desktopObj.optInt("radialKey", cur.radialKey),
            )
            val next = cur.copy(
                enabled = desktopObj.optBoolean("enabled", cur.enabled),
                dockPins = dockPins,
                dockFolders = dockFolders,
                recents = recents,
                grid = grid,
                gridColumns = gridColumns,
                layoutLocked = layoutLocked,
                windows = windows,
                widgets = widgets,
                freeformBounds = freeformOn,
                overlayDock = overlayOn,
                usageRecents = usageOn,
                usageRecentPackages = if (usageOn) cur.usageRecentPackages else emptyList(),
                finder = finderOn,
                finderKey = keys.finder,
                appsKey = keys.apps,
                panelKey = keys.panel,
                radialKey = keys.radial,
                clearRecentsKey = keys.clearRecents,
                clearOneRecentKey = keys.clearOneRecent,
                recentCount = DesktopSettings.cleanRecentCount(
                    desktopObj.optInt("recentCount", cur.recentCount),
                ),
                showRecents = desktopObj.optBoolean("showRecents", cur.showRecents),
                navButtons = desktopObj.optBoolean("navButtons", cur.navButtons),
                pileStyle = RecentPileStyles.clean(desktopObj.optString("pileStyle", cur.pileStyle)),
                pileAnimation = desktopObj.optBoolean("pileAnimation", cur.pileAnimation),
                dockBorderEnabled = dockBorderOn,
                dockBorderOpacity = dockBorderOpacity,
                dockBackgroundOpacity = dockBackgroundOpacity,
                dockTint = dockTint,
                dockIconScale = dockIconScale,
                theme = DesktopTheme.clean(desktopObj.optString("theme", cur.theme), customThemes),
            )
            prefsEdit.putBoolean(KEY_DESKTOP_ON, next.enabled)
            if (dockPins == null) {
                prefsEdit.remove(KEY_DESKTOP_DOCK)
            } else {
                prefsEdit.putString(KEY_DESKTOP_DOCK, DesktopSettings.encodeKeyList(dockPins))
            }
            if (dockFolders.isEmpty()) {
                prefsEdit.remove(KEY_DESKTOP_DOCK_FOLDERS)
            } else {
                prefsEdit.putString(KEY_DESKTOP_DOCK_FOLDERS, DesktopSettings.encodeDockFolders(dockFolders))
            }
            prefsEdit.putString(KEY_DESKTOP_RECENTS, DesktopSettings.encodeKeyList(recents))
            if (grid == null) {
                prefsEdit.remove(KEY_DESKTOP_GRID)
            } else {
                prefsEdit.putString(KEY_DESKTOP_GRID, DesktopSettings.encodeGrid(grid))
            }
            if (gridColumns == DesktopSettings.AUTO_GRID_COLUMNS) {
                prefsEdit.remove(KEY_DESKTOP_GRID_COLUMNS)
            } else {
                prefsEdit.putInt(KEY_DESKTOP_GRID_COLUMNS, gridColumns)
            }
            prefsEdit.putBoolean(KEY_DESKTOP_LAYOUT_LOCK, layoutLocked)
            prefsEdit.putString(KEY_DESKTOP_WINDOWS, DesktopWindows.encode(windows))
            if (widgets.isEmpty()) {
                prefsEdit.remove(KEY_DESKTOP_WIDGETS)
            } else {
                prefsEdit.putString(KEY_DESKTOP_WIDGETS, DesktopWidgets.encode(widgets))
            }
            prefsEdit.putBoolean(KEY_DESKTOP_FREEFORM, freeformOn)
            prefsEdit.putBoolean(KEY_DESKTOP_OVERLAY, overlayOn)
            prefsEdit.putBoolean(KEY_DESKTOP_USAGE, usageOn)
            prefsEdit.putBoolean(KEY_DESKTOP_FINDER, finderOn)
            prefsEdit.putInt(KEY_DESKTOP_FINDER_KEY, keys.finder)
            prefsEdit.putInt(KEY_DESKTOP_APPS_KEY, keys.apps)
            prefsEdit.putInt(KEY_DESKTOP_PANEL_KEY, keys.panel)
            prefsEdit.putInt(KEY_DESKTOP_RADIAL_KEY, keys.radial)
            prefsEdit.putInt(KEY_DESKTOP_CLEAR_RECENTS_KEY, keys.clearRecents)
            prefsEdit.putInt(KEY_DESKTOP_CLEAR_ONE_RECENT_KEY, keys.clearOneRecent)
            prefsEdit.putInt(KEY_DESKTOP_RECENT_COUNT, next.recentCount)
            prefsEdit.putBoolean(KEY_DESKTOP_SHOW_RECENTS, next.showRecents)
            prefsEdit.putBoolean(KEY_DESKTOP_NAV_BUTTONS, next.navButtons)
            prefsEdit.putString(KEY_DESKTOP_PILE_STYLE, next.pileStyle)
            prefsEdit.putBoolean(KEY_DESKTOP_PILE_ANIMATION, next.pileAnimation)
            prefsEdit.putBoolean(KEY_DESKTOP_DOCK_BORDER, next.dockBorderEnabled)
            prefsEdit.putFloat(KEY_DESKTOP_DOCK_BORDER_OPACITY, next.dockBorderOpacity)
            prefsEdit.putFloat(KEY_DESKTOP_DOCK_OPACITY, next.dockBackgroundOpacity)
            prefsEdit.putString(KEY_DESKTOP_DOCK_TINT, next.dockTint)
            prefsEdit.putFloat(KEY_DESKTOP_DOCK_ICON_SCALE, next.dockIconScale)
            prefsEdit.remove(KEY_DESKTOP_DOCK_BACKGROUND)
            if (next.theme == DesktopTheme.FOLLOW) {
                prefsEdit.remove(KEY_DESKTOP_THEME)
            } else {
                prefsEdit.putString(KEY_DESKTOP_THEME, next.theme)
            }
            next
        } else null
        val decorObj = settings.optJSONObject("decorLayouts")
        val decorLayouts = if (decorObj != null) {
            val decoded = DecorStore.decodeObject(decorObj)
            prefsEdit.putString(KEY_DECOR_LAYOUTS, DecorStore.encode(decoded).toString())
            decoded
        } else {
            current.decorLayouts
        }
        prefsEdit.apply()

        // Web apps were checked by the backup import. Missing block in old backups keeps the current list.
        if (settings.has("webApps")) {
            val webApps = settings.optJSONArray("webApps")?.let { WebApps.parseBackup(it.toString()) }
            if (webApps != null) WebApps.replace(appContext, webApps)
        }

        _controls.value = LauncherControls(
            soundVolume = volume,
            hapticsEnabled = haptics,
            soundStyle = soundStyle,
            mediaWaveEnabled = waveEnabled,
            mediaWaveStyle = waveStyle,
            mediaWaveColor = waveColor,
            mediaWaveSpeed = waveSpeed,
            mediaWaveHeight = waveHeight,
        )
        _uiState.update {
            it.copy(
                theme = it.theme.copy(design = design, customThemes = customThemes),
                home = it.home.copy(
                    homePages = homePages,
                    homePageIndex = homePageIndex,
                    homeOrientation = homeOrientation,
                    heroArts = heroArts,
                ),
                keyMappings = keyMappings,
                artVersion = it.artVersion + 1,
                appOverrides = appOverrides,
                gameIntro = gameIntro,
                dock = it.dock.copy(order = dockOrder, hidden = dockHidden, iconDp = dockIconDp),
                desktop = desktopState ?: it.desktop,
                cyberGlass = cyberGlass,
                decorLayouts = decorLayouts,
                decorEditMode = false,
                decorSelectedId = null,
            )
        }
        syncCyberAlarms()
        if (desktopState != null) {
            if (desktopState.overlayDock) DesktopDockService.start(appContext) else DesktopDockService.stop(appContext)
            if (desktopState.usageRecents) refreshUsageRecents()
        }
    }

    /** Cleans restored desktop shortcut keys and resolves clashes like the saved-key reader. */
    private fun cleanDesktopKeys(
        finderRaw: Int,
        appsRaw: Int,
        panelRaw: Int,
        clearRaw: Int,
        clearOneRaw: Int,
        radialRaw: Int,
    ): DesktopShortcutKeys {
        val keys = cleanDesktopShortcutKeys(listOf(finderRaw, appsRaw, panelRaw, clearRaw, clearOneRaw, radialRaw))
        return DesktopShortcutKeys(keys[0], keys[1], keys[2], keys[3], keys[4], keys[5])
    }

    private fun readPageIndex(): Map<String, Int> {
        val raw = prefs.getString(KEY_HOME_PAGE_INDEX, null) ?: return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = LinkedHashMap<String, Int>()
        BentoLayouts.VARIANTS.forEach { variant ->
            if (obj.has(variant)) out[variant] = obj.optInt(variant, 0).coerceAtLeast(0)
        }
        return out
    }

    private fun readDesign(
        loaded: LoadedPacks,
        customThemes: List<CustomTheme> = ThemeProfiles.decodePrefs(prefs.getString(KEY_THEMES, null)),
    ): LynDesign {
        val defaults = loaded.defaultDesign
        val fallback = LynPalettes.cleanPreset(defaults.preset)
        return LynDesign(
            preset = ThemeProfiles.cleanSelectedId(prefs.getString(KEY_PRESET, null), customThemes, fallback),
            wallpaperStyle = WallpaperStyles.clean(prefs.getString(KEY_WALL_STYLE, null) ?: defaults.wallpaperStyle),
            wallpaperStrength = prefFloat(KEY_WALL_STRENGTH, defaults.wallpaperStrength)
                .let { if (it.isFinite()) ValueClamp.wallpaperStrength(it) else defaults.wallpaperStrength },
            wallpaperBlur = prefs.getBoolean(KEY_WALLPAPER_BLUR, defaults.wallpaperBlur),
            iconShape = IconShapes.clean(prefs.getString(KEY_ICON_SHAPE, null) ?: defaults.iconShape),
            effectPreset = EffectPresets.clean(prefs.getString(KEY_EFFECTS, null) ?: defaults.effectPreset),
            effectForce = prefs.getBoolean(KEY_EFFECT_FORCE, false),
            superPerformance = prefs.getBoolean(KEY_SUPER_PERFORMANCE, false),
            pageTransitionEffect = PageTransitions.cleanEffect(prefs.getString(KEY_PAGE_TRANSITION_EFFECT, null)),
            pageTransitionSpeedMs = PageTransitions.cleanSpeed(prefFloat(KEY_PAGE_TRANSITION_SPEED, PageTransitions.DEFAULT_SPEED_MS)),
            pageTransitionQuality = PageTransitions.cleanQuality(prefs.getString(KEY_PAGE_TRANSITION_QUALITY, null)),
            promptFamily = ControllerPromptFamilies.clean(prefs.getString(KEY_PROMPT_FAMILY, null) ?: defaults.promptFamily),
            promptStyle = ControllerPromptStyles.clean(prefs.getString(KEY_PROMPT_STYLE, null) ?: defaults.promptStyle),
            appIndexLayout = AppIndexLayouts.clean(prefs.getString(KEY_APP_INDEX_LAYOUT, null)),
            appIndexShowIcons = prefs.getBoolean(KEY_APP_INDEX_ICONS, true),
            gridColumns = GridColumns.clean(prefs.getString(KEY_GRID_COLUMNS, null)),
            glassIcons = prefs.getBoolean(KEY_GLASS_ICONS, false),
            glassIconLayer = GlassIconLayers.clean(prefs.getString(KEY_GLASS_LAYER, null)),
            glassIconColor = GlassIconColors.clean(prefs.getString(KEY_GLASS_COLOR, null)),
            glassIconOverrides = readGlassOverrides(),
            hideTitles = prefs.getBoolean(KEY_CLEAN_TITLES, false),
            hideSubtitles = prefs.getBoolean(KEY_CLEAN_SUBTITLES, false),
            hideControllerHelp = prefs.getBoolean(KEY_CLEAN_HELP, false),
            hideStatusLabels = prefs.getBoolean(KEY_CLEAN_STATUS, false),
            hideAppNames = prefs.getBoolean(KEY_CLEAN_APP_NAMES, false),
            textScale = ValueClamp.textScale(prefFloat(KEY_TEXT_SCALE, defaults.textScale)),
            focusRingColor = FocusRingColors.clean(prefs.getString(KEY_FOCUS_COLOR, null) ?: defaults.focusRingColor),
            focusRingWidthDp = ValueClamp.focusRingWidth(prefFloat(KEY_FOCUS_WIDTH, defaults.focusRingWidthDp)),
            tabThemes = TabThemes.decodePrefs(prefs.getString(KEY_TAB_THEMES, null), customThemes),
            homePageThemes = HomePageThemes.decodePrefs(prefs.getString(KEY_HOME_PAGE_THEMES, null), customThemes),
            backgroundCard = prefs.getBoolean(KEY_WINDOW_CARD, true),
            gameDeck = GameRules.cleanDeck(prefs.getString(KEY_GAME_DECK, null)),
            gameFavoritesFirst = prefs.getBoolean(KEY_GAME_FAV_FIRST, false),
            gameShowAdd = prefs.getBoolean(KEY_GAME_SHOW_ADD, true),
        )
    }

    private fun readGameIntro(): LynGameIntro {
        val video = prefs.getString(KEY_INTRO_VIDEO, null)?.takeIf { File(it).isFile }
        return LynGameIntro(
            enabled = prefs.getBoolean(KEY_INTRO_ENABLED, true),
            effect = GameIntroEffects.clean(prefs.getString(KEY_INTRO_EFFECT, null)),
            color = ThemeProfiles.parseColor(prefs.getString(KEY_INTRO_COLOR, null)) ?: GameIntroColors.DEFAULT,
            speed = ValueClamp.introSpeed(prefFloat(KEY_INTRO_SPEED, 1f)),
            angleDeg = ValueClamp.introAngle(prefFloat(KEY_INTRO_ANGLE, 0f)),
            videoPath = video,
        )
    }

    private fun readGeometry(loaded: LoadedPacks): LynGeometry {
        val base = loaded.geometry
        val savedDock = prefs.getString(KEY_GEO_DOCK, null)
        val dockMode = when (savedDock) {
            LynGeometry.DOCK_BOTTOM_SPLIT, LynGeometry.DOCK_RAIL_LEFT -> savedDock
            else -> base.dockMode
        }
        return base.copy(
            cardRadiusDp = ValueClamp.cardRadius(prefFloat(KEY_GEO_RADIUS, base.cardRadiusDp)),
            gridGapDp = ValueClamp.gridGap(prefFloat(KEY_GEO_GAP, base.gridGapDp)),
            glassOpacity = ValueClamp.glassOpacity(prefFloat(KEY_GEO_GLASS, base.glassOpacity)),
            glassBlur = ValueClamp.glassBlur(prefFloat(KEY_GEO_BLUR, base.glassBlur)),
            glassTint = ValueClamp.glassTint(prefFloat(KEY_GEO_TINT, base.glassTint)),
            mainCardOpacity = ValueClamp.mainCardOpacity(prefFloat(KEY_GEO_MAIN_OPACITY, base.mainCardOpacity)),
            mainCardBlur = ValueClamp.mainCardBlur(prefFloat(KEY_GEO_MAIN_BLUR, base.mainCardBlur)),
            borderWidthDp = ValueClamp.borderWidth(prefFloat(KEY_GEO_BORDER, base.borderWidthDp)),
            shadowScale = ValueClamp.shadowScale(prefFloat(KEY_GEO_SHADOW, base.shadowScale)),
            dockMode = dockMode,
        )
    }

    private fun readGlassOverrides(): Map<String, String> {
        val raw = prefs.getString(KEY_GLASS_OVERRIDES, null) ?: return emptyMap()
        return runCatching { glassOverridesFromJson(JSONObject(raw)) }.getOrDefault(emptyMap())
    }

    private fun prefFloat(key: String, default: Float): Float {
        if (!prefs.contains(key)) return default
        val value = prefs.getFloat(key, default)
        return if (value.isFinite()) value else default
    }

    private fun clearDesignOverrides() {
        prefs.edit()
            .remove(KEY_PRESET)
            .remove(KEY_WALL_STYLE)
            .remove(KEY_WALL_STRENGTH)
            .remove(KEY_WALLPAPER_BLUR)
            .remove(KEY_ICON_SHAPE)
            .remove(KEY_EFFECTS)
            .remove(KEY_PROMPT_FAMILY)
            .remove(KEY_PROMPT_STYLE)
            .remove(KEY_APP_INDEX_LAYOUT)
            .remove(KEY_APP_INDEX_ICONS)
            .remove(KEY_GLASS_ICONS)
            .remove(KEY_GLASS_LAYER)
            .remove(KEY_GLASS_COLOR)
            .remove(KEY_GLASS_OVERRIDES)
            .remove(KEY_CLEAN_TITLES)
            .remove(KEY_CLEAN_SUBTITLES)
            .remove(KEY_CLEAN_HELP)
            .remove(KEY_CLEAN_STATUS)
            .remove(KEY_CLEAN_APP_NAMES)
            .remove(KEY_TEXT_SCALE)
            .remove(KEY_FOCUS_COLOR)
            .remove(KEY_FOCUS_WIDTH)
            .remove(KEY_TAB_THEMES)
            .remove(KEY_HOME_PAGE_THEMES)
            .remove(KEY_WINDOW_CARD)
            .remove(KEY_GAME_DECK)
            .remove(KEY_GAME_FAV_FIRST)
            .remove(KEY_GAME_SHOW_ADD)
            .remove(KEY_GEO_RADIUS)
            .remove(KEY_GEO_GAP)
            .remove(KEY_GEO_GLASS)
            .remove(KEY_GEO_BLUR)
            .remove(KEY_GEO_TINT)
            .remove(KEY_GEO_MAIN_OPACITY)
            .remove(KEY_GEO_MAIN_BLUR)
            .remove(KEY_GEO_BORDER)
            .remove(KEY_GEO_SHADOW)
            .remove(KEY_GEO_DOCK)
            .remove(KEY_DOCK_ORDER)
            .remove(KEY_DOCK_HIDDEN)
            .remove(KEY_DOCK_ICON)
            .remove(KEY_EFFECT_FORCE)
            .apply()
    }

    private fun publish(
        loaded: LoadedPacks,
        design: LynDesign,
        message: String? = _uiState.value.message,
        status: List<PackFileStatus> = _uiState.value.packFiles,
        customThemes: List<CustomTheme> = _uiState.value.customThemes,
    ) {
        // New icon rules change the icon cache key, so drop old bitmaps when rules change.
        if (PackIconRules.set(loaded.icons)) clearAppIconCaches()
        _uiState.update {
            it.copy(
                theme = it.theme.copy(
                    palette = ThemeProfiles.paletteFor(design.preset, loaded.palette, customThemes, systemDark()),
                    packPalette = loaded.palette,
                    geometry = readGeometry(loaded),
                    cardOverrides = if (design.preset == LynPalettes.PACK) loaded.cardOverrides else emptyMap(),
                    design = design,
                    customThemes = customThemes,
                ),
                home = it.home.copy(folders = loaded.folders),
                dock = it.dock.copy(
                    pins = loaded.dockPins,
                    order = DockSettings.cleanOrder(it.dockOrder),
                    hidden = DockSettings.cleanHidden(it.dockHidden),
                    iconDp = DockSettings.cleanIcon(it.dockIconDp),
                ),
                packApps = loaded.appRules,
                packIcons = loaded.icons,
                packSource = if (loaded.imported) "IMPORTED PACK" else "BUILT-IN PACK",
                packFiles = status,
                message = message,
            )
        }
    }

    override fun onCleared() {
        feedback.release()
        super.onCleared()
    }

    private companion object {
        const val KEY_VOLUME = "sound_volume"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_SOUND_STYLE = "sound_style"
        const val KEY_ART = "art_path"
        const val KEY_HERO_ARTS = "hero_art_paths"
        const val KEY_WALLPAPER = "wallpaper_path"
        const val KEY_BENTO = "bento_layouts"
        const val KEY_HOME_PAGES = "home_pages_v2"
        const val KEY_HOME_PAGE_INDEX = "home_page_index"
        const val KEY_HOME_ORIENTATION = "home_scroll_orientation"
        const val KEY_KEYMAP = "controller_key_mapping"
        const val KEY_APPS = "app_overrides"
        const val KEY_THEMES = "custom_themes"
        const val KEY_PRESET = "design_preset"
        const val KEY_WALL_STYLE = "design_wallpaper_style"
        const val KEY_WALL_STRENGTH = "design_wallpaper_strength"
        const val KEY_WALLPAPER_BLUR = "design_wallpaper_blur"
        const val KEY_ICON_SHAPE = "design_icon_shape"
        const val KEY_EFFECTS = "design_effect_preset"
        const val KEY_EFFECT_FORCE = "design_effect_force"
        const val KEY_SUPER_PERFORMANCE = "design_super_performance"
        const val KEY_PAGE_TRANSITION_EFFECT = "page_transition_effect"
        const val KEY_PAGE_TRANSITION_SPEED = "page_transition_speed"
        const val KEY_PAGE_TRANSITION_QUALITY = "page_transition_quality"
        const val KEY_PROMPT_FAMILY = "controller_prompt_family"
        const val KEY_PROMPT_STYLE = "controller_prompt_style"
        const val KEY_APP_INDEX_LAYOUT = "app_index_layout"
        const val KEY_APP_INDEX_ICONS = "app_index_show_icons"
        const val KEY_GRID_COLUMNS = "grid_columns"
        const val KEY_GLASS_ICONS = "glass_icons_enabled"
        const val KEY_GLASS_LAYER = "glass_icon_layer"
        const val KEY_GLASS_COLOR = "glass_icon_color"
        const val KEY_GLASS_OVERRIDES = "glass_icon_overrides"
        const val KEY_CLEAN_TITLES = "clean_hide_titles"
        const val KEY_CLEAN_SUBTITLES = "clean_hide_subtitles"
        const val KEY_CLEAN_HELP = "clean_hide_controller_help"
        const val KEY_CLEAN_STATUS = "clean_hide_status_labels"
        const val KEY_CLEAN_APP_NAMES = "clean_hide_app_names"
        const val KEY_TEXT_SCALE = "design_text_scale"
        const val KEY_FOCUS_COLOR = "design_focus_ring_color"
        const val KEY_FOCUS_WIDTH = "design_focus_ring_width"
        const val KEY_TAB_THEMES = "design_tab_themes"
        const val KEY_HOME_PAGE_THEMES = "design_home_page_themes"
        const val KEY_WINDOW_CARD = "design_background_card"
        const val KEY_GAME_DECK = "game_deck_start"
        const val KEY_GAME_FAV_FIRST = "game_favorites_first"
        const val KEY_GAME_SHOW_ADD = "game_show_add_tile"
        const val KEY_GEO_RADIUS = "geo_card_radius"
        const val KEY_GEO_GAP = "geo_grid_gap"
        const val KEY_GEO_GLASS = "geo_glass_opacity"
        const val KEY_GEO_BLUR = "geo_glass_blur"
        const val KEY_GEO_TINT = "geo_glass_tint"
        const val KEY_GEO_MAIN_OPACITY = "geo_main_card_opacity"
        const val KEY_GEO_MAIN_BLUR = "geo_main_card_blur"
        const val KEY_GEO_BORDER = "geo_border_width"
        const val KEY_GEO_SHADOW = "geo_shadow_scale"
        const val KEY_GEO_DOCK = "geo_dock_mode"
        const val KEY_DOCK_ORDER = "dock_order"
        const val KEY_DOCK_HIDDEN = "dock_hidden"
        const val KEY_DOCK_ICON = "dock_icon_dp"
        const val KEY_DESKTOP_ON = "desktop_mode_on"
        const val KEY_DESKTOP_DOCK = "desktop_dock_pins"
        const val KEY_DESKTOP_DOCK_FOLDERS = "desktop_dock_folders"
        const val KEY_DESKTOP_RECENTS = "desktop_recent_apps"
        const val KEY_DESKTOP_GRID = "desktop_grid_items"
        const val KEY_DESKTOP_GRID_COLUMNS = "desktop_grid_columns"
        const val KEY_DESKTOP_LAYOUT_LOCK = "desktop_layout_lock"
        const val KEY_DESKTOP_WINDOWS = "desktop_windows"
        const val KEY_DESKTOP_WIDGETS = "desktop_widgets"
        const val KEY_DESKTOP_FREEFORM = "desktop_freeform_bounds"
        const val KEY_DESKTOP_OVERLAY = "desktop_overlay_dock"
        const val KEY_DESKTOP_USAGE = "desktop_usage_recents"
        const val KEY_DESKTOP_FINDER = "desktop_finder"
        const val KEY_DESKTOP_FINDER_KEY = "desktop_finder_key"
        const val KEY_DESKTOP_APPS_KEY = "desktop_apps_key"
        const val KEY_DESKTOP_PANEL_KEY = "desktop_panel_key"
        const val KEY_DESKTOP_RADIAL_KEY = "desktop_radial_key"
        const val KEY_DESKTOP_CLEAR_RECENTS_KEY = "desktop_clear_recents_key"
        const val KEY_DESKTOP_CLEAR_ONE_RECENT_KEY = "desktop_clear_one_recent_key"
        const val KEY_DESKTOP_RECENT_COUNT = "desktop_recent_count"
        const val KEY_DESKTOP_SHOW_RECENTS = "desktop_show_recents"
        const val KEY_DESKTOP_NAV_BUTTONS = "desktop_nav_buttons"
        const val KEY_DESKTOP_PILE_STYLE = "desktop_pile_style"
        const val KEY_DESKTOP_PILE_ANIMATION = "desktop_pile_animation"
        const val KEY_DESKTOP_DOCK_BORDER = "desktop_dock_border"
        const val KEY_DESKTOP_DOCK_BORDER_OPACITY = "desktop_dock_border_opacity"
        /** Old on/off dock background flag. Read only to migrate saved data. */
        const val KEY_DESKTOP_DOCK_BACKGROUND = "desktop_dock_background"
        const val KEY_DESKTOP_DOCK_OPACITY = "desktop_dock_opacity"
        const val KEY_DESKTOP_DOCK_TINT = "desktop_dock_tint"
        const val KEY_DESKTOP_DOCK_ICON_SCALE = "desktop_dock_icon_scale"
        const val KEY_DESKTOP_USAGE_CLEARED_AT = "desktop_usage_cleared_at"
        const val KEY_DESKTOP_HIDDEN_USAGE = "desktop_hidden_usage"
        const val KEY_DESKTOP_USAGE_HIDDEN_AT = "desktop_usage_hidden_at"
        const val KEY_DESKTOP_THEME = "desktop_theme"
        const val KEY_DECOR_LAYOUTS = "decor_layouts_v1"
        const val KEY_CYBER_GLASS = "cyber_glass"
        const val KEY_WAVE_ENABLED = "media_wave_enabled"
        const val KEY_WAVE_STYLE = "media_wave_style"
        const val KEY_WAVE_COLOR = "media_wave_color"
        const val KEY_WAVE_SPEED = "media_wave_speed"
        const val KEY_WAVE_HEIGHT = "media_wave_height"
        const val KEY_INTRO_ENABLED = "game_intro_enabled"
        const val KEY_INTRO_EFFECT = "game_intro_effect"
        const val KEY_INTRO_COLOR = "game_intro_color"
        const val KEY_INTRO_SPEED = "game_intro_speed"
        const val KEY_INTRO_ANGLE = "game_intro_angle"
        const val KEY_INTRO_VIDEO = "game_intro_video"
        const val MAX_BACKUP_INPUT_BYTES = 72 * 1024 * 1024
        const val MAX_PROFILE_WALLPAPER_BYTES = 12 * 1024 * 1024
    }
}

private fun glassOverridesToJson(map: Map<String, String>): JSONObject {
    val obj = JSONObject()
    map.forEach { (key, mode) ->
        val clean = GlassIconOverrides.clean(mode)
        if (clean != GlassIconOverrides.DEFAULT) obj.put(key, clean)
    }
    return obj
}

private fun glassOverridesFromJson(obj: JSONObject): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val mode = GlassIconOverrides.clean(obj.optString(key, null))
        if (key.isNotBlank() && mode != GlassIconOverrides.DEFAULT) out[key] = mode
    }
    return out
}
