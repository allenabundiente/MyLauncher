package com.example.lynlauncher.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One web app added by the user, or one browser home-screen shortcut added as an app. */
data class WebApp(
    val id: String,
    val label: String,
    val url: String = "",
    val browserPackage: String = "",
    val shortcutId: String = "",
    /** Browser that opens a typed link. Empty means the default browser. */
    val linkBrowser: String = "",
    /** Goes up when the icon changes, so icon caches reload the new image. */
    val iconRev: Int = 0,
) {
    val isShortcut: Boolean get() = browserPackage.isNotEmpty() && shortcutId.isNotEmpty()
}

/** One installed browser the user can pick for a typed link. */
data class BrowserChoice(
    val packageName: String,
    val label: String,
)

/**
 * One browser "Add to home screen" request (ACTION_CONFIRM_PIN_SHORTCUT), ready for the user
 * to allow or cancel. Holds the system request, so it can be accepted only after the user taps ADD.
 * Label, browser name and link are checked and clamped for display.
 */
class WebPinRequest internal constructor(
    private val raw: LauncherApps.PinItemRequest,
    private val info: ShortcutInfo,
    val label: String,
    val browserPackage: String,
    val browserName: String,
    val link: String?,
    val shortcutId: String,
    val alreadyAdded: Boolean,
    val listFull: Boolean,
) {
    /**
     * Pins the shortcut in Android, then adds it to the LYN web apps.
     * Returns the web app, or null when the system refuses, the list is full or the data is bad.
     * Does not accept the request when the list is full.
     */
    fun accept(context: Context): WebApp? {
        if (listFull) return null
        val accepted = runCatching { raw.accept() }.getOrDefault(false)
        if (!accepted) return null
        return WebApps.addShortcut(context, pinnedInfo(context) ?: info)
    }

    /** Fresh pinned shortcut after accept, so the saved icon and label are current. */
    private fun pinnedInfo(context: Context): ShortcutInfo? {
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return null
        return runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(browserPackage)
                .setShortcutIds(listOf(shortcutId))
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            manager.getShortcuts(query, Process.myUserHandle()).orEmpty().firstOrNull()
        }.getOrNull()
    }
}

/**
 * Website apps that LYN shows like normal apps.
 * An app is either a link (opens in the default browser) or a pinned browser shortcut
 * (opens with the same intent the browser pinned). No network, no pack code, no data leaves the phone.
 * Every id, label, link and shortcut is checked and clamped. Bad stored data is skipped.
 */
object WebApps {
    const val PREFS = "lyn_prefs"
    const val KEY = "web_apps"
    const val MAX_APPS = 24
    const val MAX_LABEL = 40
    const val MAX_URL = 500
    const val MAX_ID = 24
    const val ACTIVITY_NAME = "web"

    private const val PREFIX = "lynweb."
    private const val MAX_SHORTCUT_ID = 128
    private const val MAX_SHORTCUTS = 24
    private const val MAX_BROWSER_SCAN = 16
    private const val MAX_BROWSER_CHOICES = 24
    private const val MAX_ICON_BYTES = 512 * 1024
    private const val MAX_PICK_BYTES = 8 * 1024 * 1024
    private const val ICON_PX = 96
    private const val PICK_ICON_PX = 192

    private val ID = Regex("^[a-z0-9_]{1,24}$")
    private val PACKAGE = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
    private val SHORTCUT_ID = Regex("^[A-Za-z0-9_.:-]{1,128}$")
    private val HOST = Regex("^[A-Za-z0-9.-]+$")

    private val KNOWN_BROWSERS = listOf(
        "com.brave.browser",
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "com.sec.android.app.sbrowser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser",
        "com.duckduckgo.mobile.android",
    )

