package com.example.lynlauncher.desktop

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.lynlauncher.MainActivity
import com.example.lynlauncher.R
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.plugin.DesktopSettings

/**
 * Optional persistent dock over other apps. It starts only after the user allows drawing over
 * other apps and turns the dock on in CONFIG > DESKTOP MODE. It shows a small strip with the
 * pinned apps on the left edge. The strip launches apps. It cannot move or close their windows.
 * Without the overlay permission the service stops itself at once.
 */
class DesktopDockService : Service() {

    private var windowManager: WindowManager? = null
    private var dockView: View? = null
    private var added = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!DesktopExtras.overlayGranted(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        // A foreground service needs a live notification. START_NOT_STICKY: no restart after a kill.
        if (!showNotification()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!added) addDock()
        return START_NOT_STICKY
    }

    private fun showNotification(): Boolean {
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Desktop dock",
                NotificationManager.IMPORTANCE_LOW,
            )
            channel.description = "Shown while the LYN dock sits over other apps."
            manager.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("LYN desktop dock")
            .setContentText("The dock is shown over other apps. Tap to open LYN.")
            .setContentIntent(open)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        return runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        }.isSuccess
    }

    private fun addDock() {
        val wm = windowManager ?: return
        if (!DesktopExtras.overlayGranted(this)) return
        val dp: (Int) -> Int = { value ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics,
            ).toInt()
        }
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(22).toFloat()
                setColor(0xD91A1A1E.toInt())
                setStroke(dp(1), 0x66FFFFFF)
            }
        }
        dockApps().take(MAX_STRIP).forEach { entry ->
            val image = ImageView(this).apply {
                setImageDrawable(entry.icon)
                contentDescription = entry.label
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(7), dp(7), dp(7), dp(7))
                setOnClickListener { openApp(entry.intent) }
            }
            strip.addView(image, LinearLayout.LayoutParams(dp(46), dp(46)))
        }
        // A close chip turns the dock off without opening LYN.
        val close = TextView(this).apply {
            text = "×"
            contentDescription = "Turn off the dock"
            setTextColor(0xFFFFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(2), dp(4), dp(6))
            setOnClickListener { turnOff() }
        }
        strip.addView(close, LinearLayout.LayoutParams(dp(38), dp(38)))
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            x = dp(6)
            y = 0
        }
        val ok = runCatching { wm.addView(strip, params) }.isSuccess
        if (ok) {
            dockView = strip
            added = true
        }
    }

    private data class DockEntry(val label: String, val intent: Intent, val icon: Drawable?)

    /** Pinned apps from the desktop dock, or the first launchable apps when nothing is pinned. */
    private fun dockApps(): List<DockEntry> {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pinned = DesktopSettings.decodeKeyList(
            prefs.getString("desktop_dock_pins", null),
            DesktopSettings.MAX_DOCK,
        ).orEmpty()
        val out = ArrayList<DockEntry>()
        pinned.forEach { key ->
            val clean = DesktopSettings.cleanAppKey(key) ?: return@forEach
            val pkg = clean.substringBefore('/')
            val activity = clean.substringAfter('/', "")
            val intent = launchIntent(pkg, activity) ?: return@forEach
            val icon = runCatching {
                if (activity.isNotEmpty()) {
                    packageManager.getActivityIcon(ComponentName(pkg, activity))
                } else {
                    packageManager.getApplicationIcon(pkg)
                }
            }.getOrNull()
            out.add(DockEntry(label = pkg, intent = intent, icon = icon))
        }
        if (out.isEmpty()) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(query, 0)
                }
            }.getOrDefault(emptyList())
            resolved.forEach { info ->
                if (out.size >= 5) return@forEach
                val act = info.activityInfo ?: return@forEach
                if (act.packageName == packageName) return@forEach
                val intent = launchIntent(act.packageName, act.name) ?: return@forEach
                val icon = runCatching { info.loadIcon(packageManager) }.getOrNull()
                val label = runCatching { info.loadLabel(packageManager).toString() }.getOrNull()
                out.add(DockEntry(label = label ?: act.packageName, intent = intent, icon = icon))
            }
        }
        return out
    }

    private fun launchIntent(pkg: String, activity: String): Intent? {
        val intent = runCatching { packageManager.getLaunchIntentForPackage(pkg) }.getOrNull()
            ?: if (activity.isNotEmpty()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(pkg, activity)
                }
            } else {
                null
            }
        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return intent
    }

    /** Opens an app in the chosen freeform window when the option is on, else a normal launch. */
    private fun openApp(intent: Intent) {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wantBounds = prefs.getBoolean("desktop_freeform_bounds", false) &&
            DesktopExtras.canSetLaunchBounds(this)
        val bounds = if (wantBounds) {
            val (w, h) = DesktopExtras.screenSize(this)
            DesktopExtras.launchBounds(w, h)
        } else {
            null
        }
        if (!DesktopExtras.startWithBounds(this, intent, bounds)) {
            runCatching { startActivity(intent) }
        }
    }

    /** Saves the dock off and stops. CONFIG reads the saved value on the next resume. */
    private fun turnOff() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("desktop_overlay_dock", false)
            .apply()
        stopSelf()
    }

    override fun onDestroy() {
        dockView?.let { view -> runCatching { windowManager?.removeView(view) } }
        dockView = null
        added = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val PREFS = "lyn_prefs"
        private const val CHANNEL_ID = "lyn_desktop_dock"
        private const val NOTIFICATION_ID = 4101
        private const val MAX_STRIP = 6

        /** Starts the overlay dock. Does nothing without the overlay permission. */
        fun start(context: Context) {
            if (!DesktopExtras.overlayGranted(context)) return
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, DesktopDockService::class.java),
                )
            }
        }

        /** Stops the overlay dock. Safe when it is not running. */
        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, DesktopDockService::class.java)) }
        }
    }
}
