package com.example.lynlauncher.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.text.format.Formatter
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.lynlauncher.MainActivity
import com.example.lynlauncher.R
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.media.LynNotificationListener
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.ControlTiles
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.HeroArts
import com.example.lynlauncher.plugin.LauncherPackLoader
import com.example.lynlauncher.plugin.NoteDocs
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Data and RemoteViews for the LYN Home Card app widget.
 * One widget shows one saved HOME card: clock, battery, storage, memory, uptime, calendar,
 * note, app shortcut, hero image, folder, music or control panel.
 * It reads local LYN data only. It uses no network, runs no pack code and changes no data.
 * Every key, text, count and file path is checked and clamped.
 */
object LynCardWidgets {
    const val PREFS = "lyn_prefs"
    const val HOME_LINK = "lyn://tab/home"

    private const val KEY_HOME_PAGES = "home_pages_v2"
    private const val KEY_BENTO = "bento_layouts"
    private const val KEY_APPS = "app_overrides"
    private const val KEY_HERO_ARTS = "hero_art_paths"
    private const val KEY_ART = "art_path"
    private const val KEY_WIDGET = "card_widget_"

    private const val MAX_CARDS = 96
    private const val MAX_TITLE = 60
    private const val MAX_BODY = 420
    private const val MAX_LABEL = 40
    private const val MAX_FOLDER_ROWS = 5
    private const val MAX_IMAGE_PX = 480
    private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

    private val KEY_PATTERN = Regex("^[a-z_]{1,24}:[A-Za-z0-9_-]{1,32}$")
    private val CARD_ID = Regex("^[A-Za-z0-9_-]{1,32}$")
    private val PACKAGE = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
    private val NOTE_ID = Regex("^[A-Za-z0-9_-]{1,32}$")

    /** One saved HOME card that the widget picker can show. */
    data class CardEntry(
        val key: String,
        val variant: String,
        val pageIndex: Int,
        val card: BentoCard,
        val preview: String,
    )

    /** What one widget shows after the card data is read. */
    private data class Rendered(
        val label: String,
        val title: String = "",
        val body: String = "",
        val clock: Boolean = false,
        val progress: Int? = null,
        val icon: Bitmap? = null,
        val hero: Bitmap? = null,
        val link: String = HOME_LINK,
        val bodySp: Float = 10f,
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** A safe "variant:cardId" key, or null for bad input. */
    fun cleanKey(raw: String?): String? = raw?.trim()?.takeIf { KEY_PATTERN.matches(it) }

    private fun widgetKey(widgetId: Int): String = "$KEY_WIDGET$widgetId"

    fun storedKey(context: Context, widgetId: Int): String? =
        cleanKey(runCatching { prefs(context).getString(widgetKey(widgetId), null) }.getOrNull())

    fun storeKey(context: Context, widgetId: Int, key: String) {
        val clean = cleanKey(key) ?: return
        runCatching { prefs(context).edit().putString(widgetKey(widgetId), clean).apply() }
    }

    fun removeKey(context: Context, widgetId: Int) {
        runCatching { prefs(context).edit().remove(widgetKey(widgetId)).apply() }
    }

    /** All saved HOME cards across layout variants and pages, in saved order. */
    fun allCards(context: Context): List<CardEntry> {
        val store = prefs(context)
        val legacy = runCatching { BentoLayouts.decodePrefs(store.getString(KEY_BENTO, null)) }
            .getOrDefault(emptyMap())
        val pages = runCatching {
            val raw = store.getString(KEY_HOME_PAGES, null)
            val root = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
            BentoPages.decode(root, legacy)
        }.getOrDefault(emptyMap())
        val out = ArrayList<CardEntry>()
        for (variant in BentoLayouts.VARIANTS) {
            val list = pages[variant] ?: continue
            for ((pageIndex, page) in list.withIndex()) {
                for (card in page.cards) {
                    if (out.size >= MAX_CARDS) return out
                    val key = cleanKey("$variant:${card.id}") ?: continue
                    out.add(CardEntry(key, variant, pageIndex, card, preview(card)))
                }
            }
        }
        return out
    }

    private fun find(context: Context, key: String): CardEntry? =
        allCards(context).firstOrNull { it.key == key }

    /** Builds the RemoteViews for one widget. Bad or missing cards show a safe message. */
    fun render(context: Context, rawKey: String?, widgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lyn_card)
        val key = cleanKey(rawKey)
        if (key == null) {
            apply(
                context,
                widgetId,
                views,
                Rendered(
                    label = "LYN HOME CARD",
                    title = "CARD NOT SET",
                    body = "REMOVE THIS WIDGET AND ADD IT AGAIN. PICK A HOME CARD IN LYN.",
                ),
            )
            return views
        }
        val entry = runCatching { find(context, key) }.getOrNull()
        if (entry == null) {
            apply(
                context,
                widgetId,
                views,
                Rendered(
                    label = "LYN HOME CARD",
                    title = "CARD MISSING",
                    body = "THIS HOME CARD NO LONGER EXISTS. ADD THE WIDGET AGAIN TO PICK ANOTHER CARD.",
                ),
            )
            return views
        }
        val rendered = runCatching { renderCard(context, entry) }.getOrElse {
            Rendered(
                label = BentoCardTypes.label(entry.card.type),
                title = BentoCardTypes.label(entry.card.type),
                body = "CARD DATA CANNOT BE READ. TAP TO OPEN LYN.",
            )
        }
        apply(context, widgetId, views, rendered)
        return views
    }

