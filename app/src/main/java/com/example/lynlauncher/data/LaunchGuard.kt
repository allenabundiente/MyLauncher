package com.example.lynlauncher.data

import android.content.Context
import android.os.Process
import java.io.File
import java.util.Date

/**
 * Saves the last fatal crash to a small text file so the user can share it.
 * The handler writes the file, then hands the crash to Android as before.
 */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 32 * 1024

    @Volatile
    private var installed = false

    /** Installs the handler once per process. Safe to call on every activity create. */
    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            installed = true
            val app = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching { write(app, thread.name, throwable) }
                if (previous != null) {
                    previous.uncaughtException(thread, throwable)
                } else {
                    Process.killProcess(Process.myPid())
                    kotlin.system.exitProcess(10)
                }
            }
        }
    }

    /** Returns the saved crash text, or null when there is none. */
    fun read(context: Context): String? = runCatching {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.isFile) return@runCatching null
        file.readText().takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun write(context: Context, threadName: String, throwable: Throwable) {
        val version = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${info.longVersionCode})"
        }.getOrDefault("unknown")
        val text = buildString {
            append("LYN ")
            append(version)
            append(" crash at ")
            append(Date().toString())
            append(" on thread ")
            append(threadName)
            append("\n\n")
            append(throwable.stackTraceToString())
        }.take(MAX_CHARS)
        val file = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(text)
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) file.writeText(text)
    }
}

/**
 * Guards the first frame of a launch. If the last launch with desktop mode on never
 * reached its first frame, the app crashed in desktop mode. The next launch then turns
 * desktop mode off, so the user gets a working home screen and a recovery dialog.
 */
object LaunchGuard {
    private const val PREFS = "lyn_launch_guard"
    private const val APP_PREFS = "lyn_prefs"
    private const val KEY_DESKTOP_ON = "desktop_mode_on"
    private const val KEY_IN_PROGRESS = "in_progress"
    private const val KEY_IN_PROGRESS_DESKTOP = "in_progress_desktop"
    private const val KEY_IN_PROGRESS_TOKEN = "in_progress_token"
    private const val KEY_PENDING_RECOVERY = "pending_recovery"
    private const val KEY_LAST_VERSION_CODE = "last_version_code"
    private const val KEY_LAST_VERSION_NAME = "last_version_name"
    private const val KEY_SNAPSHOT_SAVED_AT = "snapshot_saved_at"
    private const val KEY_SNAPSHOT_FROM_VERSION = "snapshot_from_version"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun appPrefs(context: Context) =
        context.applicationContext.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)

    /**
     * Starts a guarded launch before the UI is built. Returns a token for [markOpened].
     * When the last desktop launch failed, desktop mode is turned off and recovery stays pending
     * until the user chooses an action in the recovery dialog.
     */
    fun begin(context: Context): Long {
        val guard = prefs(context)
        val app = appPrefs(context)
        val previousFailed = guard.getBoolean(KEY_IN_PROGRESS, false) &&
            guard.getBoolean(KEY_IN_PROGRESS_DESKTOP, false)
        if (previousFailed) {
            app.edit().putBoolean(KEY_DESKTOP_ON, false).apply()
            guard.edit()
                .putBoolean(KEY_PENDING_RECOVERY, true)
                .putBoolean(KEY_IN_PROGRESS, false)
                .apply()
        }
        val token = System.currentTimeMillis()
        val desktopOn = app.getBoolean(KEY_DESKTOP_ON, false)
        guard.edit()
            .putBoolean(KEY_IN_PROGRESS, true)
            .putBoolean(KEY_IN_PROGRESS_DESKTOP, desktopOn)
            .putLong(KEY_IN_PROGRESS_TOKEN, token)
            .apply()
        return token
    }

    /** Marks this launch as safe after the first frame is drawn. */
    fun markOpened(context: Context, token: Long) {
        val guard = prefs(context)
        if (guard.getLong(KEY_IN_PROGRESS_TOKEN, 0L) != token) return
        guard.edit().putBoolean(KEY_IN_PROGRESS, false).apply()
    }

    /** True when the last desktop launch failed and the user has not answered yet. */
    fun pendingRecovery(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PENDING_RECOVERY, false)

    /** Clears the recovery prompt after the user chooses what to do. */
    fun consumeRecovery(context: Context) {
        prefs(context).edit().putBoolean(KEY_PENDING_RECOVERY, false).apply()
    }

    /** Last app version code that ran, or 0 on the first start after install. */
    fun lastVersionCode(context: Context): Long =
        prefs(context).getLong(KEY_LAST_VERSION_CODE, 0L)

    /** Version name that ran before the current update. */
    fun lastVersionName(context: Context): String =
        prefs(context).getString(KEY_LAST_VERSION_NAME, "").orEmpty()

    fun recordVersion(context: Context, code: Long, name: String) {
        prefs(context).edit()
            .putLong(KEY_LAST_VERSION_CODE, code)
            .putString(KEY_LAST_VERSION_NAME, name)
            .apply()
    }

    fun recordSnapshot(context: Context, savedAt: Long, fromVersion: String) {
        prefs(context).edit()
            .putLong(KEY_SNAPSHOT_SAVED_AT, savedAt)
            .putString(KEY_SNAPSHOT_FROM_VERSION, fromVersion)
            .apply()
    }

    fun snapshotSavedAt(context: Context): Long =
        prefs(context).getLong(KEY_SNAPSHOT_SAVED_AT, 0L)

    fun snapshotFromVersion(context: Context): String =
        prefs(context).getString(KEY_SNAPSHOT_FROM_VERSION, "").orEmpty()
}
