package com.example.lynlauncher.plugin

import com.example.lynlauncher.data.WebApp

/** Pack file names. Imported packs live in filesDir/packs, bundled packs in assets/packs. */
object PackFiles {
    const val THEME = "launcher_theme.json"
    const val LAYOUT = "launcher_layout.json"
    const val SOUND = "sound.json"
    const val MANIFEST = "pack.json"
    val ALL: Set<String> = setOf(THEME, LAYOUT, SOUND, MANIFEST)
}

/** Optional metadata from pack.json: name, author, version and description. */
data class PackManifest(
    val name: String = "",
    val author: String = "",
    val version: String = "",
    val description: String = "",
) {
    val isEmpty: Boolean
        get() = name.isEmpty() && author.isEmpty() && version.isEmpty() && description.isEmpty()

    /** One line for the PACKS card, for example "MIRA SOUND · V1.2 · BY AVA". */
    val line: String
        get() {
            val cleanVersion = version.uppercase().let { if (it.startsWith("V")) it else "V$it" }
            return listOf(
                name.ifEmpty { "UNNAMED PACK" }.uppercase(),
                if (version.isNotEmpty()) cleanVersion else "",
                if (author.isNotEmpty()) "BY ${author.uppercase()}" else "",
            ).filter { it.isNotEmpty() }.joinToString(" · ")
        }
}

/** One HOME folder from launcher_layout.json. */
data class FolderSpec(
    val id: String,
    val title: String,
    val accentKey: String,
    val packages: List<String>,
)

/** Per-app rule from the `apps` block of launcher_layout.json, keyed by package name. */
data class PackAppRule(
    val packageName: String,
    val label: String? = null,
    val hidden: Boolean = false,
    val game: Boolean = false,
    val favorite: Boolean = false,
)

/** One dock button from launcher_layout.json (dockPins). */
data class DockPin(
    val id: String,
    val label: String,
    val action: String,
) {
    companion object {
        const val ACTION_HOME = "TAB_HOME"
        const val ACTION_APPS = "TAB_APPS"
        const val ACTION_MEDIA = "TAB_MEDIA"
        const val ACTION_SYS = "TAB_SYS"
        const val ACTION_GAME = "TAB_GAME"
        const val ACTION_CONFIG = "TAB_CONFIG"
        const val ACTION_SETTINGS = "OPEN_SETTINGS"

        val ACTIONS: Set<String> = setOf(
            ACTION_HOME, ACTION_APPS, ACTION_MEDIA, ACTION_SYS, ACTION_GAME, ACTION_CONFIG, ACTION_SETTINGS,
        )

        val DEFAULT_PINS: List<DockPin> = listOf(
            DockPin("home", "HOME", ACTION_HOME),
            DockPin("apps", "APPS", ACTION_APPS),
            DockPin("media", "MEDIA", ACTION_MEDIA),
            DockPin("sys", "SYS", ACTION_SYS),
            DockPin("game", "GAME", ACTION_GAME),
            DockPin("config", "CONFIG", ACTION_CONFIG),
        )

        /** Maps a pin action to a shell tab id. OPEN_SETTINGS opens CONFIG. */
        fun tabIdFor(action: String): String? = when (action) {
            ACTION_HOME -> "home"
            ACTION_APPS -> "apps"
            ACTION_MEDIA -> "media"
            ACTION_SYS -> "sys"
            ACTION_GAME -> "game"
            ACTION_CONFIG, ACTION_SETTINGS -> "config"
            else -> null
        }

        /** Tab ids in their default dock order. */
        val TAB_IDS: List<String> = listOf("home", "apps", "media", "sys", "game", "config")

        /** Action for a tab id, used when the pack has no pin for that tab. */
        fun actionForTab(tabId: String): String = when (tabId) {
            "apps" -> ACTION_APPS
            "media" -> ACTION_MEDIA
            "sys" -> ACTION_SYS
            "game" -> ACTION_GAME
            "config" -> ACTION_CONFIG
            else -> ACTION_HOME
        }

        /**
         * Tab ids in the user dock order. Saved order entries come first, then the pack pins,
         * then any missing tab. Unknown ids are dropped.
         */
        fun orderedTabs(pins: List<DockPin>, order: List<String>): List<String> {
            val packOrder = pins.mapNotNull { tabIdFor(it.action) }
            val saved = order.map { it.trim().lowercase() }.filter { it in TAB_IDS }
            val out = LinkedHashSet<String>()
            saved.forEach { out.add(it) }
            packOrder.forEach { out.add(it) }
            TAB_IDS.forEach { out.add(it) }
            return out.toList()
        }

        /**
         * Dock buttons to show: tab order from [orderedTabs], hidden tabs left out, labels from the
         * pack pins. Falls back to all tabs when every tab is hidden.
         */
        fun arrange(pins: List<DockPin>, order: List<String>, hidden: Set<String>): List<DockPin> {
            val cleanHidden = hidden.map { it.trim().lowercase() }.filter { it in TAB_IDS }.toSet()
            val byTab = LinkedHashMap<String, DockPin>()
            pins.forEach { pin -> tabIdFor(pin.action)?.let { byTab.putIfAbsent(it, pin) } }
            val all = orderedTabs(pins, order).map { tab ->
                byTab[tab] ?: DockPin(tab, tab.uppercase(), actionForTab(tab))
            }
            val shown = all.filterNot { tabIdFor(it.action) in cleanHidden }
            return shown.ifEmpty { all }
        }
    }
}

