package com.example.lynlauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.theme.LynTheme
import com.example.lynlauncher.ui.AppListViewModel
import com.example.lynlauncher.ui.LauncherViewModel
import com.example.lynlauncher.ui.LynCommand
import com.example.lynlauncher.ui.LynCommands
import com.example.lynlauncher.ui.MediaViewModel
import com.example.lynlauncher.ui.NowPlayingState
import com.example.lynlauncher.ui.LynShell
import com.example.lynlauncher.ui.rememberEffectRuntime
import com.example.lynlauncher.ui.rememberGyroTilt

class MainActivity : ComponentActivity() {

    private val viewModel: AppListViewModel by viewModels()
    private val mediaViewModel: MediaViewModel by viewModels()
    private val launcherViewModel: LauncherViewModel by viewModels()
    private val homeRequests = mutableIntStateOf(0)
    private val command = mutableStateOf<LynCommand?>(null)
    private val commandIds = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleCommandIntent(intent)
        setContent {
            LynTerminal(
                viewModel,
                mediaViewModel,
                launcherViewModel,
                homeRequests.intValue,
                command.value,
                commandIds.intValue,
            )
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
    }

    /** Reads a lyn:// link and keeps it for the shell. Returns true when the link is a command. */
    private fun handleCommandIntent(intent: Intent?): Boolean {
        val parsed = LynCommands.parse(intent?.data) ?: return false
        command.value = parsed
        return true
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
) {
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
    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) launcherViewModel.exportBackup(uri)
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
    val openBackupExport: () -> Unit = {
        feedback.dockTap()
        exportBackup.launch("lyn_backup.json")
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
        )
    } else {
        NowPlayingState()
    }

    // Pick up package changes and notification access grants made while the launcher was away.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
        mediaViewModel.onResume()
    }

    LynTheme(
        palette = palette,
        geometry = launcherState.geometry,
        cardOverrides = launcherState.cardOverrides,
        design = launcherState.design,
        effects = effects,
        gyroTilt = gyroTilt,
        style = themeStyle,
    ) {
        CompositionLocalProvider(LocalLynFeedback provides feedback) {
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
            )
        }
    }
}
