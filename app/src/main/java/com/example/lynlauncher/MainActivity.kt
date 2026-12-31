package com.example.lynlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.BatteryManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.lynlauncher.cyberglass.LocalCyberGlass
import com.example.lynlauncher.cyberglass.cyberPalette
import com.example.lynlauncher.data.CrashLog
import com.example.lynlauncher.data.LaunchGuard
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.data.WebPinRequest
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.BackupMediaOptions
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.theme.LynTheme
import com.example.lynlauncher.ui.AppListViewModel
import com.example.lynlauncher.ui.BackupPreviewDialog
import com.example.lynlauncher.ui.FirstRunSetupDialog
import com.example.lynlauncher.ui.LauncherViewModel
import com.example.lynlauncher.ui.LaunchRecoveryDialog
import com.example.lynlauncher.ui.LynCommand
import com.example.lynlauncher.ui.LynCommands
import com.example.lynlauncher.ui.MediaViewModel
import com.example.lynlauncher.ui.NowPlayingState
import com.example.lynlauncher.ui.LynShell
import com.example.lynlauncher.ui.PinShortcutDialog
import com.example.lynlauncher.ui.openHomeRole
import com.example.lynlauncher.ui.rememberEffectRuntime
import com.example.lynlauncher.ui.rememberGyroTilt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: AppListViewModel by viewModels()
    private val mediaViewModel: MediaViewModel by viewModels()
    private val launcherViewModel: LauncherViewModel by viewModels()
    private val homeRequests = mutableIntStateOf(0)
    private val command = mutableStateOf<LynCommand?>(null)
    private val commandIds = mutableIntStateOf(0)
    private val pinRequest = mutableStateOf<WebPinRequest?>(null)
    private val pinBusy = mutableStateOf(false)
    private val pinNote = mutableStateOf<String?>(null)
    private val desktopSearchShortcut = mutableIntStateOf(0)
    private val desktopFinderShortcut = mutableIntStateOf(0)
    private val desktopAppsShortcut = mutableIntStateOf(0)
    private val desktopPanelShortcut = mutableIntStateOf(0)
    private val desktopRadialShortcut = mutableIntStateOf(0)
    private val desktopClearRecentsShortcut = mutableIntStateOf(0)
    private val desktopClearOneRecentShortcut = mutableIntStateOf(0)
    private var launchToken = 0L
    private val showRecovery = mutableStateOf(false)
    private val showFirstRun = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Save the last crash, guard this launch, and snapshot the profile before an update changes it.
        CrashLog.install(applicationContext)
        launchToken = LaunchGuard.begin(this)
        showRecovery.value = LaunchGuard.pendingRecovery(this)
        val firstRunPrefs = getSharedPreferences("lyn_prefs", MODE_PRIVATE)
        showFirstRun.value = LaunchGuard.lastVersionCode(this) == 0L &&
            !firstRunPrefs.getBoolean("first_run_setup_done", false)
        launcherViewModel.ensureUpdateSnapshot()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleCommandIntent(intent)
        handlePinIntent(intent)
        setContent {
            LynTerminal(
                viewModel,
                mediaViewModel,
                launcherViewModel,
                homeRequests.intValue,
                command.value,
                commandIds.intValue,
                desktopSearchShortcut.intValue,
                desktopFinderShortcut.intValue,
                desktopAppsShortcut.intValue,
                desktopPanelShortcut.intValue,
                desktopRadialShortcut.intValue,
                desktopClearRecentsShortcut.intValue,
                desktopClearOneRecentShortcut.intValue,
                pinRequest.value,
                pinBusy.value,
                pinNote.value,
                onPinDismiss = { dismissPin() },
                onPinAccept = { acceptPin(it) },
                launchToken = launchToken,
                showRecovery = showRecovery.value,
                onRecoveryDesktop = {
                    LaunchGuard.consumeRecovery(this)
                    showRecovery.value = false
                    launcherViewModel.setDesktopEnabled(true)
                },
                onRecoveryConfig = {
                    LaunchGuard.consumeRecovery(this)
                    showRecovery.value = false
                    command.value = LynCommand(tabId = "config")
                    commandIds.intValue += 1
                },
                onRecoveryShare = { shareCrashLog() },
                onRecoveryDismiss = {
                    LaunchGuard.consumeRecovery(this)
                    showRecovery.value = false
                },
                showFirstRun = showFirstRun.value,
                onFirstRunDone = {
                    getSharedPreferences("lyn_prefs", MODE_PRIVATE)
                        .edit().putBoolean("first_run_setup_done", true).apply()
                    showFirstRun.value = false
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        applyMaxRefreshRate()
    }

    /** Asks for the highest refresh rate mode at the current resolution, so the UI can run at 144 Hz. */
    @Suppress("DEPRECATION")
    private fun applyMaxRefreshRate() {
        runCatching {
            val display = windowManager.defaultDisplay ?: return@runCatching
            val current = display.mode ?: return@runCatching
            val modes = display.supportedModes ?: return@runCatching
            val sameSize = modes.filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }
            val best = (sameSize.ifEmpty { modes.toList() }).maxByOrNull { it.refreshRate } ?: return@runCatching
            if (window.attributes.preferredDisplayModeId != best.modeId) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = best.modeId
                window.attributes = attrs
            }
        }
    }

    /** HOME pressed while LYN is the top app returns to the HOME tab. A lyn:// link runs a command. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeRequests.intValue += 1
        }
        if (handleCommandIntent(intent)) {
            commandIds.intValue += 1
        }
        handlePinIntent(intent)
    }

    /**
     * Desktop search, panel, radial and app finder shortcuts. They run before Compose focus,
     * so they still work after a panel, popup or dialog leaves no focused item behind.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val ui = launcherViewModel.uiState.value
        val desktop = ui.desktop
        if (desktop.enabled && !ui.keyMapTestActive && event.isCtrlPressed && !event.isAltPressed) {
            val search = event.keyCode == KeyEvent.KEYCODE_SPACE
            val finder = desktop.finder && event.keyCode == desktop.finderKey
            val appsKey = event.keyCode == desktop.appsKey
            val panelKey = event.keyCode == desktop.panelKey
            // The radial menu belongs to the Cyber Glass desktop add-on.
            val radialKey = ui.cyberGlass.desktopOn && event.keyCode == desktop.radialKey
            val clearRecentsKey = event.keyCode == desktop.clearRecentsKey
            val clearOneRecentKey = event.keyCode == desktop.clearOneRecentKey
            if (search || finder || appsKey || panelKey || radialKey || clearRecentsKey || clearOneRecentKey) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    when {
                        search -> desktopSearchShortcut.intValue += 1
                        finder -> desktopFinderShortcut.intValue += 1
                        appsKey -> desktopAppsShortcut.intValue += 1
                        panelKey -> desktopPanelShortcut.intValue += 1
                        radialKey -> desktopRadialShortcut.intValue += 1
                        clearRecentsKey -> desktopClearRecentsShortcut.intValue += 1
                        else -> desktopClearOneRecentShortcut.intValue += 1
                    }
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** Reads a lyn:// link, ASSIST or SEARCH intent and keeps it for the shell. */
    private fun handleCommandIntent(intent: Intent?): Boolean {
        val parsed = LynCommands.fromIntent(intent) ?: return false
        command.value = parsed
        return true
    }

    /** Keeps a checked browser pin-shortcut request for the confirm dialog. Bad requests are ignored. */
    private fun handlePinIntent(intent: Intent?) {
        if (intent?.action != LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT) return
        pinBusy.value = false
        pinNote.value = null
        pinRequest.value = WebApps.readPinRequest(this, intent)
    }

    /** Pins the shortcut in Android only after the user taps ADD, then adds it to LYN web apps. */
    private fun acceptPin(request: WebPinRequest) {
        if (pinBusy.value) return
        pinBusy.value = true
        pinNote.value = null
        val appContext = applicationContext
        lifecycleScope.launch {
            val added = withContext(Dispatchers.IO) { request.accept(appContext) }
            pinBusy.value = false
            if (added != null) {
                viewModel.refresh()
                pinNote.value = null
                pinRequest.value = null
            } else {
                pinNote.value = if (request.listFull) {
                    "WEB APP LIMIT REACHED (${WebApps.MAX_APPS}). REMOVE ONE IN CONFIG > WEB APPS FIRST."
                } else {
                    "SHORTCUT NOT ADDED. ALLOW IT AGAIN FROM THE BROWSER, OR TYPE A NAME AND LINK IN CONFIG > WEB APPS."
                }
            }
        }
    }

    /** Closes the confirm dialog without pinning anything. */
    private fun dismissPin() {
        if (pinBusy.value) return
        pinRequest.value = null
        pinNote.value = null
    }

    /** Sends the saved crash text to any app the user picks. */
    private fun shareCrashLog() {
        val log = CrashLog.read(this) ?: return
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "LYN crash log")
            .putExtra(Intent.EXTRA_TEXT, log)
        runCatching { startActivity(Intent.createChooser(send, "Share crash log")) }
    }
}

