package com.example.rigellauncher

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rigellauncher.feedback.LocalRigelFeedback
import com.example.rigellauncher.theme.RigelTheme
import com.example.rigellauncher.ui.AppListViewModel
import com.example.rigellauncher.ui.LauncherViewModel
import com.example.rigellauncher.ui.MediaViewModel
import com.example.rigellauncher.ui.NowPlayingState
import com.example.rigellauncher.ui.RigelShell

class MainActivity : ComponentActivity() {

    private val viewModel: AppListViewModel by viewModels()
    private val mediaViewModel: MediaViewModel by viewModels()
    private val launcherViewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            RigelTerminal(viewModel, mediaViewModel, launcherViewModel)
        }
    }
}

@Composable
private fun RigelTerminal(
    viewModel: AppListViewModel,
    mediaViewModel: MediaViewModel,
    launcherViewModel: LauncherViewModel,
) {
    val launcherState by launcherViewModel.uiState.collectAsStateWithLifecycle()
    val mediaState by mediaViewModel.uiState.collectAsStateWithLifecycle()
    val feedback = launcherViewModel.feedback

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
    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) launcherViewModel.exportBackup(uri)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) launcherViewModel.importBackup(uri)
    }

    val openArtPicker: () -> Unit = {
        feedback.mediaButton()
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
    val openBackupExport: () -> Unit = {
        feedback.dockTap()
        exportBackup.launch("rigel_backup.json")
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

    RigelTheme(
        palette = launcherState.palette,
        geometry = launcherState.geometry,
        cardOverrides = launcherState.cardOverrides,
        design = launcherState.design,
    ) {
        CompositionLocalProvider(LocalRigelFeedback provides feedback) {
            RigelShell(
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
                onPickArt = openArtPicker,
                onPickWallpaper = openWallpaperPicker,
                onImportPack = openPackPicker,
                onExportBackup = openBackupExport,
                onImportBackup = openBackupImport,
            )
        }
    }
}
