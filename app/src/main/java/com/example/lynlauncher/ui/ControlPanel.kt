package com.example.lynlauncher.ui

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.ControlTiles
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

internal data class PanelState(
    val wifi: Boolean? = null,
    val volumePercent: Int? = null,
    val brightnessPercent: Int? = null,
    val dndOn: Boolean? = null,
    val dndGranted: Boolean = false,
    val rotationOn: Boolean? = null,
    val canWriteSettings: Boolean = false,
    val airplaneOn: Boolean? = null,
    val batteryPercent: Int? = null,
)

internal fun readPanelState(context: Context): PanelState {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val notification = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val wifiOn = runCatching {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        wifi?.isWifiEnabled
    }.getOrNull()
    val volumePercent = runCatching {
        val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
        if (audio != null && max > 0) {
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max
        } else null
    }.getOrNull()
    val brightnessPercent = runCatching {
        val value = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        (value.coerceIn(0, 255) * 100 / 255)
    }.getOrNull()
    val dndGranted = notification?.isNotificationPolicyAccessGranted == true
    val dndOn = if (dndGranted) {
        runCatching {
            notification?.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
        }.getOrNull()
    } else null
    val rotationOn = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    }.getOrNull()
    val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
    val airplaneOn = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }.getOrNull()
    val battery = runCatching { readBatteryReading(context).percent }.getOrNull()
    return PanelState(
        wifi = wifiOn,
        volumePercent = volumePercent,
        brightnessPercent = brightnessPercent,
        dndOn = dndOn,
        dndGranted = dndGranted,
        rotationOn = rotationOn,
        canWriteSettings = canWrite,
        airplaneOn = airplaneOn,
        batteryPercent = battery,
    )
}

