package com.example.lynlauncher.ui

import android.net.Uri

/** One action another app asked LYN to do through a lyn:// link. */
data class LynCommand(
    val tabId: String? = null,
    val search: String? = null,
    val packageName: String? = null,
)

/**
 * Parses external links that control the launcher.
 *   lyn://tab/<home|apps|media|sys|game|config>
 *   lyn://search?q=<text>
 *   lyn://app/<package>
 * Links only switch tabs, open search or start an installed app. They change no settings.
 */
object LynCommands {
    private val PACKAGE = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")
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
                val query = raw.filterNot { it.isISOControl() }.trim().take(MAX_QUERY)
                LynCommand(search = query)
            }
            "app" -> {
                val pkg = (uri.getQueryParameter("package") ?: segment).trim().take(MAX_PACKAGE)
                if (PACKAGE.matches(pkg)) LynCommand(packageName = pkg) else null
            }
            else -> null
        }
    }
}