/** Dock choices made in CONFIG: button order, hidden tabs and icon size. */
object DockSettings {
    const val DEFAULT_ICON_DP = 21f
    const val MIN_ICON_DP = 16f
    const val MAX_ICON_DP = 30f

    fun cleanIcon(raw: Float): Float =
        if (raw.isFinite()) raw.coerceIn(MIN_ICON_DP, MAX_ICON_DP) else DEFAULT_ICON_DP

    fun cleanOrder(raw: List<String>): List<String> {
        val out = ArrayList<String>()
        raw.forEach { id ->
            val clean = id.trim().lowercase()
            if (clean in DockPin.TAB_IDS && clean !in out) out.add(clean)
        }
        return out
    }

    fun cleanHidden(raw: Set<String>): Set<String> {
        val out = LinkedHashSet<String>()
        raw.forEach { id ->
            val clean = id.trim().lowercase()
            if (clean in DockPin.TAB_IDS) out.add(clean)
        }
        return out
    }
}

/** One built-in sound style for CONFIG. It maps the feedback profiles to WAV files in assets/sounds. */
data class SoundStyle(
    val id: String,
    val label: String,
    val description: String,
    val profiles: Map<String, String>,
    val preview: String,
)

/** Sound styles the user can pick in CONFIG. Each style has its own preview sound. */
object SoundStyles {
    /** No built-in style picked: the loaded sound pack profiles play as they are. */
    const val PACK = "pack"
    const val DEFAULT = PACK

    val SOFT = SoundStyle(
        id = "soft",
        label = "SOFT",
        description = "Quiet muted taps. Default.",
        profiles = mapOf(
            "dock_tap" to "soft_tap.wav",
            "folder_open" to "soft_open.wav",
            "media_button" to "soft_select.wav",
            "toggle" to "soft_toggle.wav",
            "back" to "soft_back.wav",
            "radial_tick" to "soft_radial_tick.wav",
            "radial_open" to "soft_radial_open.wav",
            "radial_switch" to "soft_radial_switch.wav",
            "radial_close" to "soft_radial_close.wav",
        ),
        preview = "soft_select.wav",
    )

    val THOCK = SoundStyle(
        id = "thock",
        label = "THOCK",
        description = "Deep woody keyboard thumps.",
        profiles = mapOf(
            "dock_tap" to "thock_tap.wav",
            "folder_open" to "thock_open.wav",
            "media_button" to "thock_select.wav",
            "toggle" to "thock_toggle.wav",
            "back" to "thock_back.wav",
            "radial_tick" to "thock_radial_tick.wav",
            "radial_open" to "thock_radial_open.wav",
            "radial_switch" to "thock_radial_switch.wav",
            "radial_close" to "thock_radial_close.wav",
        ),
        preview = "thock_select.wav",
    )