internal fun openSystemScreen(context: Context, action: String, uri: Uri? = null) {
    val intent = if (uri != null) {
        Intent(action, uri)
    } else {
        Intent(action)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent) }.isSuccess) return
    runCatching {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * CONTROL PANEL widget. Every tile shows only real state read from Android or a clear OPEN label.
 * Direct control is used only where a normal app is allowed. Else the matching system screen opens.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BentoControlPanelCard(
    card: BentoCard,
    editMode: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val fill = bentoCardFill(card)
    val text = bentoCardText(card, fill)
    val context = LocalContext.current
    val accent = palette.accentCoral
    val tiles = remember(card.controls) {
        ControlTiles.decodeList(card.controls).ifEmpty { ControlTiles.DEFAULT }
    }
    var state by remember { mutableStateOf(readPanelState(context)) }
    var torchOn by remember { mutableStateOf<Boolean?>(null) }
    var torchCameraId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (isActive) {
            state = readPanelState(context)
            delay(2000L)
        }
    }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchCameraId) torchOn = enabled
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == torchCameraId) torchOn = false
            }
        }
        var registered = false
        if (manager != null) {
            runCatching {
                var found: String? = null
                manager.cameraIdList.forEach { id ->
                    val chars = runCatching { manager.getCameraCharacteristics(id) }.getOrNull()
                    if (chars != null && chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                        if (found == null) found = id
                    }
                }
                torchCameraId = found
                manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
                registered = true
            }
        }
        onDispose {
            if (registered && manager != null) runCatching { manager.unregisterTorchCallback(callback) }
        }
    }

    fun onTile(id: String) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val camera = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        when (id) {
            ControlTiles.WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    openSystemScreen(context, Settings.Panel.ACTION_WIFI)
                } else {
                    openSystemScreen(context, Settings.ACTION_WIFI_SETTINGS)
                }
            }
            ControlTiles.BLUETOOTH -> openSystemScreen(context, Settings.ACTION_BLUETOOTH_SETTINGS)
            ControlTiles.HOTSPOT -> openSystemScreen(context, Settings.ACTION_WIRELESS_SETTINGS)
            ControlTiles.TORCH -> {
                val cameraId = torchCameraId
                if (camera != null && cameraId != null) {
                    val next = !(torchOn ?: false)
                    runCatching { camera.setTorchMode(cameraId, next) }
                        .onSuccess { torchOn = next }
                }
            }
            ControlTiles.BRIGHTNESS -> openSystemScreen(context, Settings.ACTION_DISPLAY_SETTINGS)
            ControlTiles.VOLUME -> {
                if (audio != null) {
                    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    if (max > 0) {
                        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                        runCatching {
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (current + 1).coerceAtMost(max), 0)
                        }
                        state = readPanelState(context)
                    }
                }
            }
            ControlTiles.DND -> {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (manager != null && manager.isNotificationPolicyAccessGranted) {
                    val next = if (state.dndOn == true) {
                        NotificationManager.INTERRUPTION_FILTER_ALL
                    } else {
                        NotificationManager.INTERRUPTION_FILTER_NONE
                    }
                    runCatching { manager.setInterruptionFilter(next) }
                    state = readPanelState(context)
                } else {
                    openSystemScreen(context, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                }
            }
            ControlTiles.ROTATION -> {
                if (runCatching { Settings.System.canWrite(context) }.getOrDefault(false)) {
                    val next = if (state.rotationOn == true) 0 else 1
                    runCatching {
                        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
                    }
                    state = readPanelState(context)
                } else {
                    val uri = Uri.parse("package:${context.packageName}")
                    openSystemScreen(context, Settings.ACTION_MANAGE_WRITE_SETTINGS, uri)
                }
            }
            ControlTiles.AIRPLANE -> openSystemScreen(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            ControlTiles.BATTERY -> openSystemScreen(context, Settings.ACTION_BATTERY_SAVER_SETTINGS)
            ControlTiles.SETTINGS -> openSystemScreen(context, Settings.ACTION_SETTINGS)
        }
    }

    fun lowerVolume() {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (current - 1).coerceAtLeast(0), 0) }
        state = readPanelState(context)
    }

    fun stateLabel(id: String): Pair<String, Boolean> = when (id) {
        ControlTiles.WIFI -> when (state.wifi) {
            true -> "ON" to true
            false -> "OFF" to false
            else -> "OPEN" to false
        }
        ControlTiles.BLUETOOTH -> "OPEN" to false
        ControlTiles.HOTSPOT -> "OPEN" to false
        ControlTiles.TORCH -> when (torchOn) {
            true -> "ON" to true
            false -> "OFF" to false
            else -> "TAP" to false
        }
        ControlTiles.BRIGHTNESS -> (state.brightnessPercent?.let { "$it%" } ?: "OPEN") to false
        ControlTiles.VOLUME -> (state.volumePercent?.let { "$it%" } ?: "OPEN") to false
        ControlTiles.DND -> when {
            !state.dndGranted -> "GRANT ACCESS" to false
            state.dndOn == true -> "ON" to true
            else -> "OFF" to false
        }
        ControlTiles.ROTATION -> when {
            !state.canWriteSettings -> "GRANT ACCESS" to false
            state.rotationOn == true -> "ON" to true
            else -> "OFF" to false
        }
        ControlTiles.AIRPLANE -> when (state.airplaneOn) {
            true -> "ON" to true
            false -> "OFF" to false
            else -> "OPEN" to false
        }
        ControlTiles.BATTERY -> (state.batteryPercent?.let { "$it%" } ?: "--") to false
        ControlTiles.SETTINGS -> "OPEN" to false
        else -> "OPEN" to false
    }

    BoxWithConstraints(
        modifier = modifier.bentoCardClicks(editMode, onLongClick = onLongPress),
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val compact = maxW < 200.dp || maxH < 130.dp
        val pad = if (compact) 8.dp else 12.dp
        val cols = when {
            maxW >= 300.dp -> 4
            maxW >= 210.dp -> 3
            else -> 2
        }
        val rows = tiles.chunked(cols)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!compact && !clean.hideStatusLabels) {
                Text(
                    text = "CONTROLS // ${tiles.size.toString().padStart(2, '0')} TILES",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rows.forEach { rowTiles ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowTiles.forEach { id ->
                            val (label, active) = stateLabel(id)
                            ControlTile(
                                id = id,
                                stateLabel = label,
                                active = active,
                                text = text,
                                accent = accent,
                                enabled = !editMode,
                                compact = compact,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                onClick = { onTile(id) },
                                onLongClick = { if (id == ControlTiles.VOLUME) lowerVolume() },
                            )
                        }
                        repeat(cols - rowTiles.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ControlTile(
    id: String,
    stateLabel: String,
    active: Boolean,
    text: Color,
    accent: Color,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(12.dp)
    // On a desktop widget a long press opens widget options. On HOME the volume tile keeps
    // its long press to lower the volume.
    val desktopLongPress = LocalBentoDesktopLongPress.current
    val clicks = if (desktopLongPress != null) {
        Modifier.navCombinedClickable(
            enabled = enabled,
            onClickLabel = ControlTiles.label(id),
            onLongClickLabel = "Widget options",
            onClick = onClick,
            onLongClick = { desktopLongPress() },
        )
    } else {
        Modifier.navCombinedClickable(
            enabled = enabled,
            onClickLabel = ControlTiles.label(id),
            onLongClickLabel = if (id == ControlTiles.VOLUME) "Lower volume" else null,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    }
    Column(
        modifier = modifier
            .navFocus(shape)
            .clip(shape)
            .background(
                if (active) accent.copy(alpha = 0.24f) else palette.surfaceSecondary.copy(alpha = 0.14f),
            )
            .then(clicks)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = ControlTiles.label(id),
            color = if (active) accent else text.copy(alpha = 0.72f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 7.sp else 8.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stateLabel,
            color = if (active) accent else text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 9.sp else 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Chooses and reorders the tiles of one CONTROL PANEL card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlTilesDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val palette = LocalLynPalette.current
    val dialogRadius = LocalLynGeometry.current.cardRadiusDp.dp
    var chosen by remember(card.id, card.controls) {
        mutableStateOf(ControlTiles.decodeList(card.controls).ifEmpty { ControlTiles.DEFAULT })
    }
    val unused = ControlTiles.ALL.filter { it !in chosen }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(dialogRadius), blur = false)
                .padding(16.dp)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CONTROL TILES",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "ON THIS PANEL",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
            if (chosen.isEmpty()) {
                Text(
                    text = "NO TILES. ADD ONE BELOW.",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            chosen.forEachIndexed { index, id ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = ControlTiles.label(id),
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f),
                    )
                    DialogChip("UP", palette.surfaceSecondary.copy(alpha = 0.22f), palette.textOnDark) {
                        if (index > 0) {
                            val list = chosen.toMutableList()
                            val moved = list.removeAt(index)
                            list.add(index - 1, moved)
                            chosen = list
                        }
                    }
                    DialogChip("DOWN", palette.surfaceSecondary.copy(alpha = 0.22f), palette.textOnDark) {
                        if (index < chosen.lastIndex) {
                            val list = chosen.toMutableList()
                            val moved = list.removeAt(index)
                            list.add(index + 1, moved)
                            chosen = list
                        }
                    }
                    DialogChip("X", palette.accentRose.copy(alpha = 0.8f), palette.bg) {
                        chosen = chosen.filterIndexed { i, _ -> i != index }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "AVAILABLE TILES",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
            unused.forEach { id ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navFocus(RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .navCombinedClickable(onClickLabel = "Add ${ControlTiles.label(id)}") {
                            chosen = chosen + id
                        }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ControlTiles.label(id),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = ControlTiles.hint(id),
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                        )
                    }
                    Text(
                        text = "+",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "NO ROOT AND NO HIDDEN APIS. TILES OPEN THE ANDROID PANEL OR SETTINGS WHEN DIRECT " +
                    "CONTROL IS NOT ALLOWED. STATES ARE READ FROM ANDROID WHEELS. TAP AND HOLD VOLUME TO LOWER.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onDismiss)
                DialogChip("SAVE", palette.accentCoral, palette.bg) { onSave(chosen) }
            }
        }
    }
}
