package com.example.lynlauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import com.example.lynlauncher.plugin.DecorStore
import java.io.File
import java.io.FileOutputStream

/**
 * App-private storage for decoration PNGs.
 * Imported images are decoded as ARGB_8888 so alpha transparency stays intact, downsampled to
 * a safe maximum side and saved as PNG. Rendering loads a smaller copy and caches it.
 */
object DecorFiles {
    private const val DIR_NAME = "decor"
    private const val MAX_STORED_DIM = 1600
    private const val MAX_LOAD_DIM = 1280
    private const val MAX_SOURCE_PIXELS = 60_000_000L
    private const val CACHE_KB = 24 * 1024

    data class Imported(val name: String, val width: Int, val height: Int)

    private val cache = object : LruCache<String, Bitmap>(CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    /** Resolves a stored file name safely inside filesDir/decor. */
    fun fileFor(context: Context, name: String): File? {
        val safe = DecorStore.cleanFileName(name)
        if (safe.isEmpty()) return null
        val root = File(context.filesDir, DIR_NAME)
        return File(root, safe)
    }

    fun exists(context: Context, name: String): Boolean = fileFor(context, name)?.isFile == true

    /** Deletes stored decoration PNGs that no layout uses any more. */
    fun cleanupUnused(context: Context, keep: Set<String>) {
        runCatching {
            val root = File(context.filesDir, DIR_NAME)
            root.listFiles()?.forEach { file ->
                if (file.isFile && file.name !in keep) {
                    cache.remove(file.name)
                    file.delete()
                }
            }
        }
    }

    /** Copies a picked image into app storage, keeping transparency. Returns null if it cannot be read. */
    fun importImage(context: Context, uri: Uri): Imported? {
        val resolver = context.contentResolver
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // decodeStream returns null when it only reads bounds, so check the stream and bounds instead.
            val boundsStream = resolver.openInputStream(uri) ?: return@runCatching null
            boundsStream.use { stream -> BitmapFactory.decodeStream(stream, null, bounds) }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null
            if (srcW.toLong() * srcH.toLong() > MAX_SOURCE_PIXELS) return@runCatching null
            var sample = 1
            while (srcW / (sample * 2) >= MAX_STORED_DIM || srcH / (sample * 2) >= MAX_STORED_DIM) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return@runCatching null
            val stored = runCatching {
                val longest = maxOf(decoded.width, decoded.height)
                if (longest > MAX_STORED_DIM) {
                    val scale = MAX_STORED_DIM.toFloat() / longest.toFloat()
                    val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
                    if (scaled !== decoded) decoded.recycle()
                    scaled
                } else {
                    decoded
                }
            }.getOrElse {
                decoded.recycle()
                return@runCatching null
            }
            val name = DecorStore.newFileId()
            val outFile = File(dir(context), name)
            val saved = runCatching {
                FileOutputStream(outFile).use { out -> stored.compress(Bitmap.CompressFormat.PNG, 100, out) }
            }.getOrDefault(false)
            val width = stored.width
            val height = stored.height
            stored.recycle()
            if (!saved || !outFile.isFile || outFile.length() == 0L) {
                outFile.delete()
                return@runCatching null
            }
            Imported(name, width, height)
        }.getOrNull()
    }

    /** Loads a downsampled ARGB copy for display. Returns null when the file is missing or unreadable. */
    fun loadBitmap(context: Context, name: String, maxDim: Int = MAX_LOAD_DIM): Bitmap? {
        val file = fileFor(context, name) ?: return null
        if (!file.isFile) {
            cache.remove(name)
            return null
        }
        cache.get(name)?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null
            var sample = 1
            while (srcW / (sample * 2) >= maxDim || srcH / (sample * 2) >= maxDim) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return@runCatching null
            val longest = maxOf(decoded.width, decoded.height)
            val result = if (longest > maxDim) {
                val scale = maxDim.toFloat() / longest.toFloat()
                val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
            cache.put(name, result)
            result
        }.getOrNull()
    }

    fun delete(context: Context, name: String) {
        cache.remove(name)
        runCatching { fileFor(context, name)?.delete() }
    }

    fun deleteAll(context: Context) {
        cache.evictAll()
        runCatching { File(context.filesDir, DIR_NAME).listFiles()?.forEach { it.delete() } }
    }

    fun clearCache() {
        cache.evictAll()
    }
}
