package com.example.rigellauncher.ui

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Decodes the saved ARTIFACT_04 image off the main thread, downsampled to about 512 px. */
@Composable
fun rememberArtBitmap(path: String?, version: Int): ImageBitmap? {
    val state = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = path,
        key2 = version,
    ) {
        value = withContext(Dispatchers.IO) {
            if (path == null) {
                null
            } else {
                runCatching {
                    if (!File(path).isFile) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(path, bounds)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) {
                        sample *= 2
                    }
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(path, options)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return state.value
}
