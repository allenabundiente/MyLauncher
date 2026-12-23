package com.example.rigellauncher.ui

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.plugin.IconShapes
import com.example.rigellauncher.theme.LocalRigelDesign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Small in-memory icon cache, so folder cards, the app grid and the game deck do not reload icons.
private val iconCache = LruCache<String, ImageBitmap>(96)
private const val ICON_PX = 168

/**
 * Loads the app icon off the main thread. Returns null until it is ready.
 * Compatibility: adaptive icons (API 26+), legacy icons, round icons and missing icons all work.
 * The fallback chain is activity icon -> application icon -> system default icon.
 */
@Composable
fun rememberAppIcon(app: AppEntry): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = app.packageName + "/" + app.activityName
    val state = produceState<ImageBitmap?>(
        initialValue = iconCache.get(cacheKey),
        key1 = cacheKey,
    ) {
        val cached = iconCache.get(cacheKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { loadIcon(context, app) }
        if (loaded != null) iconCache.put(cacheKey, loaded)
        value = loaded
    }
    return state.value
}

/** Mask shape for app icons, chosen in CONFIG. */
@Composable
fun rememberIconShape(): Shape {
    val design = LocalRigelDesign.current
    return remember(design.iconShape) {
        when (design.iconShape) {
            IconShapes.CIRCLE -> CircleShape
            IconShapes.SQUARE -> RoundedCornerShape(percent = 12)
            else -> RoundedCornerShape(percent = 30)
        }
    }
}

private fun loadIcon(context: Context, app: AppEntry): ImageBitmap? = runCatching {
    val pm = context.packageManager
    val drawable = runCatching {
        @Suppress("DEPRECATION")
        val info = pm.getActivityInfo(ComponentName(app.packageName, app.activityName), 0)
        info.loadIcon(pm)
    }.recoverCatching {
        pm.getApplicationIcon(app.packageName)
    }.getOrElse {
        pm.defaultActivityIcon
    }
    drawable.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).asImageBitmap()
}.getOrNull()
