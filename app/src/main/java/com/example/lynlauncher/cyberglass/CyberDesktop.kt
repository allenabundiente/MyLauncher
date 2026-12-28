package com.example.lynlauncher.cyberglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.ui.glass
import com.example.lynlauncher.ui.navClickable
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * Cyber Glass top menu bar for Desktop Mode (Dex). It sits above the desktop surface and gives
 * quick access to APPS, SEARCH, WINDOWS and ADD WIDGET. The bar itself uses the glass hook, so
 * the accent, corner, border and performance settings shape it like every other surface.
 * When the desktop add-on is off this bar is not drawn, so the desktop looks as it did before.
 */
@Composable
fun CyberDesktopBar(
    title: String,
    onApps: () -> Unit,
    onSearch: () -> Unit,
    onWindows: () -> Unit,
    onAddWidget: () -> Unit,
    onRadial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val shape = RoundedCornerShape(16.dp)
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(15_000L)
        }
    }
    val clock = now.hour.toString().padStart(2, '0') + ":" + now.minute.toString().padStart(2, '0')

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .glass(fill = palette.surfaceContrast, shape = shape, elevation = 10.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accent, CircleShape),
                )
                Text(
                    text = "LYN",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = "DESKTOP",
                    color = palette.mutedText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
            }
            Text(
                text = title,
                color = palette.textOnDark,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CyberBarChip(label = "APPS", onClick = onApps)
            CyberBarChip(label = "SEARCH", onClick = onSearch)
            CyberBarChip(label = "WINDOWS", onClick = onWindows)
            CyberBarChip(label = "WIDGET", onClick = onAddWidget)
            CyberBarChip(label = "RADIAL", onClick = onRadial, accentFill = true)
        }
        Text(
            text = clock,
            color = palette.textOnDark,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
        )
    }
}

@Composable
private fun CyberBarChip(
    label: String,
    onClick: () -> Unit,
    accentFill: Boolean = false,
) {
    val palette = LocalLynPalette.current
    val accent = palette.accentCoral
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (accentFill) accent else accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .navClickable(onClickLabel = label, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (accentFill) palette.textOnLight else palette.textOnDark,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}
