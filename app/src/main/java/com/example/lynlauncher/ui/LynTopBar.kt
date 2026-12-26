package com.example.lynlauncher.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Battery level read from the sticky battery broadcast. Shared by the top bar and the HOME battery card. */
internal data class BatteryReading(
    val percent: Int? = null,
    val charging: Boolean = false,
)

/**
 * Slim top pill bar: search action on the left, clock and battery on the right.
 * It is one liquid glass panel over the wallpaper.
 */
@Composable
fun LynTopBar(
    onSearch: () -> Unit,
    backHint: String? = null,
    backKey: String = "B",
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val clean = LocalLynClean.current
    val feedback = LocalLynFeedback.current
    val context = LocalContext.current

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
        }
    }
    var battery by remember { mutableStateOf(BatteryReading()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            battery = readBatteryReading(context)
            delay(30_000L)
        }
    }
    val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 14.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .navFocus(RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .navClickable(onClickLabel = "Open app search") {
                    feedback?.dockTap()
                    onSearch()
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchGlyph(tint = palette.textOnDark, iconSize = 15.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "SEARCH",
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
        // Shows where the controller BACK key goes next, for example "B: APPS".
        if (backHint != null && !clean.hideControllerHelp) {
            Row(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = backKey,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                )
                Text(
                    text = backHint,
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 96.dp),
                )
            }
        }
        if (!clean.hideStatusLabels) {
            Text(
                text = timeText,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(palette.surfaceSecondary.copy(alpha = 0.35f)),
            )
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BatteryGlyph(
                    percent = battery.percent,
                    tint = palette.textOnDark,
                    levelColor = if (battery.charging) palette.accentAmber else palette.accentCoral,
                    width = 20.dp,
                    height = 11.dp,
                )
                Text(
                    text = battery.percent?.let { "$it%" } ?: "--",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

internal fun readBatteryReading(context: Context): BatteryReading {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return BatteryReading()
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else null
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryReading(percent = percent, charging = charging)
}
