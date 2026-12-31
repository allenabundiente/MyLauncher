package com.example.lynlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.BrowserChoice
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.cyberglass.AddonsConfigSection
import com.example.lynlauncher.cyberglass.CyberGlassConfigSection
import com.example.lynlauncher.data.WebApps
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.GridColumns
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.BentoLayouts
import com.example.lynlauncher.plugin.BentoPages
import com.example.lynlauncher.plugin.Changelog
import com.example.lynlauncher.plugin.ControllerPromptFamilies
import com.example.lynlauncher.plugin.ControllerPromptInput
import com.example.lynlauncher.plugin.ControllerPromptStyles
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.DesktopSettings
import com.example.lynlauncher.plugin.DesktopTheme
import com.example.lynlauncher.plugin.DesktopWidgets
import com.example.lynlauncher.plugin.RecentPileStyles
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.plugin.DockSettings
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.FocusRingColors
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GameIntroColors
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.GameRules
import com.example.lynlauncher.plugin.CustomTheme
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.HomePage
import com.example.lynlauncher.plugin.HomePageThemes
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.LynEffects
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.PackFiles
import com.example.lynlauncher.plugin.PageTransitions
import com.example.lynlauncher.plugin.SoundStyles
import com.example.lynlauncher.plugin.TabThemes
import com.example.lynlauncher.plugin.ThemeColorRole
import com.example.lynlauncher.plugin.ThemeCombo
import com.example.lynlauncher.plugin.ThemeModes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeStyles
import com.example.lynlauncher.plugin.ThemeTones
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import com.example.lynlauncher.theme.LynPaletteScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// ---- building blocks ----

/** Search index for the CONFIG sections: id to title and keywords. */
internal val ConfigSectionSearch: List<Pair<String, String>> = listOf(
    "effects" to "PERFORMANCE DIAL effects preset solid frosted liquid idgaf override force battery heat blur animation super performance mode memory saver reduced motion animations",
    "page_transitions" to "PAGE TRANSITIONS dock pages tabs transition effect speed quality fade slide zoom rise none",
    "system" to "SYSTEM LINKS default launcher home app notification access media session permission",
    "setup" to "HOME & PERMISSIONS setup permissions default home launcher role notifications usage access overlay draw over other apps notification access media accessibility recents exact alarm allow open",
    "desktop" to "DESKTOP MODE second layout dock panel menu bar floating dock pinned recent apps grid folders wallpaper toggle ctrl alt d controller shortcut freeform android version tablet reset magnification hover app grid pages grid columns density auto columns search ctrl space quick controls brightness volume media windows window title bar minimize maximize close restore drag resize edge snapping focus order layout lock unlock locked save tray other apps launch bounds overlay dock permission foreground service usage access recents allow refuse finder popup card hide apps drag into grid right click dock edit replace move left right back home stay dex theme separate custom preset follow launcher colors glass style recents pile fan column row stack pop out animation windows overview task switcher folder preview add app auto arrange clear empty cells recent count show hide recents apps panel shortcut desktop widgets clock battery storage memory uptime calendar text note control music look border radius opacity dock border style resize add remove clear recent apps app shortcut folder pick change switch replace home recents native cyber spinning disc sound bars checklist alarm hud segmented arcs accessibility navigation swipe up clear one by one oldest key ctrl k j",
    "addons" to "ADD-ONS addons add-on optional extras installed manager slots theme desktop enable disable",
    "cyber_glass" to "CYBER GLASS addon add-on cyberpunk neon lime accent blur opacity corner notched angled round hazard stripe frame liquid glass hud widgets alarm radial menu radial slots quick controls wifi wi-fi bluetooth torch flashlight volume brightness haptic tick ring performance per widget override spinning disc profile export import system notification exact snooze radial look shape hexagon octagon polygon opacity size beep beeps tech neon sound",
    "palette" to "PALETTE & THEME colors custom themes edit copy duplicate snapshot reset saturation tone mode style neo skeuomorphism flat outline wallpaper suggested combos tab themes per tab accent background share hex code clipboard paste",
    "glass_layout" to "ICON SHAPE & GLASS tablet dock rail split card radius grid gap blur strength tint opacity main card background card hide show wallpaper window border width shadow depth style neo skeuomorphism flat outline",
    "home_pages" to "HOME PAGES scroll direction horizontal vertical swipe page bar",
    "key_mapping" to "KEY MAPPING controller buttons reset defaults bind swap",
    "game_intro" to "GAME INTRO startup animation effect color speed angle custom video",
    "game_rules" to "GAME RULES deck start view games favorites all apps favorites first add more games tile y star",
    "glass_icons" to "GLASS ICONS layer color per app override mono foreground",
    "wallpaper" to "WALLPAPER style strength pick image",
    "app_index" to "APP INDEX apps layout grid waterfall carousel show icons",
    "cleaner" to "CLEANER SCREEN hide titles subtitles controller help bar status labels app names text scale font size",
    "prompts" to "CONTROLLER PROMPTS family style live state preview hints gamepad",
    "focus_ring" to "FOCUS RING focus outline controller border width color",
    "artifact" to "ARTIFACT IMAGE default hero image remove art",
    "media_wave" to "MEDIA WAVE sound background animation style color speed height album",
    "sound" to "SOUND // FEEDBACK tap volume haptics vibrate style preview thock clack digital tech neon beep beeps chirp radial",
    "packs" to "PACKS // SAFE MODE active pack files import reset defaults last message status",
    "backup" to "PROFILE BACKUP profile backup export import save load restore restore version versioned file desktop grid dock windows widgets HOME pages themes wallpapers key mappings full setup snapshot automatic update",
    "folders" to "FOLDERS home add edit apps",
    "web_apps" to "WEB APPS browser brave chrome youtube pwa site link url shortcut add remove edit rename open with icon image picture logo",
    "hidden" to "HIDDEN APPS unhide show",
    "changelog" to "CHANGELOG release notes version updates history what is new",
)

