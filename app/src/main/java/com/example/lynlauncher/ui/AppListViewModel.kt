package com.example.lynlauncher.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.AppRepository
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.plugin.AppOrder
import com.example.lynlauncher.plugin.AppOverrides
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Holds the app index, the search query and the launch action. */
class AppListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val prefs = application.getSharedPreferences("lyn_prefs", Context.MODE_PRIVATE)

    val apps: StateFlow<List<AppEntry>> = repository.apps

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _hiddenKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _labels = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _order = MutableStateFlow(AppOrder.decode(prefs.getString(AppOrder.PREFS_KEY, null)))

    /** Applies hidden icons and custom labels from the launcher settings. */
    fun setAppOverrides(hidden: Set<String>, labels: Map<String, String>) {
        _hiddenKeys.value = hidden.take(AppOverrides.MAX_ENTRIES).toSet()
        _labels.value = labels.entries.take(AppOverrides.MAX_ENTRIES)
            .associate { it.key to it.value.take(AppOverrides.MAX_LABEL) }
    }

    val visibleApps: StateFlow<List<AppEntry>> =
        combine(repository.apps, _query, _hiddenKeys, _labels, _order) { list, rawQuery, hidden, labels, order ->
            val mapped = list.mapNotNull { app ->
                val key = AppOverrides.key(app.packageName, app.activityName)
                if (key in hidden) {
                    null
                } else {
                    val label = labels[key]
                    if (label != null) app.copy(label = label) else app
                }
            }
            // Saved order wins; apps that are not in it (new installs) stay at the end.
            val ordered = if (order.isEmpty()) {
                mapped
            } else {
                val indexByKey = HashMap<String, Int>(order.size)
                order.forEachIndexed { index, key -> indexByKey[key] = index }
                mapped.sortedBy { app -> indexByKey[AppOverrides.key(app.packageName, app.activityName)] ?: Int.MAX_VALUE }
            }
            val needle = rawQuery.trim()
            if (needle.isEmpty()) {
                ordered
            } else {
                ordered.filter {
                    it.label.contains(needle, ignoreCase = true) ||
                        it.packageName.contains(needle, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // CONFIG can add or remove web apps; reload the list when that list changes.
    private val webAppsListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
        if (shared == prefs && key == WebApps.KEY) repository.refresh()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(webAppsListener)
        repository.start()
    }

    fun onQueryChange(value: String) {
        _query.value = value.take(MAX_QUERY_LENGTH)
    }

    /** Applies a new visible order right away. Call [commitAppOrder] to save it. */
    fun applyVisibleOrder(apps: List<AppEntry>) {
        _order.value = AppOrder.sanitize(
            apps.map { AppOverrides.key(it.packageName, it.activityName) },
        )
    }

    /** Saves the current order to settings, so it survives restarts. */
    fun commitAppOrder() {
        prefs.edit().putString(AppOrder.PREFS_KEY, AppOrder.encode(_order.value)).apply()
    }

    /** Reloads the app list, for example when the launcher returns to the foreground. */
    fun refresh() {
        repository.refresh()
    }

    /** Launches [app]. Optional freeform [bounds] are used only when the caller checked support. */
    fun launch(app: AppEntry, bounds: Rect? = null): Boolean = repository.launch(app, bounds)

    /** Starts an installed app by package name, for example from a lyn://app/ link. */
    fun launchPackage(packageName: String): Boolean = repository.launchPackage(packageName)

    override fun onCleared() {
        prefs.unregisterOnSharedPreferenceChangeListener(webAppsListener)
        repository.close()
        super.onCleared()
    }

    private companion object {
        const val MAX_QUERY_LENGTH = 64
    }
}
