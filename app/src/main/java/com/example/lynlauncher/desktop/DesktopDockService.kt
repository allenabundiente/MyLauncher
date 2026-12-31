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
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.example.lynlauncher.MainActivity
import com.example.lynlauncher.R
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.LauncherPackLoader
import com.example.lynlauncher.plugin.LoadedPacks
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.WidgetTints

/**
 * Optional persistent dock over other apps. It starts only after the user allows drawing over
 * other apps and turns the dock on in CONFIG > DESKTOP MODE. It shows a small strip with the
 * pinned apps on the left edge. The strip launches apps. It cannot move or close their windows.
 * Without the overlay permission the service stops itself at once.
 */
class DesktopDockService : Service() {

    private var windowManager: WindowManager? = null
    private var dockView: View? = null
    private var dockStrip: LinearLayout? = null
    private var dockBackground: GradientDrawable? = null
    private var dockDivider: View? = null
    private var dockClose: TextView? = null
    private var added = false
    private var pendingAdd = false
    @Volatile private var destroyed = false

    /** Palette, design style and background card choice for the strip. */
    private data class StripTheme(
        val palette: LynPalette,
        val style: String,
        val dockOpacity: Float,
        val dockTint: String,
    )

    /** Fill and border values for the strip background. */
    private data class StripColors(
        val fill: Int,
        val gradient: IntArray?,
        val border: Int,
        val borderWidth: Int,
    )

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
        if (!pendingAdd) {
            // The palette comes from pack files, so read it off the main thread.
            // A start while the strip is shown re-reads the theme, so color changes apply at once.
            pendingAdd = true
            val main = Handler(Looper.getMainLooper())
            Thread {
                val theme = resolveTheme()
                main.post {
                    pendingAdd = false
                    if (destroyed || !DesktopExtras.overlayGranted(this)) return@post
                    if (added) applyTheme(theme) else addDock(theme)
                }
            }.start()
        }
        return START_NOT_STICKY
    }

    /**
     * Active strip theme: the Dex theme when one is chosen, else the launcher theme.
     * Uses the design preset, custom themes, pack palette and system dark mode.
     */
    private fun resolveTheme(): StripTheme {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val loaded = runCatching { LauncherPackLoader(this).load() }.getOrNull() ?: LoadedPacks()
        val themes = runCatching {
            ThemeProfiles.decodePrefs(prefs.getString("custom_themes", null))
        }.getOrDefault(emptyList())
        val fallback = LynPalettes.cleanPreset(loaded.defaultDesign.preset)
        val launcherPreset = ThemeProfiles.cleanSelectedId(prefs.getString("design_preset", null), themes, fallback)
        // The strip belongs to desktop mode, so it follows the Dex theme when one is chosen.
        val dexTheme = DesktopTheme.clean(prefs.getString("desktop_theme", null), themes)
        val preset = if (dexTheme == DesktopTheme.FOLLOW) launcherPreset else dexTheme
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = runCatching {
            ThemeProfiles.paletteFor(preset, loaded.palette, themes, systemDark)
        }.getOrDefault(loaded.palette)
        val style = runCatching { ThemeProfiles.styleFor(preset, themes) }
            .getOrDefault(ThemeStyles.GLASS)
        // The strip is a dock: it is clear by default, like the desktop dock bar.
        val dockOpacity = prefs.getFloat("desktop_dock_opacity", Float.NaN)
            .takeIf { it.isFinite() }?.coerceIn(0f, 1f)
            ?: if (prefs.getBoolean("desktop_dock_background", false)) 1f else 0f
        val dockTint = WidgetTints.clean(prefs.getString("desktop_dock_tint", null))
        return StripTheme(palette, style, dockOpacity, dockTint)
    }

    /** Strip fill, border color and border width in pixels for the theme style. */
    private fun stripColors(theme: StripTheme, dp: (Int) -> Int): StripColors {
        val palette = theme.palette
        val clear = android.graphics.Color.TRANSPARENT
        val style = ThemeStyles.clean(theme.style)
        val border: Int
        val borderWidth: Int
        val baseAlpha: Float
        when (style) {
            ThemeStyles.FLAT -> {
                border = palette.surfaceContrast.toArgb()
                borderWidth = 0
                baseAlpha = 1f
            }
            ThemeStyles.OUTLINE -> {
                border = palette.accentCoral.copy(alpha = 0.85f).toArgb()
                borderWidth = dp(2)
                baseAlpha = 0.40f
            }
            ThemeStyles.NEO -> {
                border = palette.textOnDark.copy(alpha = 0.30f).toArgb()
                borderWidth = dp(1)
                baseAlpha = 0.96f
            }
            ThemeStyles.HUD -> {
                border = palette.accentCoral.copy(alpha = 0.85f).toArgb()
                borderWidth = dp(1)
                baseAlpha = 0.96f
            }
            else -> {
                border = palette.textOnDark.copy(alpha = 0.22f).toArgb()
                borderWidth = dp(1)
                baseAlpha = 0.90f
            }
        }
        val opacity = theme.dockOpacity.coerceIn(0f, 1f)
        // Clear dock: no fill, only the theme border shows. The fill is off by default.
        if (opacity <= 0.001f) return StripColors(clear, null, border, borderWidth)
        val tintId = WidgetTints.clean(theme.dockTint)
        if (tintId != WidgetTints.NONE) {
            // Hologram tint: a top-to-bottom tint gradient, like the widget base card.
            val tint = WidgetTints.color(tintId, palette.accentCoral) ?: palette.accentCoral
            val top = tint.copy(alpha = 0.58f * opacity).toArgb()
            val mid = tint.copy(alpha = 0.30f * opacity).toArgb()
            val bottom = tint.copy(alpha = 0.44f * opacity).toArgb()
            return StripColors(clear, intArrayOf(top, mid, bottom), border, borderWidth)
        }
        val fill = palette.surfaceContrast.copy(alpha = baseAlpha * opacity).toArgb()
        return StripColors(fill, null, border, borderWidth)
    }

    /** Applies the fill mode, border color and border width to one strip background. */
    private fun applyStripColors(background: GradientDrawable, colors: StripColors) {
        val gradient = colors.gradient
        if (gradient != null) {
            background.setColors(gradient)
            background.setGradientType(GradientDrawable.LINEAR_GRADIENT)
            background.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM)
        } else {
            background.setColor(colors.fill)
        }
        background.setStroke(colors.borderWidth, colors.border)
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

    private fun addDock(theme: StripTheme) {
        val wm = windowManager ?: return
        if (!DesktopExtras.overlayGranted(this)) return
        val dp: (Int) -> Int = { value ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics,
            ).toInt()
        }
        val palette = theme.palette
        // Colors and shape follow the Dex theme (or the launcher theme when Dex follows it).
        val colors = stripColors(theme, dp)
        val dividerColor = palette.surfaceSecondary.copy(alpha = 0.35f).toArgb()
        val closeTint = palette.accentAmber.toArgb()
        val stripBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
        }
        applyStripColors(stripBackground, colors)
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = stripBackground
        }
        var dividerView: View? = null
        val entries = dockApps().take(MAX_STRIP)
        entries.forEach { entry ->
            val image = ImageView(this).apply {
                setImageDrawable(entry.icon)
                contentDescription = entry.label
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(7), dp(7), dp(7), dp(7))
                setOnClickListener { openApp(entry) }
            }
            strip.addView(image, LinearLayout.LayoutParams(dp(46), dp(46)))
        }
        if (entries.isNotEmpty()) {
            val divider = View(this).apply { setBackgroundColor(dividerColor) }
            dividerView = divider
            strip.addView(
                divider,
                LinearLayout.LayoutParams(dp(26), dp(1)).apply {
                    topMargin = dp(3)
                    bottomMargin = dp(3)
                },
            )
        }
        // A close chip turns the dock off without opening LYN.
        val close = TextView(this).apply {
            text = "×"
            contentDescription = "Turn off the dock"
            setTextColor(closeTint)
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
            val mode = preferredModeId()
            if (mode != 0) preferredDisplayModeId = mode
        }
        val ok = runCatching { wm.addView(strip, params) }.isSuccess
        if (ok) {
            dockView = strip
            dockStrip = strip
            dockBackground = stripBackground
            dockDivider = dividerView
            dockClose = close
            added = true
        }
    }

    /** Highest refresh rate display mode id at the current resolution, or 0 when unknown. */
    @Suppress("DEPRECATION")
    private fun preferredModeId(): Int = runCatching {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        } ?: return@runCatching 0
        val current = display.mode ?: return@runCatching 0
        val modes = display.supportedModes ?: return@runCatching 0
        val sameSize = modes.filter {
            it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
        }
        (sameSize.ifEmpty { modes.toList() }).maxByOrNull { it.refreshRate }?.modeId ?: 0
    }.getOrDefault(0)

    /** Updates the live strip colors and shape when the Dex theme or launcher theme changes. */
    private fun applyTheme(theme: StripTheme) {
        val strip = dockStrip ?: return
        val dp: (Int) -> Int = { value ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics,
            ).toInt()
        }
        val palette = theme.palette
        val colors = stripColors(theme, dp)
        dockBackground?.let { background -> applyStripColors(background, colors) }
        dockDivider?.setBackgroundColor(palette.surfaceSecondary.copy(alpha = 0.35f).toArgb())
        dockClose?.setTextColor(palette.accentAmber.toArgb())
        strip.invalidate()
    }

    private data class DockEntry(val key: String, val label: String, val intent: Intent, val icon: Drawable?)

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
            out.add(DockEntry(key = clean, label = pkg, intent = intent, icon = icon))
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
                val key = AppOverrides.key(act.packageName, act.name)
                out.add(DockEntry(key = key, label = label ?: act.packageName, intent = intent, icon = icon))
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
    private fun openApp(entry: DockEntry) {
        recordRecent(entry.key)
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wantBounds = prefs.getBoolean("desktop_freeform_bounds", false) &&
            DesktopExtras.canSetLaunchBounds(this)
        val bounds = if (wantBounds) {
            val (w, h) = DesktopExtras.screenSize(this)
            DesktopExtras.launchBounds(w, h)
        } else {
            null
        }
        if (!DesktopExtras.startWithBounds(this, entry.intent, bounds)) {
            runCatching { startActivity(entry.intent) }
        }
    }

    /** Puts the app at the front of the saved desktop recent list. The launcher reads it on resume. */
    private fun recordRecent(key: String) {
        val clean = DesktopSettings.cleanAppKey(key) ?: return
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = DesktopSettings.decodeKeyList(
            prefs.getString("desktop_recent_apps", null),
            DesktopSettings.MAX_DOCK,
        ).orEmpty()
        if (current.firstOrNull() == clean) return
        val next = DesktopSettings.cleanKeyList(
            listOf(clean) + current.filterNot { it == clean },
            DesktopSettings.MAX_DOCK,
        )
        prefs.edit().putString("desktop_recent_apps", DesktopSettings.encodeKeyList(next)).apply()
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
        destroyed = true
        dockView?.let { view -> runCatching { windowManager?.removeView(view) } }
        dockView = null
        dockStrip = null
        dockBackground = null
        dockDivider = null
        dockClose = null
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