internal fun configSectionMatches(id: String, needle: String): Boolean {
    if (needle.isBlank()) return false
    val text = ConfigSectionSearch.firstOrNull { it.first == id }?.second ?: id
    val query = needle.trim().lowercase()
    // Each word must match, so "wave height" and "height wave" both find the wave section.
    return query.split(' ').filter { it.isNotBlank() }.all { word -> text.contains(word) }
}

internal fun configQueryHasMatch(query: String): Boolean =
    ConfigSectionSearch.any { configSectionMatches(it.first, query) }

/** Settings sections that match a desktop search query, as id to label. */
internal fun configSearchSections(query: String): List<Pair<String, String>> =
    ConfigSectionSearch
        .filter { configSectionMatches(it.first, query) }
        .map { it.first to configSidebarLabel(it.first) }

internal val ConfigSidebarLabels = mapOf(
    "effects" to "Effects",
    "page_transitions" to "Page transitions",
    "system" to "System links",
    "setup" to "Home & permissions",
    "addons" to "Add-ons",
    "cyber_glass" to "Cyber Glass",
    "desktop" to "Desktop mode",
    "palette" to "Palette & theme",
    "glass_layout" to "Shape & glass",
    "home_pages" to "Home pages",
    "key_mapping" to "Key mapping",
    "game_intro" to "Game intro",
    "game_rules" to "Game rules",
    "glass_icons" to "Glass icons",
    "wallpaper" to "Wallpaper",
    "app_index" to "App index",
    "cleaner" to "Cleaner screen",
    "prompts" to "Controller prompts",
    "focus_ring" to "Focus ring",
    "artifact" to "Artifact image",
    "media_wave" to "Media wave",
    "sound" to "Sound & feedback",
    "packs" to "Packs",
    "backup" to "Profile",
    "folders" to "Folders",
    "web_apps" to "Web apps",
    "hidden" to "Hidden apps",
    "changelog" to "Changelog",
)

internal fun configSidebarLabel(id: String): String =
    ConfigSidebarLabels[id] ?: id.replaceFirstChar { it.uppercase() }

