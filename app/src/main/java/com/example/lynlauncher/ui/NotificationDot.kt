package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.media.NotificationDots
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Small coral dot over an app icon while the app has a clearable notification.
 * Needs notification access in CONFIG > SYSTEM. Shows nothing without access.
 */
@Composable
fun AppNotificationDot(packageName: String, modifier: Modifier = Modifier) {
    val packages by NotificationDots.packages.collectAsStateWithLifecycle()
    if (packageName !in packages) return
    val palette = LocalLynPalette.current
    Box(
        modifier = modifier
            .size(13.dp)
            .clip(CircleShape)
            .background(palette.surfaceContrast)
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(palette.accentCoral),
    )
}
