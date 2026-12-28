package com.example.lynlauncher.addons

/** One built-in optional add-on shown in CONFIG > ADD-ONS. */
data class LynAddon(
    val id: String,
    val name: String,
    val summary: String,
    val scopes: List<String>,
)

/**
 * Registry of optional add-ons. An add-on is code inside LYN, not a separate app. Each add-on
 * owns its settings and can use one or both scopes: theme (the launcher) and desktop (Dex mode).
 * To add a new add-on, add one entry here, add its settings and its own CONFIG section.
 */
object AddonCatalog {
    const val CYBER_GLASS = "cyber_glass"
    const val SCOPE_THEME = "theme"
    const val SCOPE_DESKTOP = "desktop"

    val ALL: List<LynAddon> = listOf(
        LynAddon(
            id = CYBER_GLASS,
            name = "CYBER GLASS",
            summary = "Liquid glass panels with cyberpunk frames, HUD widgets, a desktop menu bar " +
                "and a radial shortcut menu. Two scopes: theme and desktop.",
            scopes = listOf(SCOPE_THEME, SCOPE_DESKTOP),
        ),
    )
}