@Composable
private fun LynTerminal(
    viewModel: AppListViewModel,
    mediaViewModel: MediaViewModel,
    launcherViewModel: LauncherViewModel,
    homeRequest: Int,
    command: LynCommand?,
    commandId: Int,
    desktopSearchShortcut: Int,
    desktopFinderShortcut: Int,
    desktopAppsShortcut: Int,
    desktopPanelShortcut: Int,
    desktopRadialShortcut: Int,
    desktopClearRecentsShortcut: Int,
    desktopClearOneRecentShortcut: Int,
    pinRequest: WebPinRequest?,
    pinBusy: Boolean,
    pinNote: String?,
    onPinDismiss: () -> Unit,
    onPinAccept: (WebPinRequest) -> Unit,
    launchToken: Long,
    showRecovery: Boolean,
    onRecoveryDesktop: () -> Unit,
    onRecoveryConfig: () -> Unit,
    onRecoveryShare: () -> Unit,
    onRecoveryDismiss: () -> Unit,
    showFirstRun: Boolean,
    onFirstRunDone: () -> Unit,
) {
    val context = LocalContext.current
    // The launch is safe once the first frame draws. Mark it before later work can fail.
    LaunchedEffect(launchToken) {
        withFrameNanos { }
        LaunchGuard.markOpened(context, launchToken)
    }
    val launcherState by launcherViewModel.uiState.collectAsStateWithLifecycle()
    val mediaState by mediaViewModel.uiState.collectAsStateWithLifecycle()
    val feedback = launcherViewModel.feedback
    // Saved preset, battery saver/heat fallback and visibility are resolved here.
    val effects = rememberEffectRuntime(
        chosen = launcherState.design.effectPreset,
        forceOverride = launcherState.design.effectForce,
        superPerformance = launcherState.design.superPerformance,
    )
    val gyroTilt = rememberGyroTilt(effects.gyroShine)
    // Follow-system palettes resolve against the live system dark mode.
    val systemDark = isSystemInDarkTheme()
    val palette = remember(
        launcherState.packPalette,
        launcherState.design.preset,
        launcherState.customThemes,
        systemDark,
    ) {
        ThemeProfiles.paletteFor(
            launcherState.design.preset,
            launcherState.packPalette,
            launcherState.customThemes,
            systemDark,
        )
    }

    // The active theme also carries the overall design style (glass, neo-skeuomorphism, flat, outline).
    val themeStyle = remember(launcherState.design.preset, launcherState.customThemes) {
        ThemeProfiles.styleFor(launcherState.design.preset, launcherState.customThemes)
    }


    // Cyber Glass add-on: with the theme toggle on, the palette uses one accent color (default lime).
    // With the toggle off the palette and every screen stay as before.
    val cyberSettings = launcherState.cyberGlass
    // Auto performance: performance mode applies while the battery is low and not charging.
    val lowBattery = rememberLowBattery()
    val effectiveCyber = remember(cyberSettings, lowBattery) {
        if (cyberSettings.autoPerformance && lowBattery) cyberSettings.copy(performance = true) else cyberSettings
    }
    val shownPalette = remember(palette, effectiveCyber.themeOn, effectiveCyber.accent, effectiveCyber.glassColor) {
        if (effectiveCyber.themeOn) {
            cyberPalette(palette, effectiveCyber.accent, glassId = effectiveCyber.glassColor)
        } else {
            palette
        }
    }

    // System pickers. Images are copied inside the launcher, so no storage permission is needed.
    val pickArt = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.onArtPicked(uri)
    }
    val pickPack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.importPack(uri)
    }
    val pickWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.onWallpaperPicked(uri)
    }
    val pickIntroVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.onIntroVideoPicked(uri)
    }
    var pendingExportOptions by remember { mutableStateOf(BackupMediaOptions()) }
    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) launcherViewModel.exportBackup(uri, pendingExportOptions)
    }
    val exportPackDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) launcherViewModel.exportPack(uri)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.importBackup(uri)
    }

    val openArtPicker: (String?) -> Unit = { target ->
        feedback.mediaButton()
        launcherViewModel.beginArtPick(target)
        pickArt.launch(arrayOf("image/*"))
    }
    val openPackPicker: () -> Unit = {
        feedback.dockTap()
        pickPack.launch(arrayOf("*/*"))
    }
    val openWallpaperPicker: () -> Unit = {
        feedback.dockTap()
        pickWallpaper.launch(arrayOf("image/*"))
    }
    val openIntroVideoPicker: () -> Unit = {
        feedback.dockTap()
        pickIntroVideo.launch(arrayOf("video/*"))
    }
    val openBackupExport: (BackupMediaOptions) -> Unit = { options ->
        feedback.dockTap()
        pendingExportOptions = options
        exportBackup.launch("lyn_profile.json")
    }
    val openPackExport: (String) -> Unit = { name ->
        feedback.dockTap()
        launcherViewModel.beginPackExport(name)
        exportPackDoc.launch(name)
    }
    val openBackupImport: () -> Unit = {
        feedback.dockTap()
        importBackup.launch(arrayOf("*/*"))
    }

    val selected = mediaState.selected
    val musicState = if (selected != null) {
        NowPlayingState(
            title = selected.title,
            artist = selected.artist,
            isPlaying = selected.isPlaying,
            hasSession = true,
            artwork = selected.artwork,
            positionMs = selected.positionMs,
            durationMs = selected.durationMs,
        )
    } else {
        NowPlayingState()
    }

    // Pick up package changes, optional desktop permissions and notification access on resume.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
        mediaViewModel.onResume()
        launcherViewModel.refreshDesktopExtras()
    }

    LynTheme(
        palette = shownPalette,
        geometry = launcherState.geometry,
        cardOverrides = launcherState.cardOverrides,
        design = launcherState.design,
        effects = effects,
        gyroTilt = gyroTilt,
        style = themeStyle,
    ) {
        CompositionLocalProvider(
            LocalLynFeedback provides feedback,
            LocalCyberGlass provides effectiveCyber,
        ) {
            LynShell(
                viewModel = viewModel,
                launcherViewModel = launcherViewModel,
                musicState = musicState,
                media = mediaState,
                onPrev = {
                    feedback.mediaButton()
                    mediaViewModel.previous()
                },
                onTogglePlay = {
                    feedback.mediaButton()
                    mediaViewModel.togglePlay()
                },
                onNext = {
                    feedback.mediaButton()
                    mediaViewModel.next()
                },
                onSeek = mediaViewModel::seekToFraction,
                onSelectSession = mediaViewModel::select,
                onSelectMusicApp = mediaViewModel::selectMusicApp,
                onPickArt = openArtPicker,
                onPickWallpaper = openWallpaperPicker,
                onImportPack = openPackPicker,
                onExportBackup = openBackupExport,
                onImportBackup = openBackupImport,
                onPickIntroVideo = openIntroVideoPicker,
                onExportPack = openPackExport,
                homeRequest = homeRequest,
                command = command,
                commandId = commandId,
                searchShortcutTick = desktopSearchShortcut,
                finderShortcutTick = desktopFinderShortcut,
                appsShortcutTick = desktopAppsShortcut,
                panelShortcutTick = desktopPanelShortcut,
                radialShortcutTick = desktopRadialShortcut,
                clearRecentsShortcutTick = desktopClearRecentsShortcut,
                clearOneRecentShortcutTick = desktopClearOneRecentShortcut,
            )
            if (showRecovery) {
                LaunchRecoveryDialog(
                    crashLog = remember { CrashLog.read(context) },
                    onEnableDesktop = onRecoveryDesktop,
                    onOpenConfig = onRecoveryConfig,
                    onShare = onRecoveryShare,
                    onDismiss = onRecoveryDismiss,
                )
            }
            if (showFirstRun && !showRecovery) {
                FirstRunSetupDialog(
                    state = launcherState,
                    viewModel = launcherViewModel,
                    onSetHome = { openHomeRole(context) },
                    onRestoreBackup = {
                        onFirstRunDone()
                        openBackupImport()
                    },
                    onSkip = onFirstRunDone,
                )
            }
            launcherState.backupPreview?.let { preview ->
                BackupPreviewDialog(
                    preview = preview,
                    onCancel = { launcherViewModel.cancelBackupImport() },
                    onConfirm = { launcherViewModel.confirmBackupImport() },
                )
            }
            if (pinRequest != null) {
                PinShortcutDialog(
                    request = pinRequest,
                    busy = pinBusy,
                    note = pinNote,
                    onDismiss = onPinDismiss,
                    onAccept = { onPinAccept(pinRequest) },
                )
            }
        }
    }
}

/** True while the battery is at or below 20% and not charging. Updates with battery broadcasts. */
@Composable
private fun rememberLowBattery(): Boolean {
    val context = LocalContext.current
    var low by remember { mutableStateOf(readLowBattery(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent != null) low = isLowBatteryIntent(intent)
            }
        }
        val sticky = runCatching {
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        if (sticky != null) low = isLowBatteryIntent(sticky)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return low
}

private fun readLowBattery(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val capacity = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
    capacity in 0..20 && manager?.isCharging != true
}.getOrDefault(false)

private fun isLowBatteryIntent(intent: Intent): Boolean {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 100
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return percent <= 20 && !charging
}
