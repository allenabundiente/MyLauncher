package com.example.rigellauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.data.AppRepository
import com.example.rigellauncher.plugin.AppOverrides
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Holds the app index, the search query and the launch action. */
class AppListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)

    val apps: StateFlow<List<AppEntry>> = repository.apps

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _hiddenKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _labels = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Applies hidden icons and custom labels from the launcher settings. */
    fun setAppOverrides(hidden: Set<String>, labels: Map<String, String>) {
        _hiddenKeys.value = hidden.take(AppOverrides.MAX_ENTRIES).toSet()
        _labels.value = labels.entries.take(AppOverrides.MAX_ENTRIES)
            .associate { it.key to it.value.take(AppOverrides.MAX_LABEL) }
    }

    val visibleApps: StateFlow<List<AppEntry>> =
        combine(repository.apps, _query, _hiddenKeys, _labels) { list, rawQuery, hidden, labels ->
            val mapped = list.mapNotNull { app ->
                val key = AppOverrides.key(app.packageName, app.activityName)
                if (key in hidden) {
                    null
                } else {
                    val label = labels[key]
                    if (label != null) app.copy(label = label) else app
                }
            }
            val needle = rawQuery.trim()
            if (needle.isEmpty()) {
                mapped
            } else {
                mapped.filter {
                    it.label.contains(needle, ignoreCase = true) ||
                        it.packageName.contains(needle, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        repository.start()
    }

    fun onQueryChange(value: String) {
        _query.value = value.take(MAX_QUERY_LENGTH)
    }

    /** Reloads the app list, for example when the launcher returns to the foreground. */
    fun refresh() {
        repository.refresh()
    }

    /** Launches [app]. Must be called from the main thread. */
    fun launch(app: AppEntry): Boolean = repository.launch(app)

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }

    private companion object {
        const val MAX_QUERY_LENGTH = 64
    }
}