    private val BADGE_COLORS = intArrayOf(
        0xFFE57E57.toInt(),
        0xFFF5BE6B.toInt(),
        0xFF8BE9FF.toInt(),
        0xFFB4FF5C.toInt(),
        0xFFB36BFF.toInt(),
        0xFFEC5E68.toInt(),
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun cleanId(raw: String?): String? = raw?.trim()?.lowercase()?.takeIf { ID.matches(it) }

    fun cleanLabel(raw: String?): String =
        (raw ?: "").filterNot { it.isISOControl() }.trim().take(MAX_LABEL)

    /** Accepts only an http or https link. A missing scheme becomes https. */
    fun cleanUrl(raw: String?): String? {
        val text = (raw ?: "").filterNot { it.isISOControl() }.trim().take(MAX_URL)
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        val withScheme = if ("://" in text) text else "https://$text"
        if (withScheme.length > MAX_URL) return null
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.userInfo != null) return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.isEmpty() || host.length > 253 || !HOST.matches(host)) return null
        if ('.' !in host && host != "localhost") return null
        return withScheme
    }

    fun packageOf(id: String): String = "$PREFIX$id"

    fun idFromPackage(packageName: String): String? {
        if (!packageName.startsWith(PREFIX) || !PACKAGE.matches(packageName)) return null
        return cleanId(packageName.removePrefix(PREFIX))
    }

    fun isSyntheticPackage(packageName: String): Boolean = idFromPackage(packageName) != null

    fun toAppEntry(web: WebApp): AppEntry = AppEntry(
        label = web.label,
        packageName = packageOf(web.id),
        activityName = ACTIVITY_NAME,
        webUrl = web.url.ifEmpty { null },
        shortcutPackage = web.browserPackage.ifEmpty { null },
        shortcutId = web.shortcutId.ifEmpty { null },
        webIconRev = web.iconRev,
    )

    private fun newId(existing: List<WebApp>): String {
        val used = existing.map { it.id }.toSet()
        var n = 1
        while (n <= MAX_APPS * 4) {
            val id = "web_$n"
            if (id !in used) return id
            n += 1
        }
        return "web_${System.currentTimeMillis() % 100000}"
    }

    fun list(context: Context): List<WebApp> =
        decodePrefs(runCatching { prefs(context).getString(KEY, null) }.getOrNull())

    fun find(context: Context, id: String): WebApp? {
        val clean = cleanId(id) ?: return null
        return list(context).firstOrNull { it.id == clean }
    }

    fun findByPackage(context: Context, packageName: String): WebApp? {
        val id = idFromPackage(packageName) ?: return null
        return find(context, id)
    }

    /** Adds a website app. Returns null for a bad name or link, or a full list. */
    fun add(context: Context, label: String, url: String): WebApp? {
        val cleanName = cleanLabel(label)
        if (cleanName.isEmpty()) return null
        val cleanLink = cleanUrl(url) ?: return null
        val existing = list(context)
        if (existing.size >= MAX_APPS) return null
        val web = WebApp(id = newId(existing), label = cleanName, url = cleanLink)
        save(context, existing + web)
        return web
    }

    fun remove(context: Context, id: String) {
        val clean = cleanId(id) ?: return
        val existing = list(context)
        val next = existing.filterNot { it.id == clean }
        if (next.size == existing.size) return
        save(context, next)
        runCatching { iconFile(context, clean)?.delete() }
    }

    /**
     * Edits a web app. A typed link takes a new name, link and optional browser package
     * (empty means the default browser). A browser shortcut takes a new name only.
     * Returns null for a bad id, name, link, browser package or an unknown web app.
     */
    fun update(context: Context, id: String, label: String, url: String, openWith: String = ""): WebApp? {
        val clean = cleanId(id) ?: return null
        val existing = list(context)
        val old = existing.firstOrNull { it.id == clean } ?: return null
        val cleanName = cleanLabel(label)
        if (cleanName.isEmpty()) return null
        val updated = if (old.isShortcut) {
            old.copy(label = cleanName)
        } else {
            val cleanLink = cleanUrl(url) ?: return null
            val pkg = openWith.trim()
            if (pkg.isNotEmpty() && !PACKAGE.matches(pkg)) return null
            old.copy(label = cleanName, url = cleanLink, linkBrowser = pkg)
        }
        save(context, existing.map { if (it.id == clean) updated else it })
        return updated
    }

    /**
     * Saves a picked image as the icon of a web app. The image is copied into app storage with
     * [ArtStorage], checked as a real image under 8 MB, cropped to a centered square, shrunk to a
     * small PNG and saved as the web app icon. Returns false for a bad id, an unknown web app or a bad image.
     */
    fun setIcon(context: Context, id: String, uri: Uri): Boolean {
        val clean = cleanId(id) ?: return false
        val existing = list(context)
        val web = existing.firstOrNull { it.id == clean } ?: return false
        val picked = ArtStorage.save(
            context,
            uri,
            fileName = "webapp_${clean}_pick",
            maxBytes = MAX_PICK_BYTES,
        ) ?: return false
        val ok = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(picked, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= PICK_ICON_PX && bounds.outHeight / (sample * 2) >= PICK_ICON_PX) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                picked,
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return@runCatching false
            val bitmap = squareCrop(decoded, PICK_ICON_PX)
            val out = File(context.filesDir, "webapp_$clean.png")
            val tmp = File(context.filesDir, "webapp_$clean.png.tmp")
            tmp.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
            if (!tmp.isFile || tmp.length() <= 0L || tmp.length() > MAX_ICON_BYTES) {
                tmp.delete()
                return@runCatching false
            }
            if (out.exists()) out.delete()
            tmp.renameTo(out)
        }.getOrDefault(false)
        ArtStorage.delete(context, picked)
        if (!ok) return false
        val rev = (web.iconRev + 1).coerceAtLeast(1)
        save(context, existing.map { if (it.id == clean) it.copy(iconRev = rev) else it })
        return true
    }

    /**
     * Removes the saved icon image of a web app, so it shows its letter tile again.
     * Returns false for a bad id or an unknown web app. Nothing else changes.
     */
    fun removeIcon(context: Context, id: String): Boolean {
        val clean = cleanId(id) ?: return false
        val existing = list(context)
        val web = existing.firstOrNull { it.id == clean } ?: return false
        runCatching { iconFile(context, clean)?.delete() }
        runCatching {
            File(context.filesDir, "webapp_${clean}_pick").delete()
            File(context.filesDir, "webapp_$clean.png.tmp").delete()
        }
        val rev = (web.iconRev + 1).coerceAtLeast(1)
        save(context, existing.map { if (it.id == clean) it.copy(iconRev = rev) else it })
        return true
    }

    /** Installed browsers for the OPEN LINK WITH picker, sorted by name. */
    fun browsers(context: Context): List<BrowserChoice> {
        val pm = context.packageManager
        val resolved = runCatching { browserPackages(context, pm) }.getOrDefault(emptyList())
        return (resolved + KNOWN_BROWSERS)
            .map { it.trim() }
            .filter { PACKAGE.matches(it) }
            .distinct()
            .filter { pkg -> runCatching { pm.getApplicationInfo(pkg, 0) }.isSuccess }
            .map { pkg -> BrowserChoice(packageName = pkg, label = browserName(context, pkg)) }
            .sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
            .take(MAX_BROWSER_CHOICES)
    }

    /** Browser app name for display in CONFIG. Empty for a bad package. */
    fun browserLabel(context: Context, pkg: String): String =
        if (PACKAGE.matches(pkg)) browserName(context, pkg) else ""

    /**
     * Opens a link with the chosen browser, or the default browser when no browser is chosen,
     * the chosen package is bad, or the chosen browser refuses to open it.
     */
    fun openUrl(context: Context, url: String, browserPackage: String = ""): Boolean {
        val clean = cleanUrl(url) ?: return false
        val pkg = browserPackage.trim().takeIf { PACKAGE.matches(it) }
        if (pkg != null) {
            val chosen = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (runCatching { context.startActivity(chosen) }.isSuccess) return true
        }
        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
    }

    /** Adds a pinned browser shortcut (for example a site added from Brave) as an app. */
    fun addShortcut(context: Context, info: ShortcutInfo): WebApp? {
        val pkg = info.getPackage().trim()
        val shortcutId = info.id?.trim().orEmpty()
        if (!PACKAGE.matches(pkg) || !SHORTCUT_ID.matches(shortcutId)) return null
        val existing = list(context)
        existing.firstOrNull { it.browserPackage == pkg && it.shortcutId == shortcutId }?.let { return it }
        if (existing.size >= MAX_APPS) return null
        val web = WebApp(
            id = newId(existing),
            label = shortcutLabel(info),
            browserPackage = pkg,
            shortcutId = shortcutId,
        )
        save(context, existing + web)
        runCatching {
            val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val drawable = manager?.getShortcutIconDrawable(info, iconDensity(context))
            if (drawable != null) saveIcon(context, web.id, drawable)
        }
        return web
    }

    /**
     * Reads a system pin-shortcut request from a browser. Returns null for bad intents, other
     * request types, non-browser packages, bad shortcut data and missing shortcut permission.
     * It never calls accept: the user must allow the request in the confirm dialog.
     */
    fun readPinRequest(context: Context, intent: Intent?): WebPinRequest? {
        if (intent == null || intent.action != LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT) return null
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return null
        if (!runCatching { manager.hasShortcutHostPermission() }.getOrDefault(false)) return null
        val raw = runCatching { manager.getPinItemRequest(intent) }.getOrNull() ?: return null
        if (!runCatching { raw.isValid }.getOrDefault(false)) return null
        if (runCatching { raw.requestType }.getOrNull() != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) return null
        val info = runCatching { raw.shortcutInfo }.getOrNull() ?: return null
        val pkg = info.getPackage()?.trim().orEmpty()
        val sid = info.id?.trim().orEmpty()
        if (!PACKAGE.matches(pkg) || !SHORTCUT_ID.matches(sid)) return null
        if (!isBrowserPackage(context, pkg)) return null
        val existing = list(context)
        val already = existing.any { it.browserPackage == pkg && it.shortcutId == sid }
        val data = runCatching { info.intent?.data }.getOrNull()
        val scheme = data?.scheme?.lowercase()
        val link = if (scheme == "http" || scheme == "https") cleanUrl(data.toString()) else null
        return WebPinRequest(
            raw = raw,
            info = info,
            label = shortcutLabel(info),
            browserPackage = pkg,
            browserName = browserName(context, pkg),
            link = link,
            shortcutId = sid,
            alreadyAdded = already,
            listFull = !already && existing.size >= MAX_APPS,
        )
    }

    /** True when the package is an installed browser that can pin web shortcuts. */
    private fun isBrowserPackage(context: Context, pkg: String): Boolean {
        if (pkg in KNOWN_BROWSERS) return true
        val pm = context.packageManager
        return pkg in runCatching { browserPackages(context, pm) }.getOrDefault(emptyList())
    }

    /** Browser app name for the confirm dialog. Falls back to the package name. */
    private fun browserName(context: Context, pkg: String): String {
        val pm = context.packageManager
        val label = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrNull()
        return cleanLabel(label).ifEmpty { pkg.take(MAX_LABEL) }
    }

    fun shortcutLabel(info: ShortcutInfo): String {
        val short = info.shortLabel?.toString().orEmpty()
        val long = info.longLabel?.toString().orEmpty()
        return cleanLabel(short.ifBlank { long }).ifEmpty {
            cleanLabel(info.getPackage()).ifEmpty { "WEB APP" }
        }
    }

    /** True when a browser app is installed and may have pinned shortcuts. */
    fun hasShortcutAccess(context: Context): Boolean {
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
        return runCatching { manager.hasShortcutHostPermission() }.getOrDefault(false)
    }

    /** Pinned web shortcuts from installed browsers. Empty without shortcut host permission. */
    fun pinnedShortcuts(context: Context): List<ShortcutInfo> {
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return emptyList()
        if (!runCatching { manager.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        val pm = context.packageManager
        val browsers = runCatching { browserPackages(context, pm) }.getOrDefault(emptyList())
        val packages = (browsers + KNOWN_BROWSERS)
            .map { it.trim() }
            .filter { PACKAGE.matches(it) }
            .distinct()
            .take(MAX_BROWSER_SCAN)
        val out = ArrayList<ShortcutInfo>()
        for (pkg in packages) {
            if (out.size >= MAX_SHORTCUTS) break
            val query = LauncherApps.ShortcutQuery()
                .setPackage(pkg)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val found = runCatching { manager.getShortcuts(query, Process.myUserHandle()) }
                .getOrNull()
                .orEmpty()
            for (info in found) {
                if (out.size >= MAX_SHORTCUTS) break
                if (!info.isPinned || info.isCached || info.isDeclaredInManifest || info.isDynamic) continue
                if (info.id.isNullOrBlank()) continue
                out.add(info)
            }
        }
        return out.distinctBy { it.getPackage() + "/" + it.id }
    }

    private fun browserPackages(context: Context, pm: PackageManager): List<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved.mapNotNull { info -> info.activityInfo?.packageName }
    }

    /** True when the web app can still open. Shortcut apps are checked when permission allows. */
    fun isAvailable(context: Context, web: WebApp): Boolean {
        if (web.url.isNotEmpty() && cleanUrl(web.url) != null) return true
        if (!web.isShortcut) return false
        if (!hasShortcutAccess(context)) return true
        return shortcutInfo(context, web) != null
    }

    private fun shortcutInfo(context: Context, web: WebApp): ShortcutInfo? {
        if (!web.isShortcut) return null
        val pkg = web.browserPackage
        val id = web.shortcutId
        if (!PACKAGE.matches(pkg) || !SHORTCUT_ID.matches(id)) return null
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return null
        return runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(pkg)
                .setShortcutIds(listOf(id))
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            manager.getShortcuts(query, Process.myUserHandle()).orEmpty().firstOrNull()
        }.getOrNull()
    }

    /** Starts a pinned shortcut. Returns false when it is gone or the system refuses. */
    fun startShortcut(context: Context, packageName: String, shortcutId: String): Boolean {
        if (!PACKAGE.matches(packageName) || !SHORTCUT_ID.matches(shortcutId)) return false
        val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
        return runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setShortcutIds(listOf(shortcutId))
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val info = manager.getShortcuts(query, Process.myUserHandle()).orEmpty().firstOrNull()
                ?: return@runCatching false
            manager.startShortcut(info, null, null)
            true
        }.getOrDefault(false)
    }

    /** Saved icon of a shortcut web app, small and inside app storage. */
    fun iconFile(context: Context, id: String): File? {
        val clean = cleanId(id) ?: return null
        return runCatching {
            val root = context.filesDir.canonicalFile
            val file = File(root, "webapp_$clean.png").canonicalFile
            if (!file.path.startsWith(root.path + File.separator)) return null
            if (!file.isFile || file.length() <= 0L || file.length() > MAX_ICON_BYTES) return null
            file
        }.getOrNull()
    }

    private fun saveIcon(context: Context, id: String, drawable: Drawable) {
        val clean = cleanId(id) ?: return
        runCatching {
            val bitmap = drawable.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
            val tmp = File(context.filesDir, "webapp_$clean.png.tmp")
            val out = File(context.filesDir, "webapp_$clean.png")
            tmp.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
            if (out.exists()) out.delete()
            tmp.renameTo(out)
        }
    }

    /** Bitmap icon for a web app: saved shortcut icon, live shortcut icon, or null. */
    fun iconBitmap(context: Context, web: WebApp, sizePx: Int = 168): Bitmap? {
        val px = sizePx.coerceIn(32, 512)
        iconFile(context, web.id)?.let { file ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
                val decoded = runCatching {
                    BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
                }.getOrNull()
                if (decoded != null) return fit(decoded, px)
            }
        }
        if (web.isShortcut) {
            val manager = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val info = shortcutInfo(context, web)
            val drawable = if (manager != null && info != null) {
                runCatching { manager.getShortcutIconDrawable(info, iconDensity(context)) }.getOrNull()
            } else {
                null
            }
            if (drawable != null) {
                return runCatching { drawable.toBitmap(px, px, Bitmap.Config.ARGB_8888) }.getOrNull()
            }
        }
        return null
    }

    /** Drawable icon for a web app. Never null: falls back to a letter tile. */
    fun iconDrawable(context: Context, web: WebApp, sizePx: Int = 168): Drawable {
        val bitmap = iconBitmap(context, web, sizePx)
        if (bitmap != null) return BitmapDrawable(context.resources, bitmap)
        return monogramDrawable(context, web.label, web.url.ifEmpty { web.id }, sizePx)
    }

    /** Letter tile used when a web app has no icon of its own. */
    fun monogramDrawable(context: Context, label: String, seed: String, sizePx: Int = 168): Drawable {
        val size = sizePx.coerceIn(48, 384)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val color = BADGE_COLORS[(seed.hashCode() and Int.MAX_VALUE) % BADGE_COLORS.size]
        paint.color = color
        val radius = size * 0.28f
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        val text = label.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "W"
        paint.color = Color.rgb(19, 17, 15)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size * 0.52f
        val baseline = size / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, size / 2f, baseline, paint)
        return BitmapDrawable(context.resources, bitmap)
    }

    /** Center square crop, then scale to [px] by [px] for icons. Falls back to the source bitmap. */
    private fun squareCrop(bitmap: Bitmap, px: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return bitmap
        val side = minOf(w, h)
        val square = if (w == h) {
            bitmap
        } else {
            runCatching {
                Bitmap.createBitmap(bitmap, (w - side) / 2, (h - side) / 2, side, side)
            }.getOrDefault(bitmap)
        }
        if (square.width == px && square.height == px) return square
        return runCatching {
            Bitmap.createScaledBitmap(square, px, px, true)
        }.getOrDefault(square)
    }

    private fun fit(bitmap: Bitmap, px: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0 || (w <= px && h <= px)) return bitmap
        val scale = px.toFloat() / maxOf(w, h)
        return runCatching {
            Bitmap.createScaledBitmap(
                bitmap,
                (w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1),
                true,
            )
        }.getOrDefault(bitmap)
    }

    private fun iconDensity(context: Context): Int =
        runCatching { context.resources.displayMetrics.densityDpi }.getOrDefault(160).coerceIn(72, 640)

    fun save(context: Context, list: List<WebApp>) {
        runCatching { prefs(context).edit().putString(KEY, encode(list).toString()).apply() }
    }

    fun encode(list: List<WebApp>): JSONArray {
        val arr = JSONArray()
        list.take(MAX_APPS).forEach { web ->
            val id = cleanId(web.id) ?: return@forEach
            val label = cleanLabel(web.label)
            if (label.isEmpty()) return@forEach
            val url = cleanUrl(web.url).orEmpty()
            val pkg = web.browserPackage.takeIf { PACKAGE.matches(it) }.orEmpty()
            val sid = web.shortcutId.takeIf { SHORTCUT_ID.matches(it) }.orEmpty()
            val shortcutOk = pkg.isNotEmpty() && sid.isNotEmpty()
            if (url.isEmpty() && !shortcutOk) return@forEach
            val openPkg = web.linkBrowser.takeIf { PACKAGE.matches(it) }.orEmpty()
            val obj = JSONObject()
            obj.put("id", id)
            obj.put("label", label)
            if (url.isNotEmpty()) obj.put("url", url)
            if (shortcutOk) {
                obj.put("browser", pkg)
                obj.put("shortcut", sid)
            } else if (openPkg.isNotEmpty()) {
                obj.put("openWith", openPkg)
            }
            if (web.iconRev > 0) obj.put("iconRev", web.iconRev)
            arr.put(obj)
        }
        return arr
    }

    fun decode(raw: String?): List<WebApp> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<WebApp>()
        val used = HashSet<String>()
        for (i in 0 until minOf(arr.length(), MAX_APPS * 2)) {
            if (out.size >= MAX_APPS) break
            val obj = arr.optJSONObject(i) ?: continue
            val id = cleanId(obj.optString("id", "")) ?: continue
            if (!used.add(id)) continue
            val label = cleanLabel(obj.optString("label", ""))
            if (label.isEmpty()) continue
            val url = cleanUrl(obj.optString("url", "")).orEmpty()
            val pkg = obj.optString("browser", "").trim()
            val sid = obj.optString("shortcut", "").trim()
            val shortcutOk = PACKAGE.matches(pkg) && SHORTCUT_ID.matches(sid)
            if (url.isEmpty() && !shortcutOk) continue
            val linkPkg = obj.optString("openWith", "").trim().takeIf { PACKAGE.matches(it) }.orEmpty()
            out.add(
                WebApp(
                    id = id,
                    label = label,
                    url = url,
                    browserPackage = if (shortcutOk) pkg else "",
                    shortcutId = if (shortcutOk) sid else "",
                    linkBrowser = if (shortcutOk || url.isEmpty()) "" else linkPkg,
                    iconRev = obj.optInt("iconRev", 0).coerceAtLeast(0),
                ),
            )
        }
        return out
    }

    fun decodePrefs(raw: String?): List<WebApp> = decode(raw)

    /**
     * Strict parse for backup restore. Returns null when the text is not a web apps array,
     * has more than [MAX_APPS] entries, repeats an id or has any bad entry.
     * Labels are cleaned and clipped, links must be http or https, and shortcuts must have a
     * valid browser package and shortcut id. Nothing is saved here.
     */
    fun parseBackup(raw: String?): List<WebApp>? {
        val arr = runCatching { JSONArray(raw ?: return null) }.getOrNull() ?: return null
        if (arr.length() > MAX_APPS) return null
        val out = ArrayList<WebApp>(arr.length())
        val used = HashSet<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: return null
            val id = cleanId(obj.optString("id", "")) ?: return null
            if (!used.add(id)) return null
            val label = cleanLabel(obj.optString("label", ""))
            if (label.isEmpty()) return null
            val urlRaw = obj.optString("url", "").trim()
            val url = if (urlRaw.isEmpty()) "" else cleanUrl(urlRaw) ?: return null
            val pkg = obj.optString("browser", "").trim()
            val sid = obj.optString("shortcut", "").trim()
            val hasShortcut = pkg.isNotEmpty() || sid.isNotEmpty()
            if (hasShortcut && (!PACKAGE.matches(pkg) || !SHORTCUT_ID.matches(sid))) return null
            if (url.isEmpty() && !hasShortcut) return null
            val linkPkg = obj.optString("openWith", "").trim()
            if (linkPkg.isNotEmpty() && !PACKAGE.matches(linkPkg)) return null
            if (hasShortcut && linkPkg.isNotEmpty()) return null
            out.add(
                WebApp(
                    id = id,
                    label = label,
                    url = url,
                    browserPackage = if (hasShortcut) pkg else "",
                    shortcutId = if (hasShortcut) sid else "",
                    linkBrowser = if (hasShortcut || url.isEmpty()) "" else linkPkg,
                ),
            )
        }
        return out
    }

    /**
     * Replaces the whole web app list (backup restore). Every entry goes through the same
     * checks and limits as [save]. Icon files of web apps that are gone are deleted.
     */
    fun replace(context: Context, list: List<WebApp>) {
        val clean = decode(encode(list).toString()).take(MAX_APPS)
        val keep = clean.map { it.id }.toSet()
        save(context, clean)
        runCatching {
            context.filesDir.listFiles()?.forEach { file ->
                val name = file.name
                if (name.startsWith("webapp_") && name.endsWith(".png")) {
                    val id = name.removePrefix("webapp_").removeSuffix(".png")
                    if (id !in keep) file.delete()
                }
            }
        }
    }
}
