package com.example.lynlauncher.plugin

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Guide palette: warm obsidian, parchment cream, taupe, coral, amber and rose. */
@Immutable
data class LynPalette(
    val bg: Color = Color(0xFF13110F),
    val surfacePrimary: Color = Color(0xFFEDE8D8),
    val surfaceSecondary: Color = Color(0xFFA89A87),
    val surfaceContrast: Color = Color(0xFF1B1917),
    val textOnLight: Color = Color(0xFF1A1715),
    val textOnDark: Color = Color(0xFFEDE8D8),
    val accentCoral: Color = Color(0xFFE57E57),
    val accentAmber: Color = Color(0xFFF5BE6B),
    val accentRose: Color = Color(0xFFEC5E68),
) {
    /**
     * Higher-contrast secondary text for dark surfaces. The grey text is blended toward the
     * main text color, so small labels and descriptions stay readable on glass.
     */
    val mutedText: Color
        get() = Color(
            red = surfaceSecondary.red + (textOnDark.red - surfaceSecondary.red) * 0.45f,
            green = surfaceSecondary.green + (textOnDark.green - surfaceSecondary.green) * 0.45f,
            blue = surfaceSecondary.blue + (textOnDark.blue - surfaceSecondary.blue) * 0.45f,
            alpha = 1f,
        )

    /** Maps a pack accent key ("coral", "amber", "rose") to a palette color. */
    fun accentFor(key: String): Color = when (key.lowercase()) {
        "coral" -> accentCoral
        "amber" -> accentAmber
        "rose" -> accentRose
        else -> surfaceSecondary
    }
}

/** Per-card color overrides from launcher_theme.json. A null field keeps the default. */
@Immutable
data class CardOverride(
    val bg: Color? = null,
    val accent: Color? = null,
    val text: Color? = null,
)

@Immutable
data class LynGeometry(
    val cardRadiusDp: Float = 26f,
    val gridGapDp: Float = 12f,
    val dockMode: String = DOCK_RAIL_LEFT,
    val glassOpacity: Float = 1f,
    val glassBlur: Float = 0.65f,
    val glassTint: Float = 0.45f,
    /** Multiplier for the large glass window on each screen. 0 = clear, 1 = normal glass. */
    val mainCardOpacity: Float = 1f,
    /** Blur strength of the large glass window. 0 = sharp wallpaper, 1 = normal blur. */
    val mainCardBlur: Float = 1f,
    val borderWidthDp: Float = 1f,
    val shadowScale: Float = 1f,
) {
    companion object {
        const val DOCK_RAIL_LEFT = "rail_left"
        const val DOCK_BOTTOM_SPLIT = "bottom_split"
    }
}

/** Wallpaper styles drawn by the in-app backdrop, plus CUSTOM for a picked image. */
object WallpaperStyles {
    const val AURORA = "aurora"
    const val GRID = "grid"
    const val ORBIT = "orbit"
    const val WAVES = "waves"
    const val SOLID = "solid"
    const val CUSTOM = "custom"

    val BUILT_IN: List<String> = listOf(AURORA, GRID, ORBIT, WAVES, SOLID)
    val ALL: List<String> = BUILT_IN + CUSTOM

    fun clean(raw: String): String = raw.lowercase().takeIf { it in ALL } ?: AURORA
}

/** Shape mask used for app icons, so old and new icon formats look even. */
object IconShapes {
    const val ROUND = "round"
    const val CIRCLE = "circle"
    const val SQUARE = "square"

    val ALL: List<String> = listOf(ROUND, CIRCLE, SQUARE)

    fun clean(raw: String): String = raw.lowercase().takeIf { it in ALL } ?: ROUND
}

/** Color choices for the focus ring around the focused control. */
object FocusRingColors {
    const val AMBER = "amber"
    const val CORAL = "coral"
    const val ROSE = "rose"
    const val WHITE = "white"

    val ALL: List<String> = listOf(AMBER, CORAL, ROSE, WHITE)

    fun clean(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: AMBER

    fun label(id: String): String = clean(id).uppercase()
}

/** Optional glass icon tile: which adaptive layer goes on the frosted tile. */
object GlassIconLayers {
    const val MONO = "mono"
    const val FOREGROUND = "foreground"

