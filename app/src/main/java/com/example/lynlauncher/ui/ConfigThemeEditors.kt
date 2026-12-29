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

// ---- dock editor ----

@Composable
internal fun DockEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val tabs = remember(state.dockPins, state.dockOrder) {
        DockPin.orderedTabs(state.dockPins, state.dockOrder)
    }
    FieldLabel("DOCK BUTTONS")
    Text(
        text = "Choose which tab buttons the dock shows, their order and the icon size. " +
            "Hidden tabs stay reachable with the shoulder keys, Back and Settings. " +
            "AT LEAST ONE BUTTON STAYS SHOWN.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))
    tabs.forEachIndexed { index, tabId ->
        val hidden = tabId in state.dockHidden
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TabThemes.label(tabId),
                    color = if (hidden) palette.mutedText else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = if (hidden) "HIDDEN" else "SHOWN",
                    color = palette.mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                )
            }
            PillButton(
                label = "UP",
                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                fg = palette.textOnDark,
                enabled = index > 0,
            ) { viewModel.moveDockTab(tabId, -1) }
            PillButton(
                label = "DOWN",
                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                fg = palette.textOnDark,
                enabled = index < tabs.lastIndex,
            ) { viewModel.moveDockTab(tabId, 1) }
            PillButton(
                label = if (hidden) "SHOW" else "HIDE",
                bg = if (hidden) palette.surfaceSecondary.copy(alpha = 0.25f) else palette.accentCoral,
                fg = if (hidden) palette.textOnDark else palette.bg,
            ) { viewModel.setDockTabVisible(tabId, hidden) }
        }
    }
    Spacer(Modifier.height(8.dp))
    ConfigSlider(
        label = "DOCK ICON SIZE",
        value = state.dockIconDp,
        range = DockSettings.MIN_ICON_DP..DockSettings.MAX_ICON_DP,
        format = { "${it.roundToInt()} DP" },
        onCommit = viewModel::setDockIconSize,
    )
    Spacer(Modifier.height(8.dp))
    PillButton(
        label = "RESET DOCK",
        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
        fg = palette.textOnDark,
        onClick = viewModel::resetDock,
    )
}

// ---- palette editor ----

