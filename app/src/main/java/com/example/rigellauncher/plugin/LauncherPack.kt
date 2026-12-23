package com.example.rigellauncher.plugin

/** Pack file names. Imported packs live in filesDir/packs, bundled packs in assets/packs. */
object PackFiles {
    const val THEME = "launcher_theme.json"
    const val LAYOUT = "launcher_layout.json"
    const val SOUND = "sound.json"
    val ALL: Set<String> = setOf(THEME, LAYOUT, SOUND)
}

/** One HOME folder from launcher_layout.json. */
data class FolderSpec(
    val id: String,
    val title: String,
    val accentKey: String,
    val packages: List<String>,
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
        val DEFAULT_PROFILES: Map<String, String> = mapOf(
            "dock_tap" to "thock_deep.wav",
            "folder_open" to "thock_mid.wav",
            "media_button" to "enter_clack.wav",
        )
    }
}

/** Everything the launcher takes from its packs. Missing or bad parts keep the defaults. */
data class LoadedPacks(
    val palette: RigelPalette = RigelPalette(),
    val geometry: RigelGeometry = RigelGeometry(),
    val cardOverrides: Map<String, CardOverride> = emptyMap(),
    val folders: List<FolderSpec> = DEFAULT_FOLDERS,
    val dockPins: List<DockPin> = DockPin.DEFAULT_PINS,
    val sound: SoundPack = SoundPack(),
    val defaultDesign: RigelDesign = RigelDesign(),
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
)

/** Result of a pack import, shown in CONFIG. */
data class ImportResult(
    val ok: Boolean,
    val message: String,
    val files: List<String> = emptyList(),
)

/** Result of a backup restore, shown in CONFIG. */
data class BackupResult(
    val ok: Boolean,
    val message: String,
    val settings: org.json.JSONObject? = null,
)