    val ALL: List<String> = listOf(MONO, FOREGROUND)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: MONO

    fun label(id: String): String = when (clean(id)) {
        FOREGROUND -> "FOREGROUND"
        else -> "MONO"
    }
}

/** Color of the layer on the glass icon tile. */
object GlassIconColors {
    const val ORIGINAL = "original"
    const val TINT = "tint"

    val ALL: List<String> = listOf(ORIGINAL, TINT)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: ORIGINAL

    fun label(id: String): String = if (clean(id) == TINT) "THEME TINT" else "ORIGINAL"
}

/** Per-app glass icon override. DEFAULT follows the global choice. */
object GlassIconOverrides {
    const val DEFAULT = "default"
    const val OFF = "off"
    const val MONO = "mono"
    const val FOREGROUND = "foreground"

    val ALL: List<String> = listOf(DEFAULT, OFF, MONO, FOREGROUND)

    fun clean(raw: String?): String = raw?.trim()?.lowercase()?.takeIf { it in ALL } ?: DEFAULT

    fun label(id: String): String = when (clean(id)) {
        OFF -> "OFF"
        MONO -> "GLASS MONO"
        FOREGROUND -> "GLASS FOREGROUND"
        else -> "DEFAULT"
    }

    fun next(id: String): String {
        val all = ALL
        return all[(all.indexOf(clean(id)) + 1) % all.size]
    }
}

/** Layout style of the APP INDEX screen. */
object AppIndexLayouts {
    const val GRID = "grid"
    const val WATERFALL = "waterfall"
    const val CAROUSEL = "carousel"

    val ALL: List<String> = listOf(GRID, WATERFALL, CAROUSEL)

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in ALL) value else GRID
    }

    fun label(id: String): String = when (clean(id)) {
        WATERFALL -> "WATERFALL"
        CAROUSEL -> "CAROUSEL"
        else -> "GRID"
    }
}

/** Column choices for the APPS app grids and the app grid in a HOME folder. */
object GridColumns {
    val ALL: List<Int> = listOf(4, 5, 6)
    const val DEFAULT = 4

    /** Keeps 4, 5 or 6. Any other value falls back to 4. */
    fun clean(value: Int): Int = if (value in ALL) value else DEFAULT

    /** Reads a saved or backup value. Missing or bad text falls back to 4. */
    fun clean(raw: String?): Int = clean(raw?.trim()?.toIntOrNull() ?: DEFAULT)
}

/** Effect patterns for the GAME mode startup animation. */
object GameIntroEffects {
    const val DOTS = "dots"
    const val HONEYCOMB = "honeycomb"
    const val RINGS = "rings"
    const val STRIPES = "stripes"

    val ALL: List<String> = listOf(DOTS, HONEYCOMB, RINGS, STRIPES)

    fun clean(raw: String?): String {
        val value = raw?.trim()?.lowercase().orEmpty()
        return if (value in ALL) value else DOTS
    }

    fun label(id: String): String = when (clean(id)) {
        HONEYCOMB -> "HONEYCOMB"
        RINGS -> "RINGS"
        STRIPES -> "STRIPES"
        else -> "DOTS"
    }
}

/** Color choices for the GAME mode startup animation. */
object GameIntroColors {
    val ALL: List<Color> = listOf(
        Color(0xFF8BE9FF),
        Color(0xFFF5BE6B),
        Color(0xFFE57E57),
        Color(0xFFEC5E68),
        Color(0xFFB4FF5C),
        Color(0xFFB36BFF),
        Color(0xFFFF8FD8),
        Color(0xFFF4EFE4),
    )

    val DEFAULT: Color = Color(0xFF8BE9FF)
}

/** GAME mode startup animation settings. A custom video replaces the built-in logo animation. */
@Immutable
data class LynGameIntro(
    val enabled: Boolean = true,
    val effect: String = GameIntroEffects.DOTS,
    val color: Color = GameIntroColors.DEFAULT,
    val speed: Float = 1f,
    val angleDeg: Float = 0f,
    val videoPath: String? = null,
)

/** GAME tab rules: default deck view, favorite order and the add tile. */
object GameRules {
    const val DECK_GAMES = "games"
    const val DECK_FAVORITES = "favorites"
    const val DECK_ALL = "all"