@Composable
internal fun PaletteEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val wallpaperColors = LocalLynWallpaperColors.current
    val theme = state.customThemes.firstOrNull { it.id == state.design.preset }
    var activeRole by remember { mutableStateOf(ThemeColorRole.PRIMARY) }
    val presets = remember {
        listOf(Triple(LynPalettes.PACK, "PACK", state.packPalette)) +
            LynPalettes.PRESETS.map { Triple(it.id, it.label, it.palette) }
    }

    FieldLabel("PALETTE")
    Text(
        text = "Each card shows the real style of that palette: glass, neo, flat, outline or hud.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(6.dp))
    ChipRow {
        presets.forEach { (id, label, presetPalette) ->
            PaletteStyleChip(
                label = label,
                samplePalette = presetPalette,
                style = LynPalettes.styleFor(id),
                selected = state.design.preset == id,
            ) { viewModel.setPreset(id) }
        }
        state.customThemes.forEach { custom ->
            val resolved = remember(custom, state.packPalette) {
                ThemeProfiles.resolve(custom, false)
            }
            PaletteStyleChip(
                label = custom.name,
                samplePalette = resolved,
                style = ThemeStyles.clean(custom.style),
                selected = state.design.preset == custom.id,
            ) { viewModel.setPreset(custom.id) }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (theme != null) {
            "CUSTOM PALETTE. EDITS APPLY LIVE AND SAVE."
        } else {
            "Tap Edit, Copy or Duplicate to customize this palette."
        },
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            label = "EDIT COPY",
            bg = palette.accentCoral,
            fg = palette.bg,
            onClick = viewModel::editPalette,
        )
        PillButton(
            label = "DUPLICATE",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::duplicatePalette,
        )
        PillButton(
            label = "RESET",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::resetPalette,
        )
    }
    Spacer(Modifier.height(8.dp))
    ChipRow {
        PillButton(
            label = "COPY CODE",
            bg = palette.accentCoral,
            fg = palette.bg,
            onClick = viewModel::copyThemeCode,
        )
        PillButton(
            label = "PASTE CODE",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::pasteThemeCode,
        )
        PillButton(
            label = "SNAPSHOT",
            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
            fg = palette.textOnDark,
            onClick = viewModel::snapshotTheme,
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Copy code puts the active theme on the clipboard as text with hex colors. " +
            "Paste code adds a theme from that text. Snapshot saves the active theme as a custom theme.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    Spacer(Modifier.height(10.dp))
    PalettePreview(palette = palette)

    if (theme != null) {
        Spacer(Modifier.height(12.dp))
        FieldLabel("MODE")
        ChipRow {
            ThemeModes.ALL.forEach { mode ->
                PillChip(label = ThemeModes.label(mode), selected = theme.mode == mode) {
                    viewModel.setThemeMode(mode)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("TONE")
        ChipRow {
            ThemeTones.ALL.forEach { tone ->
                PillChip(label = ThemeTones.label(tone), selected = theme.tone == tone) {
                    viewModel.setThemeTone(tone)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("STYLE")
        ChipRow {
            ThemeStyles.ALL.forEach { style ->
                PillChip(label = ThemeStyles.label(style), selected = ThemeStyles.clean(theme.style) == style) {
                    viewModel.setThemeStyle(style)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = ThemeStyles.hint(theme.style),
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        ConfigSlider(
            label = "SATURATION",
            value = theme.saturation,
            range = 0f..1f,
            format = { "${(it * 100).roundToInt()}%" },
            onCommit = viewModel::setThemeSaturation,
        )
        Spacer(Modifier.height(6.dp))
        FieldLabel("COLOR ROLE")
        ChipRow {
            ThemeColorRole.ALL.forEach { role ->
                PillChip(label = ThemeColorRole.label(role), selected = activeRole == role) {
                    activeRole = role
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoleColorValue("PRIMARY", theme.primary, Modifier.weight(1f))
            RoleColorValue("SECONDARY", theme.secondary, Modifier.weight(1f))
            RoleColorValue("ACCENT", theme.accent, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("WALLPAPER COLORS")
        if (wallpaperColors.isEmpty()) {
            Text(
                text = "No wallpaper colors yet. Pick a wallpaper or use a combo.",
                color = palette.mutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else {
            ChipRow {
                wallpaperColors.forEach { color ->
                    ColorSwatch(
                        color = color,
                        label = "Use wallpaper color for ${ThemeColorRole.label(activeRole)}",
                    ) { viewModel.setThemeColor(activeRole, color) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("SUGGESTED COMBOS")
        ChipRow {
            ThemeProfiles.COMBOS.forEach { combo ->
                ComboChip(
                    combo = combo,
                    selected = theme.primary == combo.primary &&
                        theme.secondary == combo.secondary &&
                        theme.accent == combo.accent,
                ) { viewModel.applyThemeCombo(combo) }
            }
        }
    }
}

/** Palette chip with a small sample card that shows the palette and its real style. */
@Composable
internal fun PaletteStyleChip(
    label: String,
    samplePalette: LynPalette,
    style: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .navFocus(shape)
            .clip(shape)
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics {
                contentDescription = "$label ${ThemeStyles.label(style)} palette"
                this.selected = selected
            }
            .navClickable(onClickLabel = "$label palette") { onClick() }
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LynPaletteScope(samplePalette, style) {
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(samplePalette.bg)
                    .padding(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glass(samplePalette.surfaceContrast, RoundedCornerShape(8.dp), elevation = 5.dp, blur = false),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 5.dp)
                            .size(width = 16.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(samplePalette.accentCoral),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
        Text(
            text = ThemeStyles.label(style),
            color = if (selected) palette.bg.copy(alpha = 0.75f) else palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

/** Label text with the theme style, so the style is visible before picking. */
internal fun styledThemeLabel(label: String, id: String, themes: List<CustomTheme>): String =
    "$label · ${ThemeStyles.label(ThemeProfiles.styleFor(id, themes))}"

@Composable
internal fun TabThemesEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val presets = remember { listOf(LynPalettes.PACK to "PACK") + LynPalettes.PRESETS.map { it.id to it.label } }
    val themes = state.customThemes
    FieldLabel("TAB THEMES")
    Text(
        text = "Give each tab its own accent and background. Global follows the palette above.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    TabThemes.TABS.forEach { tabId ->
        val selected = TabThemes.selectedFor(state.design.tabThemes, tabId, themes)
        Spacer(Modifier.height(10.dp))
        FieldLabel(TabThemes.label(tabId))
        ChipRow {
            PillChip(label = "GLOBAL", selected = selected == TabThemes.FOLLOW) {
                viewModel.setTabTheme(tabId, TabThemes.FOLLOW)
            }
            presets.forEach { (id, label) ->
                PillChip(
                    label = styledThemeLabel(label, id, themes),
                    selected = selected == id,
                ) {
                    viewModel.setTabTheme(tabId, id)
                }
            }
            themes.forEach { custom ->
                PillChip(
                    label = styledThemeLabel(custom.name, custom.id, themes),
                    selected = selected == custom.id,
                ) {
                    viewModel.setTabTheme(tabId, custom.id)
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    FieldLabel("HOME PAGE THEMES")
    Text(
        text = "Give one Home page its own theme. It overrides the Home tab theme on that page. " +
            "Global follows the Home tab theme.",
        color = palette.mutedText,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
    BentoLayouts.VARIANTS.forEach { variant ->
        val pages = state.homePages[variant]?.takeIf { it.isNotEmpty() }
            ?: listOf(HomePage(BentoPages.FIRST_PAGE_ID, emptyList()))
        pages.forEachIndexed { index, page ->
            val selected = HomePageThemes.selectedFor(state.design.homePageThemes, page.id, themes)
            Spacer(Modifier.height(10.dp))
            FieldLabel("${homeVariantLabel(variant)} · PAGE ${index + 1}")
            ChipRow {
                PillChip(label = "GLOBAL", selected = selected == HomePageThemes.FOLLOW) {
                    viewModel.setHomePageTheme(page.id, HomePageThemes.FOLLOW)
                }
                presets.forEach { (id, label) ->
                    PillChip(
                        label = styledThemeLabel(label, id, themes),
                        selected = selected == id,
                    ) {
                        viewModel.setHomePageTheme(page.id, id)
                    }
                }
                themes.forEach { custom ->
                    PillChip(
                        label = styledThemeLabel(custom.name, custom.id, themes),
                        selected = selected == custom.id,
                    ) {
                        viewModel.setHomePageTheme(page.id, custom.id)
                    }
                }
            }
        }
    }
}

internal fun homeVariantLabel(variant: String): String = when (variant) {
    BentoLayouts.PHONE_PORTRAIT -> "PHONE PORTRAIT"
    BentoLayouts.PHONE_LANDSCAPE -> "PHONE LANDSCAPE"
    BentoLayouts.TABLET_PORTRAIT -> "TABLET PORTRAIT"
    BentoLayouts.TABLET_LANDSCAPE -> "TABLET LANDSCAPE"
    else -> variant.uppercase()
}

@Composable
internal fun PalettePreview(palette: LynPalette, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.bg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 6.dp, blur = false)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "PANEL TEXT",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.accentCoral),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfacePrimary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Aa",
                    color = palette.textOnLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TITLE",
                    color = palette.textOnDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Secondary text",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(palette.accentCoral, palette.accentAmber, palette.accentRose).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RoleColorValue(label: String, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier) {
        Text(
            text = label,
            color = palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = ThemeProfiles.hex(color),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun IntroColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(40.dp)
            .navFocus(shape)
            .clip(shape)
            .background(color)
            .then(if (selected) Modifier.border(2.dp, palette.textOnDark, shape) else Modifier)
            .semantics {
                contentDescription = "Intro color"
                this.selected = selected
            }
            .navClickable(onClickLabel = "Use intro color") { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(palette.bg.copy(alpha = 0.45f)),
            )
        }
    }
}

@Composable
internal fun ColorSwatch(color: Color, label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = label }
            .navClickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(palette.bg.copy(alpha = 0.2f)),
        )
    }
}

@Composable
internal fun ComboChip(combo: ThemeCombo, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = combo.label }
            .navClickable(onClickLabel = combo.label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(combo.primary, combo.secondary, combo.accent).forEach { color ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Spacer(Modifier.size(2.dp))
        Text(
            text = combo.label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
        )
    }
}

