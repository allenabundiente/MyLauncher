package com.example.lynlauncher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import java.io.ByteArrayOutputStream

/** One active media session, read from the system. Artwork is the real album art when the app gives it. */
data class RawSession(
    val key: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: Bitmap?,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/**
 * Reads active media sessions and sends transport commands.
 * All calls are safe when notification access is missing: they fail quietly and return no sessions.
 */
class MediaSessionRepository(private val context: Context) {

    private data class Entry(
        val key: String,
        val controller: MediaController,
        val callback: MediaController.Callback,
    )

    private val manager: MediaSessionManager? =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val component = ComponentName(context, LynNotificationListener::class.java)

    // Stable keys for the UI. A key stays with a session while that session lives.
    private val entries = LinkedHashMap<String, Entry>()
    private var order: List<String> = emptyList()
    private var nextId = 1
    private var listening = false
    private var onUpdate: (() -> Unit)? = null

    // Covers loaded from a cover URI or a notification image, keyed by app and track.
    private val resolvedArt = HashMap<String, Bitmap>()

    private val changedListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        runCatching { attach(list.orEmpty()) }
    }

    fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Sets the update callback and does the first session read. */
    fun bind(onUpdate: () -> Unit) {
        this.onUpdate = onUpdate
        LynNotificationListener.onIconUpdated = { onUpdate() }
        refresh()
    }

    fun unbind() {
        LynNotificationListener.onIconUpdated = null
        onUpdate = null
        unlisten()
    }

    /**
     * Checks access, registers the session listener when needed, and re-reads the active sessions.
     * Returns true when the session list was read.
     */
    fun refresh(): Boolean {
        val mgr = manager ?: return false
        if (!hasAccess()) {
            unlisten()
            return false
        }
        if (!listening) {
            val ok = try {
                mgr.addOnActiveSessionsChangedListener(changedListener, component)
                true
            } catch (e: SecurityException) {
                false
            }
            if (!ok) {
                unlisten()
                return false
            }
            listening = true
        }
        val active = try {
            mgr.getActiveSessions(component)
        } catch (e: SecurityException) {
            unlisten()
            return false
        }
        attach(active)
        return true
    }

    private fun unlisten() {
        entries.values.forEach { entry ->
            runCatching { entry.controller.unregisterCallback(entry.callback) }
        }
        entries.clear()
        order = emptyList()
        resolvedArt.clear()
        if (listening) {
            runCatching { manager?.removeOnActiveSessionsChangedListener(changedListener) }
            listening = false
        }
    }

    private fun attach(newControllers: List<MediaController>) {
        val kept = ArrayList<Entry>(newControllers.size)
        for (controller in newControllers) {
            val token = controller.sessionToken
            val existing = entries.values.firstOrNull { it.controller.sessionToken == token }
            if (existing != null) {
                kept.add(existing)
                continue
            }
            val key = "${controller.packageName}#${nextId++}"
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    onUpdate?.invoke()
                }

                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    onUpdate?.invoke()
                }

                override fun onSessionDestroyed() {
                    onUpdate?.invoke()
                }
            }
            runCatching { controller.registerCallback(callback) }
            val entry = Entry(key, controller, callback)
            entries[key] = entry
            kept.add(entry)
        }

        val keptKeys = kept.map { it.key }.toSet()
        val dropped = entries.values.filter { it.key !in keptKeys }
        dropped.forEach { entry ->
            runCatching { entry.controller.unregisterCallback(entry.callback) }
            entries.remove(entry.key)
        }
        order = kept.map { it.key }
        onUpdate?.invoke()
    }

    /** Snapshot of the sessions in the order the system reports them. */
    fun current(): List<RawSession> = order.mapNotNull { key ->
        val controller = entries[key]?.controller ?: return@mapNotNull null
        val metadata = runCatching { controller.metadata }.getOrNull()
        val state = runCatching { controller.playbackState }.getOrNull()

        val title = metadata?.description?.title?.toString()?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.trim().orEmpty() }
            .ifBlank { "UNKNOWN TRACK" }
        val artist = metadata?.description?.subtitle?.toString()?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty() }
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty() }
            .ifBlank { controller.packageName }
        val artwork = readArtwork(metadata, controller.packageName, "${controller.packageName}|$title|$artist")
        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val rawPosition = (state?.position ?: 0L).coerceAtLeast(0L)
        val positionMs = if (durationMs > 0L) rawPosition.coerceAtMost(durationMs) else rawPosition

        RawSession(
            key = key,
            packageName = controller.packageName,
            title = title,
            artist = artist,
            isPlaying = state?.state == PlaybackState.STATE_PLAYING,
            artwork = artwork,
            positionMs = positionMs,
            durationMs = durationMs,
        )
    }

    /**
     * Finds cover art for a session. First from the metadata bitmap, then from a local cover URI,
     * then from the large image of the app's notification. Spotify and other apps use these paths.
     */
    private fun readArtwork(metadata: MediaMetadata?, packageName: String, cacheKey: String): Bitmap? {
        val direct = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (direct != null) return direct
        if (resolvedArt.size > 32) resolvedArt.clear()
        resolvedArt[cacheKey]?.let { return it }
        val fromUri = metadata?.let { meta ->
            listOf(
                MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
                MediaMetadata.METADATA_KEY_ART_URI,
                MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
            ).firstNotNullOfOrNull { key ->
                val text = runCatching { meta.getString(key) }.getOrNull()
                if (text.isNullOrBlank()) null else loadBitmap(text.trim())
            }
        }
        val fallback = fromUri ?: LynNotificationListener.iconFor(packageName)
        if (fallback != null) resolvedArt[cacheKey] = fallback
        return fallback
    }

    private fun loadBitmap(uriText: String): Bitmap? = runCatching {
        val uri = Uri.parse(uriText)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "content" && scheme != "file" && scheme != "android.resource") return@runCatching null
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_ART_BYTES) return@runCatching null
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()

    fun togglePlay(key: String?) {
        val controller = target(key) ?: return
        runCatching {
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
    }

    fun skipNext(key: String?) {
        runCatching { target(key)?.transportControls?.skipToNext() }
    }

    fun skipPrevious(key: String?) {
        runCatching { target(key)?.transportControls?.skipToPrevious() }
    }

    /** Moves the active or given session to [positionMs]. Safe when the app refuses the seek. */
    fun seekTo(key: String?, positionMs: Long) {
        val safe = positionMs.coerceAtLeast(0L)
        runCatching { target(key)?.transportControls?.seekTo(safe) }
    }

    /** Sends play to the active session of [packageName]. Returns false when that app has no session. */
    fun playPackage(packageName: String): Boolean {
        val controller = entries.values.firstOrNull { it.controller.packageName == packageName }?.controller
            ?: return false
        return runCatching { controller.transportControls.play() }.isSuccess
    }

    private fun target(key: String?): MediaController? {
        if (key != null) entries[key]?.let { return it.controller }
        return entries.values.firstOrNull { it.controller.playbackState?.state == PlaybackState.STATE_PLAYING }?.controller
            ?: entries.values.firstOrNull()?.controller
    }

    private companion object {
        const val MAX_ART_BYTES = 4 * 1024 * 1024
    }
}