    val DECKS: List<String> = listOf(DECK_GAMES, DECK_FAVORITES, DECK_ALL)

    fun cleanDeck(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in DECKS } ?: DECK_GAMES

    fun label(id: String): String = when (cleanDeck(id)) {
        DECK_FAVORITES -> "FAVORITES"
        DECK_ALL -> "ALL APPS"
        else -> "GAMES"
    }
}

/** Cleaner screen toggles. Errors and permission messages are never hidden. */
@Immutable
data class LynClean(
    val hideTitles: Boolean = false,
    val hideSubtitles: Boolean = false,
    val hideControllerHelp: Boolean = false,
    val hideStatusLabels: Boolean = false,
    val hideAppNames: Boolean = false,
)

/** User-tweakable design choices. Stored in shared preferences, not in a pack. */
@Immutable
data class LynDesign(
    val preset: String = LynPalettes.PACK,
    val wallpaperStyle: String = WallpaperStyles.AURORA,
    val wallpaperStrength: Float = 0.75f,
    /** When false the wallpaper stays crisp. Panel glass blur is a separate setting. */
    val wallpaperBlur: Boolean = true,
    val iconShape: String = IconShapes.ROUND,
    val effectPreset: String = EffectPresets.DEFAULT,
    /** Keeps the chosen dial step even when battery saver or heat asks for a lower step. */
    val effectForce: Boolean = false,
    /** Saves battery and memory: forces SOLID, stops heavy motion and frees caches. */
    val superPerformance: Boolean = false,
    /** Page transition when changing dock pages. See [PageTransitions]. */
    val pageTransitionEffect: String = PageTransitions.DEFAULT_EFFECT,
    val pageTransitionSpeedMs: Float = PageTransitions.DEFAULT_SPEED_MS,
    val pageTransitionQuality: String = PageTransitions.DEFAULT_QUALITY,
    val promptFamily: String = ControllerPromptFamilies.AUTO,
    val promptStyle: String = ControllerPromptStyles.DEFAULT,
    val appIndexLayout: String = AppIndexLayouts.GRID,
    val appIndexShowIcons: Boolean = true,
    /** Columns for the APPS app grids and the app grid in a HOME folder. See [GridColumns]. */
    val gridColumns: Int = GridColumns.DEFAULT,
    /** Optional glass icon tiles. Off by default. */
    val glassIcons: Boolean = false,
    val glassIconLayer: String = GlassIconLayers.MONO,
    val glassIconColor: String = GlassIconColors.ORIGINAL,
    /** Key: "package/activity". Value: one of [GlassIconOverrides]. Missing keys follow the global choice. */
    val glassIconOverrides: Map<String, String> = emptyMap(),
    val hideTitles: Boolean = false,
    val hideSubtitles: Boolean = false,
    val hideControllerHelp: Boolean = false,
    val hideStatusLabels: Boolean = false,
    val hideAppNames: Boolean = false,
    /** Text scale multiplier for all text: 0.85 to 1.2. */
    val textScale: Float = 1f,
    /** Color of the focus ring around the focused control. See [FocusRingColors]. */
    val focusRingColor: String = FocusRingColors.AMBER,
    /** Width of the focus ring in dp: 1.5 to 5. */
    val focusRingWidthDp: Float = 3f,
    /** Per-tab theme ids. A missing tab follows [preset]. See [TabThemes]. */
    val tabThemes: Map<String, String> = emptyMap(),
    /** Per-HOME-page theme ids, keyed by page id. See [HomePageThemes]. */
    val homePageThemes: Map<String, String> = emptyMap(),
    /** Shows the large glass window card around each screen. Off shows the wallpaper directly. */
    val backgroundCard: Boolean = true,
    /** Start view of the GAME deck. See [GameRules]. */
    val gameDeck: String = GameRules.DECK_GAMES,
    /** Puts favorite games first in the GAME deck. */
    val gameFavoritesFirst: Boolean = false,
    /** Shows the ADD MORE GAMES tile at the end of the GAME deck. */
    val gameShowAdd: Boolean = true,
)

/** Built-in palette presets. PACK keeps the colors from launcher_theme.json. */
object LynPalettes {
    const val PACK = "pack"

    @Immutable
    data class Preset(
        val id: String,
        val label: String,
        val palette: LynPalette,
        /** Overall design style of this preset. See [ThemeStyles]. */
        val style: String = ThemeStyles.GLASS,
    )

