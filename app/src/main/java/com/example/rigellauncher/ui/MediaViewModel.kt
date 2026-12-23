package com.example.rigellauncher.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import com.example.rigellauncher.media.MediaSessionRepository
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
)

@Immutable
data class MediaUiState(
    val sessions: List<MediaSessionUi> = emptyList(),
    val selectedKey: String? = null,
    val hasAccess: Boolean = false,
) {
    /** The session for the player bar and the HOME card. The user can pick it in the carousel. */
    val selected: MediaSessionUi?
        get() = sessions.firstOrNull { it.key == selectedKey } ?: sessions.firstOrNull()
}

/**
 * Holds live media session state for HOME and MEDIA.
 * Reads active sessions through [RigelNotificationListener]; needs notification access to work.
 */
class MediaViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MediaSessionRepository(app.applicationContext)
    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState: StateFlow<MediaUiState> = _uiState.asStateFlow()

    // Keeps the bitmap conversion cheap when nothing on the artwork changed.
    private val artCache = HashMap<String, Pair<Bitmap, ImageBitmap>>()

    init {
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

    fun togglePlay() {
        repository.togglePlay(_uiState.value.selectedKey)
    }

    fun next() {
        repository.skipNext(_uiState.value.selectedKey)
    }

    fun previous() {
        repository.skipPrevious(_uiState.value.selectedKey)
    }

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
}
