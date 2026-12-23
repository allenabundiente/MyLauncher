package com.example.rigellauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.rigellauncher.data.AppEntry
import com.example.rigellauncher.data.AppRepository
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

    val visibleApps: StateFlow<List<AppEntry>> =
        combine(repository.apps, _query) { list, rawQuery ->
            val needle = rawQuery.trim()
            if (needle.isEmpty()) {
                list
            } else {
                list.filter {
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
