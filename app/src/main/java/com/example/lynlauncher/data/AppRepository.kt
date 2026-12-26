package com.example.lynlauncher.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Collator

/** One launchable app activity. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val isGame: Boolean = false,
    val favorite: Boolean = false,
)

/**
 * Lists launchable apps and launches them.
 * Watches package broadcasts, so the list stays current after installs and removals.
 */
class AppRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private var registered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    /** Registers package broadcasts and loads the first list. */
    fun start() {
        if (!registered) {
            val packageFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            // System broadcasts come from outside this app, so the receiver is exported.
            ContextCompat.registerReceiver(
                appContext,
                packageReceiver,
                packageFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )

            val localeFilter = IntentFilter(Intent.ACTION_LOCALE_CHANGED)
            ContextCompat.registerReceiver(
                appContext,
                packageReceiver,
                localeFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            registered = true
        }
        refresh()
    }

    /** Unregisters package broadcasts. Safe to call more than once. */
    fun stop() {
        if (registered) {
            runCatching { appContext.unregisterReceiver(packageReceiver) }
            registered = false
        }
    }

    /** Cancels pending work. Call after [stop] when the repository is no longer needed. */
    fun close() {
        stop()
        scope.cancel()
    }

    /** Reloads the app list on a background thread. */
    fun refresh() {
        scope.launch {
            refreshMutex.withLock {
                val loaded = runCatching { loadApps() }.getOrDefault(emptyList())
                _apps.value = loaded
            }
        }
    }

    /**
     * Starts [packageName] on the home task.
     * Returns false if the app is gone or does not accept a launch intent.
     */
    fun launch(app: AppEntry): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
            }
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
        )
        return try {
            appContext.startActivity(launchIntent)
            true
        } catch (e: RuntimeException) {
            // ActivityNotFoundException, SecurityException and similar failures.
            refresh()
            false
        }
    }

    /** Starts [packageName] from its launcher intent. Returns false if it is unknown or refuses. */
    fun launchPackage(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
        )
        return try {
            appContext.startActivity(launchIntent)
            true
        } catch (e: RuntimeException) {
            refresh()
            false
        }
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val entries = resolved.mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            // Do not list this launcher inside its own app index.
            if (activityInfo.packageName == appContext.packageName) return@mapNotNull null
            val label = runCatching { info.loadLabel(packageManager).toString().trim() }
                .getOrNull()
                .orEmpty()
                .ifEmpty { activityInfo.packageName }
            val appInfo: ApplicationInfo? = activityInfo.applicationInfo
            val isGame = appInfo != null && appInfo.category == ApplicationInfo.CATEGORY_GAME
            AppEntry(
                label = label,
                packageName = activityInfo.packageName,
                activityName = activityInfo.name,
                isGame = isGame,
            )
        }.distinctBy { it.packageName to it.activityName }

        val collator = Collator.getInstance()
        return entries.sortedWith { a, b ->
            val byLabel = collator.compare(a.label, b.label)
            if (byLabel != 0) byLabel else a.packageName.compareTo(b.packageName)
        }
    }
}