    val PRESETS: List<Preset> = listOf(
        Preset(
            id = "neon",
            label = "NEON",
            palette = LynPalette(
                bg = Color(0xFF0B0B1A),
                surfacePrimary = Color(0xFFE8E6FF),
                surfaceSecondary = Color(0xFF8E8AA8),
                surfaceContrast = Color(0xFF17172B),
                textOnLight = Color(0xFF12121F),
                textOnDark = Color(0xFFECE9FF),
                accentCoral = Color(0xFFFF4FD8),
                accentAmber = Color(0xFF5CF2FF),
                accentRose = Color(0xFFB36BFF),
            ),
        ),
        Preset(
            id = "ember",
            label = "EMBER",
            palette = LynPalette(
                bg = Color(0xFF170D0A),
                surfacePrimary = Color(0xFFF3E3D3),
                surfaceSecondary = Color(0xFFB08D7A),
                surfaceContrast = Color(0xFF24130E),
                textOnLight = Color(0xFF1E120D),
                textOnDark = Color(0xFFF3E3D3),
                accentCoral = Color(0xFFFF6B35),
                accentAmber = Color(0xFFFFC14D),
                accentRose = Color(0xFFFF3D5A),
            ),
        ),
        Preset(
            id = "forest",
            label = "FOREST",
            palette = LynPalette(
                bg = Color(0xFF0B1410),
                surfacePrimary = Color(0xFFE3EFE4),
                surfaceSecondary = Color(0xFF8FA894),
                surfaceContrast = Color(0xFF13211A),
                textOnLight = Color(0xFF0F1B14),
                textOnDark = Color(0xFFE3EFE4),
                accentCoral = Color(0xFF5FD38A),
                accentAmber = Color(0xFFD8E86A),
                accentRose = Color(0xFF3FB8A0),
            ),
        ),
        Preset(
            id = "mono",
            label = "MONO",
            palette = LynPalette(
                bg = Color(0xFF101010),
                surfacePrimary = Color(0xFFECECEC),
                surfaceSecondary = Color(0xFF9A9A9A),
                surfaceContrast = Color(0xFF1C1C1C),
                textOnLight = Color(0xFF111111),
                textOnDark = Color(0xFFECECEC),
                accentCoral = Color(0xFFFFFFFF),
                accentAmber = Color(0xFFC9C9C9),
                accentRose = Color(0xFF8A8A8A),
            ),
        ),
        Preset(
            id = "arcade",
            label = "ARCADE",
            palette = LynPalette(
                bg = Color(0xFF0D0716),
                surfacePrimary = Color(0xFFF5E9FF),
                surfaceSecondary = Color(0xFFA48BC0),
                surfaceContrast = Color(0xFF1D0F2E),
                textOnLight = Color(0xFF170B24),
                textOnDark = Color(0xFFF5E9FF),
                accentCoral = Color(0xFFFF2E88),
                accentAmber = Color(0xFFFFE14D),
                accentRose = Color(0xFF39FFB0),
            ),
        ),
        Preset(
            id = "sakura",
            label = "SAKURA",
            palette = LynPalette(
                bg = Color(0xFF1A1014),
                surfacePrimary = Color(0xFFF8E7EC),
                surfaceSecondary = Color(0xFFC29AA7),
                surfaceContrast = Color(0xFF2A171E),
                textOnLight = Color(0xFF24141A),
                textOnDark = Color(0xFFF8E7EC),
                accentCoral = Color(0xFFFF8FA3),
                accentAmber = Color(0xFFFFD3A5),
                accentRose = Color(0xFFF25F8A),
            ),
        ),
        Preset(
            id = "neo",
            label = "NEO",
            style = ThemeStyles.NEO,
            palette = LynPalette(
                bg = Color(0xFF221D1A),
                surfacePrimary = Color(0xFFF0E7DA),
                surfaceSecondary = Color(0xFFB3A594),
                surfaceContrast = Color(0xFF3A322C),
                textOnLight = Color(0xFF231C17),
                textOnDark = Color(0xFFF0E7DA),
                accentCoral = Color(0xFFE57E57),
                accentAmber = Color(0xFFF5BE6B),
                accentRose = Color(0xFFEC5E68),
            ),
        ),
        Preset(
            id = "flat",
            label = "FLAT",
            style = ThemeStyles.FLAT,
            palette = LynPalette(
                bg = Color(0xFF15181C),
                surfacePrimary = Color(0xFFECEFF3),
                surfaceSecondary = Color(0xFF97A0AB),
                surfaceContrast = Color(0xFF252B33),
                textOnLight = Color(0xFF15181C),
                textOnDark = Color(0xFFECEFF3),
                accentCoral = Color(0xFF4F9DFF),
                accentAmber = Color(0xFFFFC94D),
                accentRose = Color(0xFFFF5C7A),
            ),
        ),
        Preset(
            id = "outline",
            label = "OUTLINE",
            style = ThemeStyles.OUTLINE,
            palette = LynPalette(
                bg = Color(0xFF07090C),
                surfacePrimary = Color(0xFFEAF6FF),
                surfaceSecondary = Color(0xFF8FA3B8),
                surfaceContrast = Color(0xFF10151B),
                textOnLight = Color(0xFF0A1016),
                textOnDark = Color(0xFFEAF6FF),
                accentCoral = Color(0xFF4FE3FF),
                accentAmber = Color(0xFFC8FF5C),
                accentRose = Color(0xFFFF6BD6),
            ),
        ),
        // HUD poster palettes: hard panels, small readouts, thin lines, barcodes and brackets.
        Preset(
            id = "horizon",
            label = "HORIZON",
            style = ThemeStyles.HUD,
            palette = LynPalette(
                bg = Color(0xFFD6D8D7),
                surfacePrimary = Color(0xFFD6D8D7),
                surfaceSecondary = Color(0xFF8A8F93),
                surfaceContrast = Color(0xFF0E0E0F),
                textOnLight = Color(0xFF0E0E0F),
                textOnDark = Color(0xFFF4F4F2),
                accentCoral = Color(0xFFF5192D),
                accentAmber = Color(0xFFF5192D),
                accentRose = Color(0xFF0E0E0F),
            ),
        ),
        Preset(
            id = "spy_spider",
            label = "SPY SPIDER",
            style = ThemeStyles.HUD,
            palette = LynPalette(
                bg = Color(0xFFC9C7C5),
                surfacePrimary = Color(0xFFC9C7C5),
                surfaceSecondary = Color(0xFF8C8A88),
                surfaceContrast = Color(0xFF111111),
                textOnLight = Color(0xFF111111),
                textOnDark = Color(0xFFF5F4F2),
                accentCoral = Color(0xFFF07C12),
                accentAmber = Color(0xFFF07C12),
                accentRose = Color(0xFF111111),
            ),
        ),
        Preset(
            id = "t_bot",
            label = "T-BOT",
            style = ThemeStyles.HUD,
            palette = LynPalette(
                bg = Color(0xFFC3CACA),
                surfacePrimary = Color(0xFFC3CACA),
                surfaceSecondary = Color(0xFF1C2233),
                surfaceContrast = Color(0xFF141414),
                textOnLight = Color(0xFF141414),
                textOnDark = Color(0xFFF2F4F3),
                accentCoral = Color(0xFFF4F000),
                accentAmber = Color(0xFFF4F000),
                accentRose = Color(0xFF1C2233),
            ),
        ),
        Preset(
            id = "king",
            label = "KING",
            style = ThemeStyles.HUD,
            palette = LynPalette(
                bg = Color(0xFFD11F1F),
                surfacePrimary = Color(0xFFFFFFFF),
                surfaceSecondary = Color(0xFF8A8F93),
                surfaceContrast = Color(0xFF0D0D0D),
                textOnLight = Color(0xFF0D0D0D),
                textOnDark = Color(0xFFFFFFFF),
                accentCoral = Color(0xFFE8B90C),
                accentAmber = Color(0xFFE8B90C),
                accentRose = Color(0xFF8A8F93),
            ),
        ),
        Preset(
            id = "cyber",
            label = "CYBER",
            palette = LynPalette(
                bg = Color(0xFF06110D),
                surfacePrimary = Color(0xFFE4FFE9),
                surfaceSecondary = Color(0xFF7FA895),
                surfaceContrast = Color(0xFF0D1F18),
                textOnLight = Color(0xFF07130E),
                textOnDark = Color(0xFFE4FFE9),
                accentCoral = Color(0xFFB6FF3B),
                accentAmber = Color(0xFF39E6FF),
                accentRose = Color(0xFFFF4CD8),
            ),
        ),
        Preset(
            id = "mint",
            label = "MINT",
            palette = LynPalette(
                bg = Color(0xFF0C1513),
                surfacePrimary = Color(0xFFE3F5EF),
                surfaceSecondary = Color(0xFF8DB0A5),
                surfaceContrast = Color(0xFF14241F),
                textOnLight = Color(0xFF0D1A16),
                textOnDark = Color(0xFFE3F5EF),
                accentCoral = Color(0xFF4FE0B0),
                accentAmber = Color(0xFFF2E27A),
                accentRose = Color(0xFF4FB7E8),
            ),
        ),
        Preset(
            id = "dusk",
            label = "DUSK",
            style = ThemeStyles.NEO,
            palette = LynPalette(
                bg = Color(0xFF1A1524),
                surfacePrimary = Color(0xFFF0E7F2),
                surfaceSecondary = Color(0xFFA99BB5),
                surfaceContrast = Color(0xFF2E263C),
                textOnLight = Color(0xFF1C1528),
                textOnDark = Color(0xFFF0E7F2),
                accentCoral = Color(0xFF9C7BFF),
                accentAmber = Color(0xFFFFB37A),
                accentRose = Color(0xFFFF7AB8),
            ),
        ),
    )

