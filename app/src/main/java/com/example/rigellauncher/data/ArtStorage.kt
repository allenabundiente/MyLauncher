package com.example.rigellauncher.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/** Saves a picked image inside the launcher. No storage permission is needed. */
object ArtStorage {

    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val FILE_NAME = "image_art_widget"

    /** Copies the image from [uri] into app storage. Returns the saved path, or null on failure. */
    fun save(
        context: Context,
        uri: Uri,
        fileName: String = FILE_NAME,
        maxBytes: Int = MAX_BYTES,
    ): String? {
        val target = File(context.filesDir, fileName)
        val tmp = File(context.filesDir, "$fileName.tmp")
        val ok = runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching false
            stream.use { input ->
                tmp.outputStream().use { out ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > maxBytes) return@runCatching false
                        out.write(buffer, 0, read)
                    }
                }
            }
            // Make sure the bytes are a real image.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tmp.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)

        if (!ok) runCatching { tmp.delete() }
        return if (ok) target.absolutePath else null
    }

    /** Deletes a saved image file. */
    fun delete(context: Context, path: String?) {
        if (path == null) return
        runCatching { File(path).takeIf { it.parentFile == context.filesDir }?.delete() }
    }
}
