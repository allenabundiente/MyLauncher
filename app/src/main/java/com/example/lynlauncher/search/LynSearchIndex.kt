package com.example.lynlauncher.search

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.LauncherPackLoader
import com.example.lynlauncher.plugin.NoteDocs
import org.json.JSONObject
import java.text.Collator

/**
 * Builds read-only suggestions for Android search from local data only.
 * Apps come from the package manager and HOME notes come from LYN settings.
 * The index uses no network, runs no pack code and changes no data.
 * Every text and count is clamped, and bad stored data is skipped.
 */
object LynSearchIndex {
    const val MAX_RESULTS = 20
    const val DEFAULT_RESULTS = 8
    const val MAX_QUERY = 64

    private const val PREFS = "lyn_prefs"
    private const val KEY_HOME_PAGES = "home_pages_v2"
    private const val KEY_BENTO = "bento_layouts"
    private const val KEY_APPS = "app_overrides"
    private const val MAX_TITLE = 80
    private const val MAX_SUBTITLE = 100
    private const val MAX_NOTE_SCAN = 24
    private const val MAX_WORDS = 6
    private const val MAX_APP_SCAN = 500

    private val PACKAGE = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
    private val CARD_ID = Regex("^[A-Za-z0-9_-]{1,32}$")
    private val SPACE = Regex("\\s+")

    /** One search row. It holds either an app package or a HOME note card id. */
    data class Suggestion(
        val title: String,
        val subtitle: String,
        val packageName: String? = null,
        val noteId: String? = null,
    ) {
        /** Internal lyn:// link that opens this app or note. */
        val intentData: String?
            get() = when {
                noteId != null -> "lyn://note/$noteId"
                packageName != null -> "lyn://app/$packageName"
                else -> null
            }
    }

    /** Removes control characters, trims and clamps the raw search text. */
    fun cleanQuery(raw: String?): String =
        (raw ?: "").filterNot { it.isISOControl() }.trim().take(MAX_QUERY)

    /** Returns matched apps first, then matched notes, up to [limit] rows. Empty query gives no rows. */
    fun suggest(context: Context, query: String, limit: Int): List<Suggestion> {
        val clean = cleanQuery(query)
        if (clean.isEmpty()) return emptyList()
        val words = clean.lowercase().split(SPACE).filter { it.isNotEmpty() }.take(MAX_WORDS)
        if (words.isEmpty()) return emptyList()
        val max = limit.coerceIn(1, MAX_RESULTS)
        val out = ArrayList<Suggestion>()
        runCatching { addApps(context, words, max, out) }
        if (out.size < max) runCatching { addNotes(context, words, max, out) }
        return out.take(max)
    }

    private fun addApps(context: Context, words: List<String>, max: Int, out: MutableList<Suggestion>) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val overrides = runCatching {
            AppOverrides.decodePrefs(prefs.getString(KEY_APPS, null))
        }.getOrDefault(emptyMap())
        val packRules = runCatching { LauncherPackLoader(context).load().appRules }
            .getOrDefault(emptyMap())
        // Hidden apps stay hidden in Android search. One label is used for each package.
        val labels = LinkedHashMap<String, String>()
        for (info in resolved.take(MAX_APP_SCAN)) {
            val activity = info.activityInfo ?: continue
            val pkg = activity.packageName ?: continue
            if (pkg == context.packageName || !PACKAGE.matches(pkg)) continue
            val key = AppOverrides.key(pkg, activity.name)
            val override = overrides[key]
            val pack = packRules[pkg]
            if (override?.hidden ?: pack?.hidden ?: false) continue
            if (labels.containsKey(pkg)) continue
            val label = (override?.label ?: pack?.label
                ?: runCatching { info.loadLabel(pm).toString() }.getOrNull().orEmpty())
                .filterNot { it.isISOControl() }
                .trim()
                .take(MAX_TITLE)
                .ifEmpty { pkg }
            labels[pkg] = label
        }
        // Web apps saved in LYN settings show in Android search too. Hidden ones stay hidden.
        runCatching {
            WebApps.decodePrefs(prefs.getString(WebApps.KEY, null)).forEach { web ->
                val pkg = WebApps.packageOf(web.id)
                val override = overrides[AppOverrides.key(pkg, WebApps.ACTIVITY_NAME)]
                if (override?.hidden == true) return@forEach
                val label = (override?.label ?: web.label)
                    .filterNot { it.isISOControl() }
                    .trim()
                    .take(MAX_TITLE)
                    .ifEmpty { web.label }
                if (!labels.containsKey(pkg)) labels[pkg] = label
            }
        }
        val collator = Collator.getInstance()
        val sorted = labels.entries.sortedWith { a, b ->
            val byLabel = collator.compare(a.value, b.value)
            if (byLabel != 0) byLabel else a.key.compareTo(b.key)
        }
        for ((pkg, label) in sorted) {
            if (out.size >= max) return
            val haystack = "$label $pkg".lowercase()
            if (!words.all { haystack.contains(it) }) continue
            out.add(Suggestion(title = label, subtitle = "APP · $pkg", packageName = pkg))
        }
    }

    private fun addNotes(context: Context, words: List<String>, max: Int, out: MutableList<Suggestion>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val legacy = runCatching { BentoLayouts.decodePrefs(prefs.getString(KEY_BENTO, null)) }
            .getOrDefault(emptyMap())
        val pages = runCatching {
            BentoPages.decode(
                prefs.getString(KEY_HOME_PAGES, null)?.let { runCatching { JSONObject(it) }.getOrNull() },
                legacy,
            )
        }.getOrDefault(emptyMap())
        val seen = HashSet<String>()
        var scanned = 0
        for (variant in BentoLayouts.VARIANTS) {
            val list = pages[variant] ?: continue
            for (page in list) {
                for (card in page.cards) {
                    if (card.type != BentoCardTypes.NOTES) continue
                    if (scanned >= MAX_NOTE_SCAN) return
                    val id = card.id.takeIf { CARD_ID.matches(it) } ?: continue
                    if (!seen.add(id)) continue
                    val text = notePlain(card)
                    if (text.isBlank()) continue
                    scanned += 1
                    val lines = text.lines().map { line ->
                        line.filterNot { it.isISOControl() && it != '\t' }.trim()
                    }.filter { it.isNotEmpty() }
                    if (lines.isEmpty()) continue
                    val title = lines.first().take(MAX_TITLE)
                    val rest = lines.drop(1).joinToString(" ").take(MAX_SUBTITLE)
                    val subtitle = if (rest.isBlank()) "HOME NOTE" else "HOME NOTE · $rest"
                    val haystack = text.lowercase()
                    if (!words.all { haystack.contains(it) }) continue
                    out.add(Suggestion(title = title, subtitle = subtitle, noteId = id))
                    if (out.size >= max) return
                }
            }
        }
    }

    /** Plain text of a note card: rich note first, then the saved plain text. */
    private fun notePlain(card: BentoCard): String {
        val plain = BentoLayouts.cleanNote(card.text).orEmpty()
        val raw = card.note
        if (raw.isNullOrBlank()) return plain
        val doc = NoteDocs.decode(raw) ?: return plain
        return NoteDocs.plain(doc).ifBlank { plain }.take(BentoCardTypes.MAX_NOTE_CHARS)
    }
}