    fun cleanPreset(id: String): String {
        val clean = id.lowercase()
        return if (clean == PACK || PRESETS.any { it.id == clean }) clean else PACK
    }

    fun paletteFor(id: String, packPalette: LynPalette): LynPalette {
        val clean = cleanPreset(id)
        if (clean == PACK) return packPalette
        return PRESETS.firstOrNull { it.id == clean }?.palette ?: packPalette
    }

    /** Design style of a built-in preset. The pack and unknown ids keep the GLASS look. */
    fun styleFor(id: String): String {
        val clean = cleanPreset(id)
        if (clean == PACK) return ThemeStyles.GLASS
        return PRESETS.firstOrNull { it.id == clean }?.let { ThemeStyles.clean(it.style) } ?: ThemeStyles.GLASS
    }
}

/** Clamps every numeric value that comes from a pack, a backup or a slider. */
object ValueClamp {
    fun cardRadius(raw: Float): Float = raw.coerceIn(0f, 40f)
    fun gridGap(raw: Float): Float = raw.coerceIn(0f, 28f)
    fun volume(raw: Float): Float = raw.coerceIn(0f, 1f)
    fun pitch(raw: Float): Float = raw.coerceIn(0.5f, 2f)
    fun hapticMs(raw: Int): Int = raw.coerceIn(0, 40)
    fun glassOpacity(raw: Float): Float = raw.coerceIn(0.4f, 1f)
    fun glassBlur(raw: Float): Float = raw.coerceIn(0f, 1f)
    fun glassTint(raw: Float): Float = raw.coerceIn(0f, 1f)
    fun mainCardOpacity(raw: Float): Float = raw.coerceIn(0f, 1f)
    fun mainCardBlur(raw: Float): Float = raw.coerceIn(0f, 1f)
    fun borderWidth(raw: Float): Float = raw.coerceIn(0f, 3f)
    fun shadowScale(raw: Float): Float = raw.coerceIn(0f, 2f)
    fun wallpaperStrength(raw: Float): Float = raw.coerceIn(0.15f, 1f)
    fun wallpaperStyle(raw: String): String = WallpaperStyles.clean(raw)
    fun textScale(raw: Float): Float = if (raw.isFinite()) raw.coerceIn(0.85f, 1.2f) else 1f
    fun focusRingWidth(raw: Float): Float = if (raw.isFinite()) raw.coerceIn(1.5f, 5f) else 3f
    fun introSpeed(raw: Float): Float = if (raw.isFinite()) raw.coerceIn(0.5f, 2f) else 1f
    fun introAngle(raw: Float): Float {
        if (!raw.isFinite()) return 0f
        val wrapped = raw % 360f
        return if (wrapped < 0f) wrapped + 360f else wrapped
    }
}
