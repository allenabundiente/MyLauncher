package com.example.lynlauncher.cyberglass

import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.plugin.DesktopWidgets
import org.json.JSONArray
import org.json.JSONObject

/**
 * One JSON file with the Cyber Glass settings, per-widget styles and the desktop widget layout.
 * Use it as a backup or to move a look to another tablet. Import cleans every value; a file
 * that is not a LYN Cyber Glass profile is refused.
 */
object CyberProfile {
    private const val FORMAT = "lyn_cyber_glass_profile"
    private const val VERSION = 1

    fun encode(settings: CyberGlassSettings, widgets: List<DesktopWidget>): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("settings", JSONObject(CyberGlassSettings.encode(settings)))
        root.put("widgets", JSONArray(DesktopWidgets.encode(widgets)))
        return root.toString(2)
    }

    /** Returns cleaned settings and widgets, or null when the text is not a Cyber Glass profile. */
    fun decode(raw: String?): Pair<CyberGlassSettings, List<DesktopWidget>>? {
        if (raw.isNullOrBlank()) return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (root.optString("format") != FORMAT) return null
        val settings = CyberGlassSettings.decode(root.optJSONObject("settings")?.toString())
        val widgets = DesktopWidgets.decode(root.optJSONArray("widgets")?.toString())
        return settings to widgets
    }
}
