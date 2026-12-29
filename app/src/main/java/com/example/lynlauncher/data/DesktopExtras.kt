package com.example.lynlauncher.data

import android.app.ActivityOptions
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.WindowManager
import com.example.lynlauncher.desktop.DesktopNavService

/**
 * Optional Desktop Mode extras that use Android features outside LYN:
 * freeform launch bounds, the overlay dock permission and Usage access.
 * Every call is checked and guarded, so a missing permission or feature never crashes.
 */
object DesktopExtras {
    /** Part of the screen a launch window takes, centered. */
    const val WINDOW_FRACTION = 0.72f
    /** Smallest side in pixels that is still a useful window. */
    const val MIN_SIDE = 240
    /** How many recent packages Usage access may return before LYN matches them to apps. */
    const val USAGE_LIMIT = 32
    private const val USAGE_WINDOW_MS = 7L * 24L * 60L * 60L * 1000L

    /** True when the tablet reports freeform window support. */
    fun freeformSupported(context: Context): Boolean = runCatching {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
    }.getOrDefault(false)

    /** Launch bounds need Android 11+ and freeform support. Else a normal launch is used. */
    fun canSetLaunchBounds(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && freeformSupported(context)

    /** Centered launch window for the screen size in pixels. Null for a bad screen size. */
    fun launchBounds(screenW: Int, screenH: Int): Rect? {
        if (screenW < MIN_SIDE || screenH < MIN_SIDE) return null
        val w = (screenW * WINDOW_FRACTION).toInt().coerceIn(MIN_SIDE, screenW)
        val h = (screenH * WINDOW_FRACTION).toInt().coerceIn(MIN_SIDE, screenH)
        val left = ((screenW - w) / 2).coerceAtLeast(0)
        val top = ((screenH - h) / 2).coerceAtLeast(0)
        return Rect(left, top, left + w, top + h)
    }

    /** Current screen size in pixels, from the current window metrics when available. */
    fun screenSize(context: Context): Pair<Int, Int> {
        val fallback = runCatching {
            val metrics = context.resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }.getOrDefault(0 to 0)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return fallback
        return runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                ?: return fallback
            val bounds = wm.currentWindowMetrics.bounds
            if (bounds.width() > 0 && bounds.height() > 0) bounds.width() to bounds.height() else fallback
        }.getOrDefault(fallback)
    }

    /**
     * Starts [intent] with a freeform launch window. Returns false when Android refuses,
     * so the caller can fall back to a normal launch. Android may ignore the bounds.
     */
    fun startWithBounds(context: Context, intent: Intent, bounds: Rect?): Boolean {
        if (bounds == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return runCatching {
            val options = ActivityOptions.makeBasic()
            options.setLaunchBounds(bounds)
            context.startActivity(intent, options.toBundle())
            true
        }.getOrDefault(false)
    }

    /** True when LYN is the default home app, so the native Home action belongs to LYN. */
    fun homeIsSelf(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    /** Opens the tablet home screen. Returns false when Android cannot open it. */
    fun openHome(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /** True when the optional LYN desktop navigation accessibility service is on. */
    fun navServiceEnabled(context: Context): Boolean {
        if (DesktopNavService.isConnected()) return true
        return runCatching {
            val resolver = context.contentResolver
            val on = Settings.Secure.getInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
            if (!on) {
                false
            } else {
                val raw = Settings.Secure.getString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ).orEmpty()
                val expected = ComponentName(context, DesktopNavService::class.java)
                raw.split(':').any { entry -> ComponentName.unflattenFromString(entry.trim()) == expected }
            }
        }.getOrDefault(false)
    }

    /** Opens Android accessibility settings for the optional desktop navigation service. */
    fun openNavSettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    /** True when the user allowed LYN to draw over other apps. */
    fun overlayGranted(context: Context): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    /** True when the user allowed LYN Usage access. */
    fun usageGranted(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Recent package names from Usage access, newest first. Empty when access is missing. */
    fun usageRecentPackages(context: Context): List<String> =
        usageRecentEntries(context).map { it.first }

    /**
     * Recent apps from Usage access with their last-used time in millis, newest first.
     * Apps last used at or before [after] are left out, so a cleared list stays clear.
     */
    fun usageRecentEntries(context: Context, after: Long = 0L): List<Pair<String, Long>> {
        if (!usageGranted(context)) return emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val now = System.currentTimeMillis()
        val stats = runCatching {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - USAGE_WINDOW_MS, now)
        }.getOrNull() ?: return emptyList()
        val latest = HashMap<String, Long>()
        stats.forEach { stat ->
            val pkg = stat.packageName ?: return@forEach
            if (pkg.isEmpty() || pkg == context.packageName) return@forEach
            val used = stat.lastTimeUsed
            if (used > 0 && used > after && used > (latest[pkg] ?: 0L)) latest[pkg] = used
        }
        return latest.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(USAGE_LIMIT)
    }
}
