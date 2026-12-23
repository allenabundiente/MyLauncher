package com.example.rigellauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.feedback.LocalRigelFeedback
import com.example.rigellauncher.plugin.FolderSpec
import com.example.rigellauncher.theme.LocalRigelCardOverrides
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette

/**
 * HOME tab content for phone and tablet: now-playing card, image artifact card,
 * and folders that expand in place to show their installed apps.
 */
@Composable
fun BentoHomeScreen(
    musicState: NowPlayingState,
    apps: List<AppEntry>,
    folders: List<FolderSpec>,
    artPath: String?,
    artVersion: Int,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPickArt: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
    onPickWallpaper: () -> Unit = {},
    showWallpaperPrompt: Boolean = false,
) {
    val geometry = LocalRigelGeometry.current
    val overrides = LocalRigelCardOverrides.current
    val gap = geometry.gridGapDp.dp
    val art = rememberArtBitmap(artPath, artVersion)
    var expandedFolderId by rememberSaveable { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val wideLayout = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            HomeHeader()
            if (showWallpaperPrompt) {
                WallpaperPromptCard(
                    onClick = onPickWallpaper,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (wideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    MusicNowPlayingWidget(
                        state = musicState,
                        onPrev = onPrev,
                        onTogglePlay = onTogglePlay,
                        onNext = onNext,
                        override = overrides["music_widget"],
                        modifier = Modifier
                            .weight(1.35f)
                            .height(236.dp),
                    )
                    ImageArtifactWidget(
                        label = "ARTIFACT_04",
                        meta = if (art != null) "ART SET" else "NO ART YET",
                        onPick = onPickArt,
                        image = art,
                        override = overrides["art_widget"],
                        modifier = Modifier
                            .weight(1f)
                            .height(236.dp),
                    )
                }
            } else {
                MusicNowPlayingWidget(
                    state = musicState,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    override = overrides["music_widget"],
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
                ImageArtifactWidget(
                    label = "ARTIFACT_04",
                    meta = if (art != null) "ART SET" else "NO ART YET",
                    onPick = onPickArt,
                    image = art,
                    override = overrides["art_widget"],
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp),
                )
            }

            // Resolve folder packages to installed apps once per list change, not on every recomposition.
            val resolvedFolders = remember(folders, apps) {
                folders.map { folder ->
                    folder to folder.packages.mapNotNull { pkg ->
                        apps.firstOrNull { it.packageName == pkg }
                    }
                }
            }
            resolvedFolders.forEach { (folder, folderApps) ->
                FolderCard(
                    folder = folder,
                    installedApps = folderApps,
                    expanded = expandedFolderId == folder.id,
                    onToggle = {
                        expandedFolderId = if (expandedFolderId == folder.id) null else folder.id
                    },
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(4.dp))
        }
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
private fun HomeHeader() {
    val palette = LocalRigelPalette.current
    Column {
        Text(
            text = "RIGEL BENTO TERMINAL",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            letterSpacing = 1.5.sp,
        )
        Text(
            text = "HOME DECK",
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
    }
}

/** Folder card. Tapping it expands the card in place to show its installed apps. */
@Composable
private fun FolderCard(
    folder: FolderSpec,
    installedApps: List<AppEntry>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp
    val override = LocalRigelCardOverrides.current[folder.id]
    val accent = override?.accent ?: palette.accentFor(folder.accentKey)
    val bg = override?.bg ?: palette.surfaceContrast
    val lightBg = bg.luminance() > 0.5f
    val text = override?.text ?: if (lightBg) palette.textOnLight else palette.textOnDark
    val chipBg = if (lightBg) palette.surfaceSecondary.copy(alpha = 0.35f) else palette.surfacePrimary
    val feedback = LocalRigelFeedback.current

    Column(
        modifier = modifier
            .glass(bg, RoundedCornerShape(radius))
            .clickable {
                feedback?.folderOpen()
                onToggle()
            }
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    color = text,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                )
            }
            Text(
                text = if (expanded) "CLOSE" else "${installedApps.size.toString().padStart(2, '0')} APPS",
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }

        if (expanded) {
            Spacer(Modifier.height(14.dp))
            if (installedApps.isEmpty()) {
                Text(
                    text = "NO APPS FROM THIS FOLDER ARE INSTALLED",
                    color = text.copy(alpha = 0.65f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val perRow = (maxWidth / 72.dp).toInt().coerceIn(3, 8)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        installedApps.chunked(perRow).forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowApps.forEach { app ->
                                    FolderAppTile(
                                        app = app,
                                        textColor = text,
                                        chipBg = chipBg,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onLaunchApp(app) },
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

@Composable
private fun FolderAppTile(
    app: AppEntry,
    textColor: Color,
    chipBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Open ${app.label}") { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(iconShape)
                .background(chipBg),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = icon
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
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
                    fontSize = 18.sp,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = app.label,
            color = textColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
