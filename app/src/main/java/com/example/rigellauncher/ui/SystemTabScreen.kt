package com.example.rigellauncher.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.theme.LocalRigelClean
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class BatteryInfo(
    val percent: Int? = null,
    val charging: Boolean = false,
)

private data class StorageInfo(
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usedPercent: Int = 0,
)

/** SYS tab: clock, date, battery and storage. */
@Composable
fun SystemTabScreen(modifier: Modifier = Modifier) {
    val palette = LocalRigelPalette.current
    val clean = LocalRigelClean.current
    val geometry = LocalRigelGeometry.current
    val gap = geometry.gridGapDp.dp
    val radius = geometry.cardRadiusDp.dp
    val context = LocalContext.current

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            // Wake on the next whole second so the seconds readout ticks evenly.
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }

    var battery by remember { mutableStateOf(BatteryInfo()) }
    var storage by remember { mutableStateOf(StorageInfo()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            battery = readBattery(context)
            storage = readStorage()
            delay(15_000L)
        }
    }

    val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
    val secondsText = now.format(DateTimeFormatter.ofPattern("ss", Locale.getDefault()))
    val dateText = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (!clean.hideTitles || !clean.hideSubtitles) {
            Column {
                if (!clean.hideTitles) {
                    Text(
                        text = "SYSTEM // TELEMETRY",
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp,
                    )
                }
                if (!clean.hideSubtitles) {
                    Text(
                        text = "LIVE READOUT",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }

        // Clock card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glass(palette.surfacePrimary, RoundedCornerShape(radius))
                .padding(20.dp),
        ) {
            if (!clean.hideStatusLabels) {
                Text(
                    text = "LOCAL TIME",
                    color = palette.textOnLight.copy(alpha = 0.6f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = palette.textOnLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 64.sp,
                    lineHeight = 68.sp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = secondsText,
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Text(
                text = dateText,
                color = palette.textOnLight,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
        }

        // Battery and storage cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .glass(palette.surfaceContrast, RoundedCornerShape(radius))
                    .padding(16.dp),
            ) {
                if (!clean.hideStatusLabels) {
                    Text(
                        text = "BATTERY",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = battery.percent?.let { "$it%" } ?: "--",
                    color = palette.textOnDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                )
                Spacer(Modifier.height(2.dp))
                if (!clean.hideStatusLabels) {
                    Text(
                        text = if (battery.charging) "CHARGING" else "ON BATTERY",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                LevelBar(
                    fraction = (battery.percent ?: 0) / 100f,
                    track = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fill = if (battery.charging) palette.accentAmber else palette.accentCoral,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .glass(palette.surfacePrimary, RoundedCornerShape(radius))
                    .padding(16.dp),
            ) {
                if (!clean.hideStatusLabels) {
                    Text(
                        text = "STORAGE",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${storage.usedPercent}%",
                    color = palette.textOnLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                )
                Spacer(Modifier.height(2.dp))
                if (!clean.hideStatusLabels) {
                    Text(
                        text = "${formatBytes(context, storage.totalBytes - storage.freeBytes)} / " +
                            "${formatBytes(context, storage.totalBytes)} USED",
                        color = palette.textOnLight.copy(alpha = 0.65f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                LevelBar(
                    fraction = storage.usedPercent / 100f,
                    track = palette.textOnLight.copy(alpha = 0.12f),
                    fill = palette.accentCoral,
                )
            }
        }

        // Offline-by-design reminder
        if (!clean.hideStatusLabels) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 8.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NETWORK ACCESS",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                )
                Text(
                    text = "DISABLED",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun LevelBar(
    fraction: Float,
    track: Color,
    fill: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(fill),
        )
    }
}

private fun readBattery(context: Context): BatteryInfo {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return BatteryInfo()
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryInfo(percent = percent, charging = charging)
}

private fun readStorage(): StorageInfo = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes
    val free = stat.availableBytes
    val used = (total - free).coerceAtLeast(0L)
    val percent = if (total > 0) ((used * 100) / total).toInt() else 0
    StorageInfo(totalBytes = total, freeBytes = free, usedPercent = percent.coerceIn(0, 100))
}.getOrDefault(StorageInfo())

private fun formatBytes(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes.coerceAtLeast(0L)).uppercase(Locale.getDefault())
