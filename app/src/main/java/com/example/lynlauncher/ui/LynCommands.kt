package com.example.lynlauncher.ui

import android.app.SearchManager
import android.content.Intent
import android.net.Uri

/** One action another app asked LYN to do through a lyn:// link. */
data class LynCommand(
    val tabId: String? = null,
    val search: String? = null,
    val packageName: String? = null,
    val noteId: String? = null,
)

/**
 * Parses external links that control the launcher.
 *   lyn://tab/<home|apps|media|sys|game|config>
 *   lyn://search?q=<text>
 *   lyn://app/<package>
 *   lyn://note/<cardId>
 * Links only switch tabs, open search, start an installed app or open a HOME note. They change no settings.
 */
object LynCommands {
    private val PACKAGE = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
    private val NOTE_ID = Regex("^[A-Za-z0-9_-]{1,32}$")
    private const val MAX_QUERY = 64
    private const val MAX_PACKAGE = 200

    fun parse(uri: Uri?): LynCommand? {
        if (uri == null) return null
        if (uri.scheme?.lowercase() != "lyn") return null
        val host = uri.host?.lowercase() ?: return null
        val segment = uri.pathSegments?.firstOrNull()?.trim().orEmpty()
        return when (host) {
            "tab" -> {
                val id = segment.lowercase()
                if (LynTab.entries.any { it.id == id }) LynCommand(tabId = id) else null
            }
            "search" -> {
                val raw = uri.getQueryParameter("q") ?: segment
                LynCommand(search = clean(raw, MAX_QUERY))
            }
            "app" -> {
                val pkg = (uri.getQueryParameter("package") ?: segment).trim().take(MAX_PACKAGE)
                if (PACKAGE.matches(pkg)) LynCommand(packageName = pkg) else null
            }
            "note" -> {
                val id = (uri.getQueryParameter("id") ?: segment).trim().take(32)
                if (NOTE_ID.matches(id)) LynCommand(noteId = id) else null
            }
            else -> null
        }
    }

    /**
     * Reads a lyn:// link, or an ASSIST / SEARCH intent.
     * The assistant button and Android search intents open the APPS search field.
     */
    fun fromIntent(intent: Intent?): LynCommand? {
        if (intent == null) return null
        parse(intent.data)?.let { return it }
        return when (intent.action) {
            Intent.ACTION_ASSIST -> LynCommand(search = "")
            Intent.ACTION_SEARCH -> LynCommand(
                search = clean(intent.getStringExtra(SearchManager.QUERY).orEmpty(), MAX_QUERY),
            )
            else -> null
        }
    }

    private fun clean(raw: String, max: Int): String =
        raw.filterNot { it.isISOControl() }.trim().take(max)
}