    val CLACK = SoundStyle(
        id = "clack",
        label = "CLACK",
        description = "Sharp mechanical switch clicks.",
        profiles = mapOf(
            "dock_tap" to "clack_tap.wav",
            "folder_open" to "clack_open.wav",
            "media_button" to "clack_select.wav",
            "toggle" to "clack_toggle.wav",
            "back" to "clack_back.wav",
            "radial_tick" to "clack_radial_tick.wav",
            "radial_open" to "clack_radial_open.wav",
            "radial_switch" to "clack_radial_switch.wav",
            "radial_close" to "clack_radial_close.wav",
        ),
        preview = "clack_select.wav",
    )

    val DIGITAL = SoundStyle(
        id = "digital",
        label = "DIGITAL",
        description = "Clean synth beeps with radial tech ticks.",
        profiles = mapOf(
            "dock_tap" to "digital_tap.wav",
            "folder_open" to "digital_open.wav",
            "media_button" to "digital_select.wav",
            "toggle" to "digital_toggle.wav",
            "back" to "digital_back.wav",
            "radial_tick" to "digital_radial_tick.wav",
            "radial_open" to "digital_radial_open.wav",
            "radial_switch" to "digital_radial_switch.wav",
            "radial_close" to "digital_radial_close.wav",
        ),
        preview = "digital_select.wav",
    )

    val TECH = SoundStyle(
        id = "tech",
        label = "TECH",
        description = "Sci-fi HUD beeps and soft chirps.",
        profiles = mapOf(
            "dock_tap" to "tech_tap.wav",
            "folder_open" to "tech_open.wav",
            "media_button" to "tech_select.wav",
            "toggle" to "tech_toggle.wav",
            "back" to "tech_back.wav",
            "radial_tick" to "tech_radial_tick.wav",
            "radial_open" to "tech_radial_open.wav",
            "radial_switch" to "tech_radial_switch.wav",
            "radial_close" to "tech_radial_close.wav",
        ),
        preview = "tech_select.wav",
    )

    val NEON = SoundStyle(
        id = "neon",
        label = "NEON",
        description = "Bright high two-tone synth beeps.",
        profiles = mapOf(
            "dock_tap" to "neon_tap.wav",
            "folder_open" to "neon_open.wav",
            "media_button" to "neon_select.wav",
            "toggle" to "neon_toggle.wav",
            "back" to "neon_back.wav",
            "radial_tick" to "neon_radial_tick.wav",
            "radial_open" to "neon_radial_open.wav",
            "radial_switch" to "neon_radial_switch.wav",
            "radial_close" to "neon_radial_close.wav",
        ),
        preview = "neon_select.wav",
    )

    val ALL: List<SoundStyle> = listOf(SOFT, THOCK, CLACK, DIGITAL, TECH, NEON)

    /** Radial menu beeps used when the active pack profile set has no radial sounds. */
    private val RADIAL_FALLBACK: Map<String, String> = mapOf(
        "radial_tick" to "lyn_radial_tick.wav",
        "radial_open" to "lyn_radial_open.wav",
        "radial_switch" to "lyn_radial_switch.wav",
        "radial_close" to "lyn_radial_close.wav",
    )

    /** Every WAV file the styles use, so the engine can preload them for the preview buttons. */
    val FILES: List<String> = ALL.flatMap { style -> style.profiles.values + style.preview }.distinct()

    /** Returns a built-in style id, or [PACK] when no built-in style is picked. */
    fun clean(raw: String?): String {
        val id = raw?.trim()?.lowercase()
        return ALL.firstOrNull { it.id == id }?.id ?: PACK
    }

    /** The built-in style for [id], or null when [PACK] (the pack profiles) is active. */
    fun style(id: String?): SoundStyle? =
        ALL.firstOrNull { it.id == clean(id) }

    fun label(id: String?): String = style(id)?.label ?: "PACK"