    /** Safe fallback when a widget update fails. */
    fun errorViews(context: Context, widgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lyn_card)
        apply(
            context,
            widgetId,
            views,
            Rendered(
                label = "LYN HOME CARD",
                title = "CARD CANNOT BE SHOWN",
                body = "TAP TO OPEN LYN.",
            ),
        )
        return views
    }

    private fun renderCard(context: Context, entry: CardEntry): Rendered {
        val card = entry.card
        val label = BentoCardTypes.label(card.type)
        return when (card.type) {
            BentoCardTypes.CLOCK -> clock(label)
            BentoCardTypes.BATTERY -> battery(context, label)
            BentoCardTypes.STORAGE -> storage(context, label)
            BentoCardTypes.MEMORY -> memory(context, label)
            BentoCardTypes.UPTIME -> uptime(label)
            BentoCardTypes.CALENDAR -> calendar(label)
            BentoCardTypes.NOTES -> note(card, label)
            BentoCardTypes.APP -> app(context, card, label)
            BentoCardTypes.HERO -> hero(context, entry.key, label)
            BentoCardTypes.FOLDER -> folder(context, card, label)
            BentoCardTypes.MUSIC -> music(context, label)
            BentoCardTypes.CONTROL_PANEL -> controlPanel(card, label)
            else -> Rendered(label = label, title = label, body = "TAP TO OPEN LYN.")
        }
    }

    private fun clock(label: String): Rendered {
        val date = LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))
            .uppercase(Locale.US)
        // TextClock keeps the time live. The tick alarm keeps the date current.
        return Rendered(label = label, clock = true, body = date)
    }

    private fun battery(context: Context, label: String): Rendered {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        var level = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (level !in 0..100) {
            val raw = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (raw >= 0 && scale > 0) level = (raw * 100 / scale).coerceIn(0, 100)
        }
        if (level !in 0..100) {
            return Rendered(label = label, title = "BATTERY", body = "LEVEL CANNOT BE READ.")
        }
        val state = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "CHARGING"
            BatteryManager.BATTERY_STATUS_FULL -> "FULL"
            BatteryManager.BATTERY_STATUS_DISCHARGING, BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "ON BATTERY"
            else -> "BATTERY LEVEL"
        }
        return Rendered(label = label, title = "$level%", body = state, progress = level)
    }

    private fun storage(context: Context, label: String): Rendered {
        val stat = runCatching { StatFs(Environment.getDataDirectory().absolutePath) }.getOrNull()
            ?: return Rendered(label = label, title = "STORAGE", body = "SPACE CANNOT BE READ.")
        val total = stat.totalBytes.coerceAtLeast(0L)
        val free = stat.availableBytes.coerceIn(0L, total)
        val used = total - free
        val percent = if (total > 0L) ((used * 100L) / total).toInt().coerceIn(0, 100) else 0
        return Rendered(
            label = label,
            title = "${Formatter.formatShortFileSize(context, free)} FREE",
            body = "${Formatter.formatShortFileSize(context, used)} USED OF " +
                Formatter.formatShortFileSize(context, total),
            progress = percent,
        )
    }

    private fun memory(context: Context, label: String): Rendered {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        runCatching { manager?.getMemoryInfo(info) }
        val total = info.totalMem
        if (manager == null || total <= 0L) {
            return Rendered(label = label, title = "MEMORY", body = "RAM CANNOT BE READ.")
        }
        val free = info.availMem.coerceIn(0L, total)
        val used = total - free
        val percent = ((used * 100L) / total).toInt().coerceIn(0, 100)
        return Rendered(
            label = label,
            title = "${Formatter.formatShortFileSize(context, free)} FREE",
            body = "${Formatter.formatShortFileSize(context, used)} USED OF " +
                Formatter.formatShortFileSize(context, total),
            progress = percent,
        )
    }

    private fun uptime(label: String): Rendered {
        val totalMin = (SystemClock.elapsedRealtime().coerceAtLeast(0L)) / 60_000L
        val days = totalMin / 1440L
        val hours = (totalMin % 1440L) / 60L
        val mins = totalMin % 60L
        val title = when {
            days > 0L -> "${days}D ${hours}H ${mins}M"
            hours > 0L -> "${hours}H ${mins}M"
            else -> "${mins}M"
        }
        val today = LocalDate.now()
        val week = today.get(WeekFields.ISO.weekOfWeekBasedYear())
        return Rendered(
            label = label,
            title = title,
            body = "TIME SINCE BOOT · DAY ${today.dayOfYear} · WEEK $week",
        )
    }

    private fun calendar(label: String): Rendered {
        val today = LocalDate.now()
        val month = YearMonth.from(today)
        val offset = month.atDay(1).dayOfWeek.value - 1
        val grid = StringBuilder("MO TU WE TH FR SA SU")
        var col = 0
        repeat(offset) {
            grid.append("   ")
            col += 1
        }
        for (day in 1..month.lengthOfMonth()) {
            val cell = if (day == today.dayOfMonth) {
                String.format(Locale.US, "%2d*", day)
            } else {
                String.format(Locale.US, "%2d ", day)
            }
            grid.append(cell)
            col += 1
            if (col == 7 && day != month.lengthOfMonth()) {
                grid.append('\n')
                col = 0
            }
        }
        val monthName = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)).uppercase(Locale.US)
        val todayText = today.format(DateTimeFormatter.ofPattern("EEE d", Locale.US)).uppercase(Locale.US)
        return Rendered(
            label = label,
            title = monthName,
            body = "TODAY: $todayText\n${grid.toString().trimEnd()}",
            bodySp = 8f,
        )
    }

    private fun note(card: BentoCard, label: String): Rendered {
        val link = if (NOTE_ID.matches(card.id)) "lyn://note/${card.id}" else HOME_LINK
        val text = notePlain(card)
        val lines = text.lines()
            .map { line -> line.filterNot { it.isISOControl() && it != '\t' }.trimEnd() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return Rendered(label = label, title = "EMPTY NOTE", body = "TAP TO OPEN THE NOTE EDITOR.", link = link)
        }
        val title = lines.first().trim().take(MAX_TITLE)
        val rest = lines.drop(1).joinToString("\n").trim().take(MAX_BODY)
        return Rendered(
            label = label,
            title = title,
            body = rest.ifBlank { "HOME NOTE · TAP TO OPEN IN LYN" },
            link = link,
        )
    }

    private fun app(context: Context, card: BentoCard, label: String): Rendered {
        val pkg = card.packageName?.trim().orEmpty()
        if (!PACKAGE.matches(pkg)) {
            return Rendered(
                label = label,
                title = "APP SHORTCUT",
                body = "APP PACKAGE IS NOT VALID. TAP TO OPEN LYN.",
            )
        }
        val manager = context.packageManager
        val overrides = runCatching { AppOverrides.decodePrefs(prefs(context).getString(KEY_APPS, null)) }
            .getOrDefault(emptyMap())
        // Web apps saved in LYN settings have a local synthetic package name.
        if (WebApps.isSyntheticPackage(pkg)) {
            val web = runCatching { WebApps.findByPackage(context, pkg) }.getOrNull()
                ?: return Rendered(
                    label = label,
                    title = "APP SHORTCUT",
                    body = "WEB APP IS NOT FOUND. TAP TO OPEN LYN.",
                )
            val override = overrides[AppOverrides.key(pkg, WebApps.ACTIVITY_NAME)]
            val name = (override?.label ?: web.label)
                .filterNot { it.isISOControl() }
                .trim()
                .take(MAX_TITLE)
                .ifEmpty { pkg }
            val icon = runCatching {
                WebApps.iconBitmap(context, web, 96)
                    ?: WebApps.monogramDrawable(context, name, web.url.ifEmpty { web.id }, 96).toBitmap(96, 96)
            }.getOrNull()
            return Rendered(
                label = label,
                title = name,
                body = "WEB APP · TAP TO OPEN",
                icon = icon,
                link = "lyn://app/$pkg",
            )
        }
        val packRules = runCatching { LauncherPackLoader(context).load().appRules }
            .getOrDefault(emptyMap())
        val override = overrides[AppOverrides.key(pkg, card.activityName.orEmpty())]
        val pack = packRules[pkg]
        val info = runCatching { manager.getApplicationInfo(pkg, 0) }.getOrNull()
        val realLabel = info?.let {
            runCatching { manager.getApplicationLabel(it).toString() }.getOrNull().orEmpty()
        }.orEmpty()
        val name = (override?.label ?: pack?.label ?: realLabel)
            .filterNot { it.isISOControl() }
            .trim()
            .take(MAX_TITLE)
            .ifEmpty { pkg }
        if (info == null) {
            return Rendered(
                label = label,
                title = name,
                body = "APP IS NOT INSTALLED. TAP TO OPEN LYN.",
            )
        }
        val icon = runCatching {
            manager.getApplicationIcon(pkg).toBitmap(96, 96, Bitmap.Config.ARGB_8888)
        }.getOrNull()
        return Rendered(
            label = label,
            title = name,
            body = "APP SHORTCUT · TAP TO OPEN",
            icon = icon,
            link = "lyn://app/$pkg",
        )
    }

    private fun hero(context: Context, key: String, label: String): Rendered {
        val store = prefs(context)
        val heroArts = runCatching { HeroArts.decodePrefs(store.getString(KEY_HERO_ARTS, null)) }
            .getOrDefault(emptyMap())
        val path = heroArts[key] ?: runCatching { store.getString(KEY_ART, null) }.getOrNull()
        val image = loadLocalImage(context, path)
            ?: return Rendered(label = label, title = "HERO IMAGE", body = "NO IMAGE YET. TAP TO OPEN LYN.")
        return Rendered(label = label, hero = image)
    }

    private fun loadLocalImage(context: Context, rawPath: String?): Bitmap? {
        val path = rawPath?.trim().orEmpty()
        if (path.isEmpty() || path.length > 400) return null
        return runCatching {
            val file = File(path).canonicalFile
            val root = context.filesDir.canonicalFile
            if (!file.path.startsWith(root.path + File.separator)) return null
            if (!file.isFile || file.length() <= 0L || file.length() > MAX_IMAGE_BYTES) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_IMAGE_PX && bounds.outHeight / (sample * 2) >= MAX_IMAGE_PX) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    private fun folder(context: Context, card: BentoCard, label: String): Rendered {
        val folders = runCatching { LauncherPackLoader(context).load().folders }
            .getOrDefault(emptyList())
        val folder = folders.firstOrNull { it.id == card.folderId }
            ?: return Rendered(label = label, title = "FOLDER", body = "FOLDER IS NOT FOUND. TAP TO OPEN LYN.")
        val overrides = runCatching { AppOverrides.decodePrefs(prefs(context).getString(KEY_APPS, null)) }
            .getOrDefault(emptyMap())
        val manager = context.packageManager
        val names = folder.packages.take(MAX_FOLDER_ROWS).map { pkg ->
            val custom = overrides.entries
                .firstOrNull { AppOverrides.keyPackage(it.key) == pkg && it.value.label != null }
                ?.value?.label
            val real = runCatching {
                manager.getApplicationLabel(manager.getApplicationInfo(pkg, 0)).toString()
            }.getOrNull()
            (custom ?: real ?: pkg).filterNot { it.isISOControl() }.trim().take(MAX_LABEL)
        }
        val body = buildString {
            append(folder.packages.size).append(if (folder.packages.size == 1) " APP" else " APPS")
            if (names.isNotEmpty()) append('\n').append(names.joinToString("\n"))
            if (folder.packages.size > names.size) {
                append("\n+ ").append(folder.packages.size - names.size).append(" MORE")
            }
            append("\nTAP TO OPEN LYN")
        }
        return Rendered(label = label, title = folder.title, body = body)
    }

    private fun music(context: Context, label: String): Rendered {
        val playing = readNowPlaying(context)
            ?: return Rendered(
                label = label,
                title = "NO ACTIVE SESSION",
                body = "OPEN A MUSIC APP TO START.",
                link = "lyn://tab/media",
            )
        return Rendered(
            label = label,
            title = playing.first,
            body = "${playing.second}\nTAP TO OPEN LYN MEDIA.",
            link = "lyn://tab/media",
        )
    }

    /** Reads the active media session title and artist. Returns null without listener access. */
    private fun readNowPlaying(context: Context): Pair<String, String>? {
        val hasAccess = runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        }.getOrDefault(false)
        if (!hasAccess) return null
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return null
        val component = ComponentName(context, LynNotificationListener::class.java)
        val sessions = runCatching { manager.getActiveSessions(component) }.getOrNull().orEmpty()
        val controller = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
            ?: return null
        val metadata = runCatching { controller.metadata }.getOrNull()
        val title = metadata?.description?.title?.toString()?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.trim().orEmpty() }
            .filterNot { it.isISOControl() }
            .trim()
            .take(MAX_TITLE)
            .ifEmpty { "UNKNOWN TRACK" }
        val artist = metadata?.description?.subtitle?.toString()?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty() }
            .ifBlank { controller.packageName }
            .filterNot { it.isISOControl() }
            .trim()
            .take(MAX_TITLE)
        return title to artist
    }

    private fun controlPanel(card: BentoCard, label: String): Rendered {
        val tiles = ControlTiles.decodeList(card.controls).ifEmpty { ControlTiles.DEFAULT }
        val names = tiles.take(8).joinToString(" · ") { ControlTiles.label(it) }
        return Rendered(
            label = label,
            title = "CONTROL PANEL",
            body = "$names\nTAP TO OPEN LYN HOME.",
            bodySp = 9f,
        )
    }

    private fun preview(card: BentoCard): String = when (card.type) {
        BentoCardTypes.NOTES -> notePlain(card).lines()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(MAX_TITLE)
            ?: "EMPTY NOTE"
        BentoCardTypes.APP -> card.packageName?.take(MAX_TITLE) ?: "APP SHORTCUT"
        BentoCardTypes.FOLDER -> "FOLDER ${card.folderId.orEmpty()}".trim()
        BentoCardTypes.MUSIC -> "NOW PLAYING"
        BentoCardTypes.CLOCK -> "TIME AND DATE"
        BentoCardTypes.BATTERY -> "BATTERY LEVEL"
        BentoCardTypes.STORAGE -> "STORAGE SPACE"
        BentoCardTypes.MEMORY -> "RAM USE"
        BentoCardTypes.UPTIME -> "TIME SINCE BOOT"
        BentoCardTypes.CALENDAR -> "MONTH GRID"
        BentoCardTypes.HERO -> "HERO IMAGE"
        BentoCardTypes.CONTROL_PANEL -> "CONTROL TILES"
        else -> card.type.uppercase(Locale.US)
    }

    /** Plain text of a note card: rich note first, then the saved plain text. */
    private fun notePlain(card: BentoCard): String {
        val plain = BentoLayouts.cleanNote(card.text).orEmpty()
        val raw = card.note
        if (raw.isNullOrBlank()) return plain
        val doc = NoteDocs.decode(raw) ?: return plain
        return NoteDocs.plain(doc).ifBlank { plain }.take(BentoCardTypes.MAX_NOTE_CHARS)
    }

    private fun apply(context: Context, widgetId: Int, views: RemoteViews, item: Rendered) {
        views.setTextViewText(R.id.widget_card_label, oneLine(item.label, MAX_LABEL))
        val title = oneLine(item.title, MAX_TITLE)
        val body = multiLine(item.body, MAX_BODY)
        views.setTextViewText(R.id.widget_card_title, title)
        views.setTextViewText(R.id.widget_card_body, body)
        views.setTextViewTextSize(R.id.widget_card_body, TypedValue.COMPLEX_UNIT_SP, item.bodySp.coerceIn(7f, 14f))

        views.setViewVisibility(R.id.widget_card_clock, if (item.clock) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_card_title, if (title.isNotEmpty()) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_card_body, if (body.isNotEmpty()) View.VISIBLE else View.GONE)

        val percent = item.progress?.coerceIn(0, 100)
        if (percent != null) {
            views.setProgressBar(R.id.widget_card_bar, 100, percent, false)
            views.setViewVisibility(R.id.widget_card_bar, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_card_bar, View.GONE)
        }

        if (item.hero != null) {
            views.setImageViewBitmap(R.id.widget_card_hero, item.hero)
            views.setViewVisibility(R.id.widget_card_hero, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_card_hero, View.GONE)
        }

        if (item.icon != null) {
            views.setImageViewBitmap(R.id.widget_card_icon, item.icon)
            views.setViewVisibility(R.id.widget_card_icon, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_card_icon, View.GONE)
        }

        tap(context, widgetId, item.link)?.let { pending ->
            views.setOnClickPendingIntent(R.id.widget_card_root, pending)
        }
    }

    private fun tap(context: Context, widgetId: Int, link: String): PendingIntent? {
        val uri = runCatching { Uri.parse(link) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() != "lyn") return null
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = uri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return runCatching {
            PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }.getOrNull()
    }

    private fun oneLine(raw: String, max: Int): String =
        raw.replace('\n', ' ')
            .filterNot { it.isISOControl() && it != '\t' }
            .trim()
            .take(max)

    private fun multiLine(raw: String, max: Int): String =
        raw.filterNot { it.isISOControl() && it != '\n' && it != '\t' }
            .trim()
            .take(max)
}
