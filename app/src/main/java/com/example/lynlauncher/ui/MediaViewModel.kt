package com.example.lynlauncher.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import com.example.lynlauncher.media.MediaSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One media session shown in the carousel. Artwork is null when the app gives no album art. */
@Immutable
data class MediaSessionUi(
    val key: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: ImageBitmap?,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

@Immutable
data class MediaUiState(
    val sessions: List<MediaSessionUi> = emptyList(),
    val selectedKey: String? = null,
    val hasAccess: Boolean = false,
    /** Music app picked in the MEDIA panel. Used to start playback when no session is active. */
    val musicAppPackage: String? = null,
    val musicAppLabel: String? = null,
) {
    /** The session for the player bar and the HOME card. The user can pick it in the carousel. */
    val selected: MediaSessionUi?
        get() = sessions.firstOrNull { it.key == selectedKey } ?: sessions.firstOrNull()
}

/**
 * Holds live media session state for HOME and MEDIA.
 * Reads active sessions through [LynNotificationListener]; needs notification access to work.
 * Keeps a picked music app, so play, pause, next and previous work when the app has no session yet.
 */
class MediaViewModel(app: Application) : AndroidViewModel(app) {

    private val appContext = app.applicationContext
    private val repository = MediaSessionRepository(appContext)
    private val prefs = appContext.getSharedPreferences("lyn_prefs", Context.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState: StateFlow<MediaUiState> = _uiState.asStateFlow()

    // Keeps the bitmap conversion cheap when nothing on the artwork changed.
    private val artCache = HashMap<String, Pair<Bitmap, ImageBitmap>>()

    init {
        val savedPackage = prefs.getString(KEY_MUSIC_APP, null)?.takeIf { it.isNotBlank() }
        _uiState.update {
            it.copy(
                musicAppPackage = savedPackage,
                musicAppLabel = savedPackage?.let { pkg -> labelFor(pkg) },
            )
        }
        repository.bind { refreshUi() }
    }

    /** Call when the launcher comes back to the foreground, e.g. after access was granted. */
    fun onResume() {
        repository.refresh()
        refreshUi()
    }

    fun select(key: String) {
        _uiState.update { state ->
            if (state.sessions.any { it.key == key }) state.copy(selectedKey = key) else state
        }
    }

    /**
     * Saves the music app picked in the popup and opens it.
     * If the app already has a session, play is sent to that session.
     */
    fun selectMusicApp(packageName: String, label: String) {
        prefs.edit().putString(KEY_MUSIC_APP, packageName).apply()
        _uiState.update { it.copy(musicAppPackage = packageName, musicAppLabel = label) }
        if (!repository.playPackage(packageName)) {
            launchMusicApp(packageName)
        }
    }

    /** Starts play on the active session, or opens the picked music app when no session exists. */
    fun togglePlay() {
        val state = _uiState.value
        val selected = state.selected
        if (selected != null) {
            repository.togglePlay(selected.key)
            return
        }
        val pkg = state.musicAppPackage ?: return
        if (!repository.playPackage(pkg)) launchMusicApp(pkg)
    }

    fun next() {
        val state = _uiState.value
        val selected = state.selected
        if (selected != null) {
            repository.skipNext(selected.key)
        } else {
            sendKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun previous() {
        val state = _uiState.value
        val selected = state.selected
        if (selected != null) {
            repository.skipPrevious(selected.key)
        } else {
            sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    /** Seeks the selected session to [fraction] of its track. Does nothing when there is no length. */
    fun seekToFraction(fraction: Float) {
        val selected = _uiState.value.selected ?: return
        if (selected.durationMs <= 0L) return
        repository.seekTo(selected.key, (selected.durationMs * fraction.coerceIn(0f, 1f)).toLong())
    }

    /** Sends a media key to the system. Works when the picked app is alive but has no session. */
    private fun sendKey(keyCode: Int) {
        if (_uiState.value.musicAppPackage == null && !_uiState.value.hasAccess) return
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun launchMusicApp(packageName: String) {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { appContext.startActivity(intent) }
    }

    private fun labelFor(packageName: String): String = runCatching {
        val info = appContext.packageManager.getApplicationInfo(packageName, 0)
        appContext.packageManager.getApplicationLabel(info).toString()
    }.getOrNull() ?: packageName

    private fun refreshUi() {
        val access = repository.hasAccess()
        val raw = if (access) repository.current() else emptyList()
        val liveKeys = raw.map { it.key }.toSet()
        artCache.keys.retainAll(liveKeys)

        val sessions = raw.map { session ->
            val art = session.artwork?.let { bitmap ->
                val cached = artCache[session.key]
                if (cached != null && cached.first === bitmap) {
                    cached.second
                } else {
                    bitmap.asImageBitmap().also { artCache[session.key] = bitmap to it }
                }
            }
            MediaSessionUi(
                key = session.key,
                packageName = session.packageName,
                title = session.title,
                artist = session.artist,
                isPlaying = session.isPlaying,
                artwork = art,
                positionMs = session.positionMs,
                durationMs = session.durationMs,
            )
        }

        _uiState.update { old ->
            val keep = old.selectedKey?.takeIf { key -> sessions.any { it.key == key } }
            val fallback = sessions.firstOrNull { it.isPlaying } ?: sessions.firstOrNull()
            old.copy(
                sessions = sessions,
                selectedKey = keep ?: fallback?.key,
                hasAccess = access,
            )
        }
    }

    override fun onCleared() {
        repository.unbind()
        super.onCleared()
    }

    private companion object {
        const val KEY_MUSIC_APP = "media_music_app"
    }
}