    /**
     * Keeps the pack volume, pitch, haptics and profiles, and swaps profiles only for a picked
     * style. With PACK, adds the radial menu beeps when the pack has none.
     */
    fun withProfiles(pack: SoundPack, id: String?): SoundPack {
        val picked = style(id)
        if (picked == null) {
            val missing = RADIAL_FALLBACK.filterKeys { it !in pack.profiles }
            return if (missing.isEmpty()) pack else pack.copy(profiles = pack.profiles + missing)
        }
        return pack.copy(profiles = picked.profiles)
    }
}

/** Sound and haptic settings from sound.json. */
data class SoundPack(
    val globalVolume: Float = 0.65f,
    val basePitch: Float = 1f,
    val pitchJitter: Float = 0.03f,
    val hapticMs: Int = 7,
    val profiles: Map<String, String> = DEFAULT_PROFILES,
) {
    companion object {
        val DEFAULT_PROFILES: Map<String, String> = SoundStyles.SOFT.profiles
    }
}

/** Everything the launcher takes from its packs. Missing or bad parts keep the defaults. */
data class LoadedPacks(
    val palette: LynPalette = LynPalette(),
    val geometry: LynGeometry = LynGeometry(),
    val cardOverrides: Map<String, CardOverride> = emptyMap(),
    val folders: List<FolderSpec> = DEFAULT_FOLDERS,
    val dockPins: List<DockPin> = DockPin.DEFAULT_PINS,
    val appRules: Map<String, PackAppRule> = emptyMap(),
    /** Layout pack web app shortcuts. Null when the pack has no webApps block. */
    val webApps: List<WebApp>? = null,
    val sound: SoundPack = SoundPack(),
    val icons: PackIcons = PackIcons(),
    val defaultDesign: LynDesign = LynDesign(),
    val imported: Boolean = false,
) {
    companion object {
        val DEFAULT_FOLDERS: List<FolderSpec> = listOf(
            FolderSpec(
                id = "folder_dev",
                title = "DEV",
                accentKey = "coral",
                packages = listOf("com.termux", "com.android.chrome"),
            ),
            FolderSpec(
                id = "folder_media",
                title = "MEDIA",
                accentKey = "rose",
                packages = listOf("com.google.android.youtube", "com.spotify.music"),
            ),
        )
    }
}

/** One pack file shown in CONFIG with its source and SHA-256 fingerprint. */
data class PackFileStatus(
    val name: String,
    val source: String,
    val sizeBytes: Int,
    val fingerprint: String,
    val manifest: PackManifest? = null,
)

/** Result of a pack import, shown in CONFIG. */
data class ImportResult(
    val ok: Boolean,
    val message: String,
    val files: List<String> = emptyList(),
)

/** Options for optional media in an exported profile. */
data class BackupMediaOptions(
    val heroArts: Boolean = false,
    val webIcons: Boolean = false,
    val introVideo: Boolean = false,
)

/** What an import file contains, shown before the user replaces current data. */
data class BackupPreview(
    val legacy: Boolean = false,
    val packCount: Int = 0,
    val hasUserFolders: Boolean = false,
    val hasWallpaper: Boolean = false,
    val webAppCount: Int = 0,
    val customThemeCount: Int = 0,
    val homePageCount: Int = 0,
    val heroArtCount: Int = 0,
    val webIconCount: Int = 0,
    val introVideoIncluded: Boolean = false,
)

/** Result of a profile or old backup restore, shown in CONFIG. */
data class BackupResult(
    val ok: Boolean,
    val message: String,
    val settings: org.json.JSONObject? = null,
    /** Custom wallpaper image bytes from a version 2 profile, or null. */
    val wallpaperBytes: ByteArray? = null,
    /** True when a version 2 profile includes the wallpaper block, even with no image. */
    val wallpaperIncluded: Boolean = false,
    /** Optional media files included in the profile. */
    val heroArtBytes: Map<String, ByteArray> = emptyMap(),
    val webIconBytes: Map<String, ByteArray> = emptyMap(),
    val introVideoBytes: ByteArray? = null,
    val preview: BackupPreview? = null,
    internal val packs: Map<String, String> = emptyMap(),
    internal val userFoldersText: String? = null,
)
