package com.example.lynlauncher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build

/** One Android app shortcut (long-press shortcut) that belongs to another app. */
data class AppShortcut(
    val id: String,
    val packageName: String,
    val label: String,
)

/**
 * Reads and starts the Android app shortcuts of an app icon.
 * Shortcut access can be refused when LYN is not the default launcher.
 * All calls fail quietly and return no shortcuts in that case.
 */
object AppShortcuts {
    private const val MAX_SHORTCUTS = 6
    private const val MAX_LABEL = 28

    /** Enabled shortcuts of [packageName], up to six, in the order the app gives them. */
    fun list(context: Context, packageName: String): List<AppShortcut> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            val shortcuts = manager.getShortcuts(query, android.os.Process.myUserHandle()).orEmpty()
            shortcuts.asSequence()
                .filter { it.isEnabled && it.id.isNotBlank() }
                .map { info ->
                    val title = (info.shortLabel ?: info.longLabel)?.toString().orEmpty()
                        .filterNot { it.isISOControl() }
                        .trim()
                        .ifEmpty { info.id }
                        .take(MAX_LABEL)
                    AppShortcut(id = info.id, packageName = packageName, label = title)
                }
                .distinctBy { it.id }
                .take(MAX_SHORTCUTS)
                .toList()
        }.getOrDefault(emptyList())
    }

    /** Starts [shortcut]. Returns false when the app removed it or the system refused. */
    fun launch(context: Context, shortcut: AppShortcut): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        return runCatching {
            manager.startShortcut(
                shortcut.packageName,
                shortcut.id,
                null,
                null,
                android.os.Process.myUserHandle(),
            )
            true
        }.getOrDefault(false)
    }
}
