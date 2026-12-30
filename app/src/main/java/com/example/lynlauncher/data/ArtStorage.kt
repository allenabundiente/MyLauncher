package com.example.lynlauncher.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File

/** Result of a picked intro video: the saved path, or a short error reason. */
data class VideoSaveResult(val path: String?, val error: String?)

/** Saves a picked image or intro video inside the launcher. No storage permission is needed. */
object ArtStorage {

    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val MAX_VIDEO_BYTES = 40 * 1024 * 1024
    private const val FILE_NAME = "image_art_widget"
    const val INTRO_VIDEO_FILE = "game_intro_video"
    const val MAX_INTRO_VIDEO_MS = 4000L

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
            tmp.renameTo(target) && target.isFile
        }.getOrDefault(false)

        if (!ok) runCatching { tmp.delete() }
        return if (ok) target.absolutePath else null
    }

    /**
     * Saves image bytes that are already in memory, checking that they are a real image under
     * [maxBytes]. Used by profile import to restore the custom wallpaper. Returns the saved path.
     */
    fun saveBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        maxBytes: Int = MAX_BYTES,
    ): String? {
        if (bytes.isEmpty() || bytes.size > maxBytes) return null
        val target = File(context.filesDir, fileName)
        val tmp = File(context.filesDir, "$fileName.tmp")
        val ok = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false
            tmp.outputStream().use { out -> out.write(bytes) }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
        if (!ok) runCatching { tmp.delete() }
        return if (ok) target.absolutePath else null
    }

    /**
     * Copies a picked video into app storage. Rejects files that are not video,
     * files over 40 MB and videos longer than 4 seconds.
     */
    fun saveIntroVideo(context: Context, uri: Uri): VideoSaveResult {
        val target = File(context.filesDir, INTRO_VIDEO_FILE)
        val tmp = File(context.filesDir, "$INTRO_VIDEO_FILE.tmp")
        runCatching { if (tmp.exists()) tmp.delete() }
        var error: String? = null
        var tooLarge = false
        try {
            val input = context.contentResolver.openInputStream(uri)
            if (input == null) {
                error = "FILE CANNOT BE OPENED"
            } else {
                input.use { stream ->
                    tmp.outputStream().use { out ->
                        val buffer = ByteArray(32 * 1024)
                        var total = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_VIDEO_BYTES) {
                                tooLarge = true
                                break
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                }
                if (tooLarge) error = "FILE IS OVER 40 MB"
            }
        } catch (e: Exception) {
            error = "FILE CANNOT BE OPENED"
        }
        if (error == null) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(tmp.absolutePath)
                val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                if (!hasVideo) {
                    error = "NOT A VIDEO FILE"
                } else {
                    val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    when {
                        duration <= 0L -> error = "VIDEO LENGTH CANNOT BE READ"
                        duration > MAX_INTRO_VIDEO_MS -> error = "VIDEO IS LONGER THAN 4 SECONDS"
                    }
                }
            } catch (e: Exception) {
                error = "VIDEO COULD NOT BE READ"
            } finally {
                runCatching { retriever.release() }
            }
        }
        if (error != null) {
            runCatching { tmp.delete() }
            return VideoSaveResult(null, error)
        }
        val moved = runCatching {
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
        if (!moved) {
            runCatching { tmp.delete() }
            return VideoSaveResult(null, "VIDEO COULD NOT BE SAVED")
        }
        return VideoSaveResult(target.absolutePath, null)
    }

    /** Saves intro video bytes from a profile after checking the video is valid and short enough. */
    fun saveIntroVideoBytes(context: Context, bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > MAX_VIDEO_BYTES) return false
        val target = File(context.filesDir, INTRO_VIDEO_FILE)
        val tmp = File(context.filesDir, "$INTRO_VIDEO_FILE.tmp")
        val valid = runCatching {
            tmp.outputStream().use { out -> out.write(bytes) }
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(tmp.absolutePath)
                val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                hasVideo && duration in 1L..MAX_INTRO_VIDEO_MS
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrDefault(false)
        if (!valid) {
            runCatching { tmp.delete() }
            return false
        }
        return runCatching {
            if (target.exists()) target.delete()
            tmp.renameTo(target) && target.isFile
        }.getOrDefault(false)
    }

    /** Deletes a saved image or video file. */
    fun delete(context: Context, path: String?) {
        if (path == null) return
        runCatching { File(path).takeIf { it.parentFile == context.filesDir }?.delete() }
    }
}