internal fun configVisibleIds(matchingIds: List<String>?): List<String> =
    ConfigSectionSearch.map { it.first }.filter { matchingIds == null || it in matchingIds }

@Composable
internal fun SettingsNoMatch(query: String) {
    val palette = LocalLynPalette.current
    Text(
        text = "NO SETTINGS MATCH \"" + query.trim().uppercase() + "\"",
        color = palette.mutedText,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
}

/** Settings search: a dark field with an amber frame, so it stands out from the cards. */
@Composable
internal fun SettingsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    active: Boolean,
    onActivate: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    val frame = if (active) palette.accentCoral else palette.accentAmber.copy(alpha = 0.75f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .then(
                if (active) {
                    Modifier.clip(shape)
                } else {
                    Modifier
                        .focusRequester(focusRequester)
                        .navFocus(shape)
                        .clip(shape)
                        .navClickable(onClickLabel = "Search settings") { onActivate() }
                },
            )
            .background(palette.bg.copy(alpha = 0.72f))
            .border(if (active) 2.dp else 1.5.dp, frame, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchGlyph(tint = palette.accentAmber, iconSize = 15.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (active) {
                if (value.isEmpty()) {
                    Text(
                        text = "Search settings",
                        color = palette.mutedText,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = "Search settings" },
                )
            } else {
                Text(
                    text = value.ifEmpty { "Search settings" },
                    color = if (value.isEmpty()) palette.mutedText else palette.textOnDark,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value.isNotEmpty()) {
            Text(
                text = "CLEAR",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .navFocus(RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .navClickable(onClickLabel = "Clear search") { onValueChange("") }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

/** Left sidebar list, like the navigation column in the reference image. */
@Composable
internal fun SettingsSidebar(
    matchingIds: List<String>?,
    selectedId: String,
    onSelect: (String) -> Unit,
    firstFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val ids = configVisibleIds(matchingIds)
    // The scroll viewport sits inside the rounded panel, so list items never clip at the top or bottom edge.
    Column(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
            .padding(vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape((radius - 6.dp).coerceAtLeast(6.dp)))
                .verticalScroll(rememberPageScroll("config_sidebar"))
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ids.forEachIndexed { index, id ->
                val active = id == selectedId
                val label = configSidebarLabel(id)
                val shape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (index == 0 && firstFocusRequester != null) {
                                Modifier.focusRequester(firstFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .navFocus(shape)
                        .clip(shape)
                        .background(if (active) palette.accentCoral.copy(alpha = 0.18f) else Color.Transparent)
                        .then(
                            if (active) {
                                Modifier.border(1.dp, palette.accentCoral.copy(alpha = 0.55f), shape)
                            } else {
                                Modifier
                            },
                        )
                        .navClickable(onClickLabel = "Open $label") { onSelect(id) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    SectionGlyph(id = id, tint = if (active) palette.accentCoral else palette.mutedText)
                    Text(
                        text = label,
                        color = if (active) palette.textOnDark else palette.mutedText,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Compact section picker for phones and narrow windows. */
@Composable
internal fun SettingsChipRow(
    matchingIds: List<String>?,
    selectedId: String,
    onSelect: (String) -> Unit,
    firstFocusRequester: FocusRequester? = null,
) {
    val palette = LocalLynPalette.current
    val ids = configVisibleIds(matchingIds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ids.forEachIndexed { index, id ->
            val active = id == selectedId
            val label = configSidebarLabel(id)
            val shape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .then(
                        if (index == 0 && firstFocusRequester != null) {
                            Modifier.focusRequester(firstFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .heightIn(min = 44.dp)
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.18f))
                    .navClickable(onClickLabel = "Open $label") { onSelect(id) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SectionGlyph(
                    id = id,
                    tint = if (active) palette.bg else palette.mutedText,
                    sizeDp = 13,
                )
                Text(
                    text = label,
                    color = if (active) palette.bg else palette.textOnDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Small line glyph per CONFIG section, in the style of the reference sidebar icons. */
