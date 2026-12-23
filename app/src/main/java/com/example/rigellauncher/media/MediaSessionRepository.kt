package com.example.rigellauncher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.core.app.NotificationManagerCompat

/** One active media session, read from the system. Artwork is the real album art when the app gives it. */
data class RawSession(
    val key: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: Bitmap?,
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
    private val component = ComponentName(context, RigelNotificationListener::class.java)

    // Stable keys for the UI. A key stays with a session while that session lives.
    private val entries = LinkedHashMap<String, Entry>()
    private var order: List<String> = emptyList()
    private var nextId = 1
    private var listening = false
    private var onUpdate: (() -> Unit)? = null

    private val changedListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        runCatching { attach(list.orEmpty()) }
    }

    fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Sets the update callback and does the first session read. */
    fun bind(onUpdate: () -> Unit) {
        this.onUpdate = onUpdate
        refresh()
    }

    fun unbind() {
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
        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        RawSession(
            key = key,
            packageName = controller.packageName,
            title = title,
            artist = artist,
            isPlaying = state?.state == PlaybackState.STATE_PLAYING,
            artwork = artwork,
        )
    }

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

    private fun target(key: String?): MediaController? {
        if (key != null) entries[key]?.let { return it.controller }
        return entries.values.firstOrNull { it.controller.playbackState?.state == PlaybackState.STATE_PLAYING }?.controller
            ?: entries.values.firstOrNull()?.controller
    }
}
