package com.example.lynlauncher.ui

import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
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
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.plugin.AppIndexLayouts
import com.example.lynlauncher.plugin.AppOverrides
import com.example.lynlauncher.plugin.ControllerPromptFamilies
import com.example.lynlauncher.plugin.ControllerPromptInput
import com.example.lynlauncher.plugin.ControllerPromptStyles
import com.example.lynlauncher.plugin.ControlActions
import com.example.lynlauncher.plugin.EffectPresets
import com.example.lynlauncher.plugin.FolderSpec
import com.example.lynlauncher.plugin.GameIntroColors
import com.example.lynlauncher.plugin.GameIntroEffects
import com.example.lynlauncher.plugin.CustomTheme
import com.example.lynlauncher.plugin.GlassIconColors
import com.example.lynlauncher.plugin.GlassIconLayers
import com.example.lynlauncher.plugin.GlassIconOverrides
import com.example.lynlauncher.plugin.HomeOrientations
import com.example.lynlauncher.plugin.IconShapes
import com.example.lynlauncher.plugin.KeyNames
import com.example.lynlauncher.plugin.LynEffects
import com.example.lynlauncher.plugin.LynGeometry
import com.example.lynlauncher.plugin.LynPalette
import com.example.lynlauncher.plugin.LynPalettes
import com.example.lynlauncher.plugin.ThemeColorRole
import com.example.lynlauncher.plugin.ThemeCombo
import com.example.lynlauncher.plugin.ThemeModes
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.ThemeTones
import com.example.lynlauncher.plugin.WallpaperStyles
import com.example.lynlauncher.theme.LocalLynClean
import com.example.lynlauncher.theme.LocalLynEffects
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.theme.LocalLynWallpaperColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * CONFIG tab: system links, design tweaks, wallpaper, packs (safe mode),
 * backup, folders, art image, volume and haptics.
 */
@Composable
fun ConfigTabScreen(
    state: LauncherUiState,
    apps: List<AppEntry>,
    viewModel: LauncherViewModel,
    onPickArt: () -> Unit,
    onPickWallpaper: () -> Unit,
    onImportPack: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPickIntroVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val clean = LocalLynClean.current
    val gap = geometry.gridGapDp.dp
    val radius = geometry.cardRadiusDp.dp
    val context = LocalContext.current

    var folderDraft by remember { mutableStateOf<FolderDraft?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var keyCapture by remember { mutableStateOf<String?>(null) }
    var keyNote by remember { mutableStateOf<String?>(null) }
    var expandedSection by rememberSaveable { mutableStateOf<String?>("effects") }
    var sectionQuery by rememberSaveable { mutableStateOf("") }
    val toggleSection: (String) -> Unit = { id ->
        if (sectionQuery.isNotBlank()) {
            sectionQuery = ""
            expandedSection = id
        } else {
            expandedSection = if (expandedSection == id) null else id
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (!clean.hideTitles || !clean.hideSubtitles) {
                Column {
                    if (!clean.hideTitles) {
                        Text(
                            text = "CONFIG // TERMINAL",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp,
                        )
                    }
                    if (!clean.hideSubtitles) {
                        Text(
                            text = "SETTINGS",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (sectionQuery.isEmpty()) {
                    Text(
                        text = "SEARCH SETTINGS",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    )
                }
                BasicTextField(
                    value = sectionQuery,
                    onValueChange = { raw ->
                        sectionQuery = raw.filter { !it.isISOControl() }.take(40)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Search settings" },
                )
            }
            if (sectionQuery.isNotBlank()) {
                Text(
                    text = if (configQueryHasMatch(sectionQuery)) {
                        "SHOWING MATCHING SECTIONS. TAP A SECTION TITLE TO CLOSE SEARCH."
                    } else {
                        "NO SETTINGS MATCH \"" + sectionQuery.trim().uppercase() + "\""
                    },
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    lineHeight = 14.sp,
                )
            }

            val hiddenApps = state.appOverrides.filterValues { it.hidden }
            val performanceNow = LocalLynEffects.current.performance

            ConfigSection(
                id = "effects",
                title = "EFFECTS // PRESET",
                subtitle = "Performance, quality and IDGAF presets.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {
            EffectsSection(state = state, viewModel = viewModel)            }

            ConfigSection(
                id = "system",
                title = "SYSTEM LINKS",
                subtitle = "Default launcher and notification access.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {
            ConfigRow(
                title = "DEFAULT LAUNCHER",
                description = "Set LYN Launcher as the home app.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_HOME_SETTINGS) },
            )

            ConfigRow(
                title = "NOTIFICATION ACCESS",
                description = "Lets the media card read the active music session.",
                actionLabel = "OPEN",
                radiusDp = geometry.cardRadiusDp,
                onClick = { openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
            )
            }

            ConfigSection(
                id = "palette",
                title = "PALETTE & THEME",
                subtitle = "Palette, colors and custom themes.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {
            ConfigCard {
                PaletteEditor(state = state, viewModel = viewModel)
            }
            }

            ConfigSection(
                id = "glass_layout",
                title = "ICON SHAPE & GLASS",
                subtitle = "Icon shape, tablet dock, cards, blur, borders and shadows.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {
            ConfigCard {

                FieldLabel("ICON SHAPE")
                ChipRow {
                    IconShapes.ALL.forEach { shape ->
                        PillChip(label = shape.uppercase(), selected = state.design.iconShape == shape) {
                            viewModel.setIconShape(shape)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("TABLET DOCK")
                ChipRow {
                    PillChip(
                        label = "RAIL",
                        selected = state.geometry.dockMode == LynGeometry.DOCK_RAIL_LEFT,
                    ) { viewModel.setDockMode(LynGeometry.DOCK_RAIL_LEFT) }
                    PillChip(
                        label = "SPLIT",
                        selected = state.geometry.dockMode == LynGeometry.DOCK_BOTTOM_SPLIT,
                    ) { viewModel.setDockMode(LynGeometry.DOCK_BOTTOM_SPLIT) }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "TABLETS ONLY. DEFAULT COMES FROM geometry.dockMode IN THE THEME PACK. PHONES USE THE SPLIT DOCK.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(6.dp))

                ConfigSlider(
                    label = "CARD RADIUS",
                    value = state.geometry.cardRadiusDp,
                    range = 0f..40f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setCardRadius,
                )
                ConfigSlider(
                    label = "GRID GAP",
                    value = state.geometry.gridGapDp,
                    range = 0f..28f,
                    format = { "${it.roundToInt()} DP" },
                    onCommit = viewModel::setGridGap,
                )
                ConfigSlider(
                    label = "BLUR STRENGTH",
                    value = state.geometry.glassBlur,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassBlur,
                )
                ConfigSlider(
                    label = "GLASS TINT",
                    value = state.geometry.glassTint,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassTint,
                )
                ConfigSlider(
                    label = "GLASS OPACITY",
                    value = state.geometry.glassOpacity,
                    range = 0.4f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setGlassOpacity,
                )
                Spacer(Modifier.height(10.dp))
                FieldLabel("MAIN CARD")
                Text(
                    text = "THE MAIN CARD IS THE LARGE GLASS WINDOW AROUND EACH SCREEN. " +
                        "LOWER OPACITY TO SEE THE WALLPAPER THROUGH IT. " +
                        "BLUR APPLIES IN QUALITY AND IDGAF. PERFORMANCE KEEPS THE WALLPAPER SHARP.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                ConfigSlider(
                    label = "MAIN CARD OPACITY",
                    value = state.geometry.mainCardOpacity,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setMainCardOpacity,
                )
                ConfigSlider(
                    label = "MAIN CARD BLUR",
                    value = state.geometry.mainCardBlur,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setMainCardBlur,
                )
                ConfigSlider(
                    label = "BORDER WIDTH",
                    value = state.geometry.borderWidthDp,
                    range = 0f..3f,
                    format = { "${(it * 10).roundToInt() / 10f} DP" },
                    onCommit = viewModel::setBorderWidth,
                )
                ConfigSlider(
                    label = "SHADOW DEPTH",
                    value = state.geometry.shadowScale,
                    range = 0f..2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setShadowScale,
                )
            }
            }

            ConfigSection(
                id = "home_pages",
                title = "HOME PAGES",
                subtitle = "Scroll direction and page rules.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                FieldLabel("SCROLL DIRECTION")
                ChipRow {
                    HomeOrientations.ALL.forEach { mode ->
                        PillChip(
                            label = HomeOrientations.label(mode),
                            selected = HomeOrientations.clean(state.homeOrientation) == mode,
                        ) { viewModel.setHomeOrientation(mode) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "HORIZONTAL SWIPES LEFT AND RIGHT. VERTICAL SWIPES UP AND DOWN. " +
                        "ADD, DELETE, REORDER AND OPEN PAGES FROM THE PAGE BAR ON HOME. " +
                        "EACH PAGE KEEPS ITS OWN APPS, FOLDER CARDS AND WIDGETS.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "key_mapping",
                title = "KEY MAPPING",
                subtitle = "Controller and key buttons.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                Text(
                    text = "TAP AN ACTION, THEN PRESS A CONTROLLER BUTTON OR KEY. " +
                        "IF THE KEY IS ALREADY USED, THE TWO ACTIONS SWAP KEYS. TOUCH ALWAYS WORKS.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                ControlActions.ALL.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navFocus(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = "Map ${ControlActions.label(action)}") {
                                keyCapture = action
                            }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ControlActions.label(action),
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = ControlActions.hint(action),
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                lineHeight = 11.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = state.keyMappings.actionLabel(action),
                                color = palette.accentAmber,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                keyNote?.let { note ->
                    Text(
                        text = note,
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillButton(
                        label = "RESET TO DEFAULTS",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                    ) {
                        viewModel.resetKeyMappings()
                        keyNote = "KEY MAPPING RESET TO DEFAULTS"
                    }
                }
            }
            }

            ConfigSection(
                id = "game_intro",
                title = "GAME INTRO",
                subtitle = "Startup animation, color, speed and video.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            val gameIntro = state.gameIntro
            ConfigCard {
                CleanToggle(
                    title = "STARTUP ANIMATION",
                    description = "Play a short intro with the app logo each time GAME mode opens.",
                    checked = gameIntro.enabled,
                    onChange = viewModel::setIntroEnabled,
                )
                Spacer(Modifier.height(8.dp))
                GameIntroPreview(
                    intro = gameIntro,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                )
                Spacer(Modifier.height(12.dp))

                FieldLabel("EFFECT")
                ChipRow {
                    GameIntroEffects.ALL.forEach { effect ->
                        PillChip(
                            label = GameIntroEffects.label(effect),
                            selected = GameIntroEffects.clean(gameIntro.effect) == effect,
                        ) { viewModel.setIntroEffect(effect) }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("COLOR // ${ThemeProfiles.hex(gameIntro.color)}")
                ChipRow {
                    GameIntroColors.ALL.forEach { color ->
                        IntroColorSwatch(
                            color = color,
                            selected = ThemeProfiles.hex(color) == ThemeProfiles.hex(gameIntro.color),
                        ) { viewModel.setIntroColor(color) }
                    }
                }
                ConfigSlider(
                    label = "SPEED",
                    value = gameIntro.speed,
                    range = 0.5f..2f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setIntroSpeed,
                )
                ConfigSlider(
                    label = "ANGLE",
                    value = gameIntro.angleDeg,
                    range = 0f..360f,
                    format = { "${it.roundToInt()} DEG" },
                    onCommit = viewModel::setIntroAngle,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "SPEED AND ANGLE CHANGE THE BUILT-IN LOGO ANIMATION. " +
                        "COLOR TINTS ITS PATTERN AND BORDER. ANY KEY OR TAP SKIPS THE INTRO.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                FieldLabel("CUSTOM VIDEO // 4 SEC MAX")
                Text(
                    text = if (gameIntro.videoPath != null) {
                        "CUSTOM VIDEO SET. IT REPLACES THE BUILT-IN ANIMATION EACH TIME GAME MODE OPENS."
                    } else {
                        "NO VIDEO. THE BUILT-IN LOGO ANIMATION PLAYS. A CUSTOM VIDEO REPLACES IT."
                    },
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillButton(
                        label = if (gameIntro.videoPath == null) "PICK VIDEO" else "CHANGE VIDEO",
                        bg = palette.accentCoral,
                        fg = palette.bg,
                        onClick = onPickIntroVideo,
                    )
                    if (gameIntro.videoPath != null) {
                        PillButton(
                            label = "REMOVE VIDEO",
                            bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = palette.textOnDark,
                            onClick = viewModel::removeIntroVideo,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "PICK A VIDEO UP TO 4 SECONDS. THE LAUNCHER KEEPS A COPY ON THIS PHONE. " +
                        "THE INTRO SETTINGS GO IN THE BACKUP. THE VIDEO STAYS ON THIS PHONE.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "glass_icons",
                title = "GLASS ICONS",
                subtitle = "Glass tile icons, layer, color and per-app override.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            val glassPerformance = LocalLynEffects.current.performance

            ConfigCard {
                CleanToggle(
                    title = "GLASS ICONS",
                    description = "Optional. Put app icons on a frosted glass tile. Off by default.",
                    checked = state.design.glassIcons,
                    onChange = viewModel::setGlassIcons,
                )
                Spacer(Modifier.height(8.dp))

                FieldLabel("LAYER")
                ChipRow {
                    GlassIconLayers.ALL.forEach { layer ->
                        PillChip(
                            label = GlassIconLayers.label(layer),
                            selected = state.design.glassIconLayer == layer,
                        ) { viewModel.setGlassIconLayer(layer) }
                    }
                }
                Spacer(Modifier.height(12.dp))

                FieldLabel("COLOR")
                ChipRow {
                    GlassIconColors.ALL.forEach { color ->
                        PillChip(
                            label = GlassIconColors.label(color),
                            selected = state.design.glassIconColor == color,
                        ) { viewModel.setGlassIconColor(color) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "MONO USES THE MONOCHROME LAYER OF THE APP ICON, THEN THE FOREGROUND LAYER. " +
                        "FOREGROUND USES THE FOREGROUND LAYER. " +
                        "APPS WITHOUT ADAPTIVE ICONS SHOW THEIR ORIGINAL ICON INSIDE THE GLASS TILE. " +
                        "MONO USES ONE COLOR: THE THEME TINT, OR THE THEME TEXT COLOR FOR ORIGINAL.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                if (glassPerformance) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "PERFORMANCE MODE USES A FLAT GLASS TILE. FROST AND SHINE COME BACK WHEN CLEAR.",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                    )
                }

                if (apps.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FieldLabel("PER-APP OVERRIDE // TAP TO CHANGE")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        apps.forEach { app ->
                            val key = app.packageName + "/" + app.activityName
                            val mode = GlassIconOverrides.clean(state.design.glassIconOverrides[key])
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val icon = rememberAppIcon(app)
                                val iconShape = rememberIconShape()
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(iconShape)
                                        .background(palette.surfacePrimary.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (icon != null) {
                                        Image(
                                            bitmap = icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            color = palette.textOnLight,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                                Text(
                                    text = app.label,
                                    color = palette.textOnDark,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                PillChip(label = GlassIconOverrides.label(mode), selected = mode != GlassIconOverrides.DEFAULT) {
                                    viewModel.setGlassIconOverride(key, GlassIconOverrides.next(mode))
                                }
                            }
                        }
                    }
                }
            }
            }

            ConfigSection(
                id = "wallpaper",
                title = "WALLPAPER",
                subtitle = "Style, strength and custom image.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                FieldLabel("STYLE")
                ChipRow {
                    WallpaperStyles.ALL.forEach { style ->
                        PillChip(label = style.uppercase(), selected = state.design.wallpaperStyle == style) {
                            viewModel.setWallpaperStyle(style)
                        }
                    }
                }
                ConfigSlider(
                    label = "STRENGTH",
                    value = state.design.wallpaperStrength,
                    range = 0.15f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setWallpaperStrength,
                )
                if (state.design.wallpaperStyle == WallpaperStyles.CUSTOM) {
                    Text(
                        text = if (state.wallpaperPath != null) {
                            "CUSTOM IMAGE SET. THE LAUNCHER KEEPS A COPY."
                        } else {
                            "NO CUSTOM IMAGE YET. PICK ONE BELOW."
                        },
                        color = palette.surfaceSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                PillButton(
                    label = "PICK WALLPAPER IMAGE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    onClick = onPickWallpaper,
                )
            }
            }

            ConfigSection(
                id = "app_index",
                title = "APP INDEX",
                subtitle = "Layout and app icons in APPS.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                FieldLabel("LAYOUT")
                ChipRow {
                    AppIndexLayouts.ALL.forEach { layout ->
                        PillChip(
                            label = AppIndexLayouts.label(layout),
                            selected = state.design.appIndexLayout == layout,
                        ) { viewModel.setAppIndexLayout(layout) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "GRID: EVEN SQUARES WITH DRAG TO REORDER. " +
                        "WATERFALL: STAGGERED TILES OF DIFFERENT HEIGHTS. " +
                        "CAROUSEL: ONE LARGE CARD AT A TIME, LIKE A GAME CONSOLE.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navFocus(RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.setAppIndexShowIcons(!state.design.appIndexShowIcons) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SHOW APP ICONS",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "When off, app tiles use their titles only, with a color fill from the theme.",
                            color = palette.surfaceSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Switch(
                        checked = state.design.appIndexShowIcons,
                        onCheckedChange = viewModel::setAppIndexShowIcons,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.accentCoral,
                            checkedTrackColor = palette.accentCoral.copy(alpha = 0.4f),
                            uncheckedThumbColor = palette.surfaceSecondary,
                            uncheckedTrackColor = palette.surfaceSecondary.copy(alpha = 0.25f),
                        ),
                    )
                }
                if (performanceNow) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "PERFORMANCE MODE USES TITLES ONLY. YOUR ICON CHOICE COMES BACK WHEN CLEAR.",
                        color = palette.accentCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            }

            ConfigSection(
                id = "cleaner",
                title = "CLEANER SCREEN",
                subtitle = "Hide titles, labels and help bars.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                Text(
                    text = "HIDE PARTS OF THE INTERFACE. ERROR AND PERMISSION MESSAGES STAY VISIBLE.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(6.dp))
                CleanToggle(
                    title = "HIDE SCREEN TITLES",
                    description = "Hide the main header of each tab.",
                    checked = state.design.hideTitles,
                    onChange = viewModel::setHideTitles,
                )
                CleanToggle(
                    title = "HIDE SUBTITLES",
                    description = "Hide the second line under each header.",
                    checked = state.design.hideSubtitles,
                    onChange = viewModel::setHideSubtitles,
                )
                CleanToggle(
                    title = "HIDE CONTROLLER HELP BAR",
                    description = "Hide the gamepad prompt bar and the tap or drag hint lines.",
                    checked = state.design.hideControllerHelp,
                    onChange = viewModel::setHideControllerHelp,
                )
                CleanToggle(
                    title = "HIDE STATUS LABELS",
                    description = "Hide small labels and chips such as LOCAL TIME, PLAYING, ARTIFACT_04 and app counts.",
                    checked = state.design.hideStatusLabels,
                    onChange = viewModel::setHideStatusLabels,
                )
                CleanToggle(
                    title = "HIDE APP NAMES",
                    description = "Hide app labels under icons and in lists. Title tiles keep their text.",
                    checked = state.design.hideAppNames,
                    onChange = viewModel::setHideAppNames,
                )
            }
            }

            ConfigSection(
                id = "prompts",
                title = "CONTROLLER PROMPTS",
                subtitle = "Prompt family, style and preview.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ControllerPromptsSection(state = state, viewModel = viewModel)
            }

            ConfigSection(
                id = "artifact",
                title = "ARTIFACT IMAGE",
                subtitle = "Default hero image.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigRow(
                title = "DEFAULT HERO IMAGE",
                description = "Pick a default image for HERO cards without their own image. Tap a HERO card on HOME to pick its own image. The launcher saves a copy.",
                actionLabel = "PICK",
                radiusDp = geometry.cardRadiusDp,
                onClick = onPickArt,
            )

            if (state.artPath != null) {
                ConfigRow(
                    title = "REMOVE ART",
                    description = "Clear the picked image and show the placeholder again.",
                    actionLabel = "REMOVE",
                    radiusDp = geometry.cardRadiusDp,
                    onClick = viewModel::onRemoveArt,
                )
            }
            }

            ConfigSection(
                id = "media_wave",
                title = "MEDIA WAVE",
                subtitle = "Sound wave background in the MEDIA panel.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {
            ConfigCard {
                MediaWaveControls(state = state, viewModel = viewModel)
            }
            }

            ConfigSection(
                id = "sound",
                title = "SOUND // FEEDBACK",
                subtitle = "Tap volume and haptics.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                ConfigSlider(
                    label = "VOLUME",
                    value = state.soundVolume,
                    range = 0f..1f,
                    format = { "${(it * 100).roundToInt()}%" },
                    onCommit = viewModel::setVolume,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navFocus(RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.setHaptics(!state.hapticsEnabled) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HAPTICS",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Short tick on dock, folder, media and game taps.",
                            color = palette.surfaceSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Switch(
                        checked = state.hapticsEnabled,
                        onCheckedChange = viewModel::setHaptics,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.accentCoral,
                            checkedTrackColor = palette.accentCoral.copy(alpha = 0.4f),
                            uncheckedThumbColor = palette.surfaceSecondary,
                            uncheckedTrackColor = palette.surfaceSecondary.copy(alpha = 0.25f),
                        ),
                    )
                }
            }
            }

            ConfigSection(
                id = "packs",
                title = "PACKS // SAFE MODE",
                subtitle = "Active pack files, import, reset and last message.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                FieldLabel("ACTIVE PACK FILES")
                state.packFiles.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = "${file.source} · ${file.sizeBytes} B · #${file.fingerprint}",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (file.source == "IMPORTED") {
                            PillButton(
                                label = "REMOVE",
                                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                                fg = palette.accentRose,
                            ) { viewModel.removePack(file.name) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "PACKS ARE DATA ONLY. NO CODE RUNS. EVERY VALUE IS CLAMPED. " +
                        "FINGERPRINT = SHA-256, FIRST 8 HEX DIGITS.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }

            ConfigRow(
                title = "PACK IMPORT",
                description = "Load launcher_theme, launcher_layout and sound JSON files, or a zip of them.",
                actionLabel = "IMPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportPack,
            )

            ConfigRow(
                title = "RESET TO DEFAULTS",
                description = "Remove imported packs, folder edits, wallpaper, design changes, intro video and sound settings. Art stays.",
                actionLabel = "RESET",
                radiusDp = geometry.cardRadiusDp,
                onClick = { confirmReset = true },
            )

            ConfigCard {
                FieldLabel("LAST MESSAGE")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.message ?: "Bad pack values fall back to the defaults. Packs never run code.",
                    color = palette.surfaceSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            }

            ConfigSection(
                id = "backup",
                title = "BACKUP",
                subtitle = "Export and import a backup file.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigRow(
                title = "EXPORT BACKUP",
                description = "Saves packs, folders, design, intro settings and sound settings to one JSON file. Art images and the intro video stay on this phone.",
                actionLabel = "EXPORT",
                radiusDp = geometry.cardRadiusDp,
                onClick = onExportBackup,
            )

            ConfigRow(
                title = "IMPORT BACKUP",
                description = "Restores a Lyn backup file. Bad files are rejected before any change.",
                actionLabel = "LOAD",
                radiusDp = geometry.cardRadiusDp,
                onClick = onImportBackup,
            )
            }

            ConfigSection(
                id = "folders",
                title = "FOLDERS",
                subtitle = "Home folders and apps.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                FieldLabel("HOME FOLDERS // ${state.folders.size} OF 8")
                state.folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.title,
                                color = palette.textOnDark,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "${folder.packages.size.toString().padStart(2, '0')} APPS · ${folder.accentKey.uppercase()}",
                                color = palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                            )
                        }
                        PillButton(
                            label = "EDIT",
                            bg = palette.accentCoral,
                            fg = palette.bg,
                        ) {
                            folderDraft = FolderDraft(folder.id, folder.title, folder.accentKey, folder.packages, false)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (state.folders.size < 8) {
                    PillButton(
                        label = "+ ADD FOLDER",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.textOnDark,
                    ) { folderDraft = newFolderDraft(state.folders) }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = "Folder edits save to launcher_layout_user.json and beat the pack layout. " +
                        "Dock pins still come from the pack.",
                    color = palette.surfaceSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
            }

            ConfigSection(
                id = "hidden",
                title = "HIDDEN APPS // ${hiddenApps.size}",
                subtitle = "Hidden apps list.",
                expanded = expandedSection,
                onToggle = toggleSection,
                query = sectionQuery,
            ) {

            ConfigCard {
                if (hiddenApps.isEmpty()) {
                    Text(
                        text = "NO HIDDEN APPS. LONG PRESS AN APP ICON TO HIDE, RENAME OR PIN IT.",
                        color = palette.surfaceSecondary,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )
                } else {
                    hiddenApps.forEach { (key, override) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = override.label ?: override.name ?: key.substringBefore('/'),
                                    color = palette.textOnDark,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = key,
                                    color = palette.surfaceSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            PillButton(
                                label = "UNHIDE",
                                bg = palette.accentCoral,
                                fg = palette.bg,
                            ) {
                                viewModel.setAppHidden(
                                    packageName = AppOverrides.keyPackage(key),
                                    activityName = AppOverrides.keyActivity(key),
                                    displayName = override.name ?: override.label ?: "",
                                    hidden = false,
                                )
                            }
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(4.dp))
        }

        folderDraft?.let { draft ->
            FolderEditorDialog(
                draft = draft,
                installedApps = apps,
                canDelete = !draft.isNew && state.folders.size > 1,
                onDismiss = { folderDraft = null },
                onSave = { folder ->
                    val list = if (draft.isNew) {
                        state.folders + folder
                    } else {
                        state.folders.map { if (it.id == folder.id) folder else it }
                    }
                    viewModel.saveFolders(list)
                    folderDraft = null
                },
                onDelete = {
                    viewModel.saveFolders(state.folders.filter { it.id != draft.id })
                    folderDraft = null
                },
            )
        }

        keyCapture?.let { action ->
            KeyCaptureDialog(
                action = action,
                currentLabel = state.keyMappings.actionLabel(action),
                onDismiss = { keyCapture = null },
                onCapture = { keyCode ->
                    keyNote = viewModel.setKeyMapping(action, keyCode)
                    keyCapture = null
                },
            )
        }

        if (confirmReset) {
            ConfirmDialog(
                title = "RESET TO DEFAULTS?",
                body = "Imported packs, folder edits, wallpaper, design changes and sound settings go back to the defaults. This cannot be undone.",
                confirmLabel = "RESET",
                onDismiss = { confirmReset = false },
                onConfirm = {
                    confirmReset = false
                    viewModel.resetToDefaults()
                },
            )
        }
    }
}

@Composable
private fun CleanToggle(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.accentCoral,
                checkedTrackColor = palette.accentCoral.copy(alpha = 0.4f),
                uncheckedThumbColor = palette.surfaceSecondary,
                uncheckedTrackColor = palette.surfaceSecondary.copy(alpha = 0.25f),
            ),
        )
    }
}

// ---- palette editor ----

@Composable
private fun PaletteEditor(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val wallpaperColors = LocalLynWallpaperColors.current
    val theme = state.customThemes.firstOrNull { it.id == state.design.preset }
    var activeRole by remember { mutableStateOf(ThemeColorRole.PRIMARY) }
    val presets = remember { listOf(LynPalettes.PACK to "PACK") + LynPalettes.PRESETS.map { it.id to it.label } }

    FieldLabel("PALETTE")
    ChipRow {
        presets.forEach { (id, label) ->
            PillChip(label = label, selected = state.design.preset == id) { viewModel.setPreset(id) }
        }
        state.customThemes.forEach { custom ->
            PillChip(label = custom.name, selected = state.design.preset == custom.id) {
                viewModel.setPreset(custom.id)
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (theme != null) {
            "CUSTOM PALETTE. EDITS APPLY LIVE AND SAVE."
        } else {
            "TAP EDIT COPY OR DUPLICATE TO CUSTOMIZE THIS PALETTE."
        },
        color = palette.surfaceSecondary,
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
                text = "NO WALLPAPER COLORS YET. PICK A WALLPAPER OR USE A COMBO.",
                color = palette.surfaceSecondary,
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

@Composable
private fun PalettePreview(palette: LynPalette, modifier: Modifier = Modifier) {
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
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceContrast)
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
                    color = palette.surfaceSecondary,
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
private fun RoleColorValue(label: String, color: Color, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier) {
        Text(
            text = label,
            color = palette.surfaceSecondary,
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
private fun IntroColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(34.dp)
            .navFocus(shape)
            .clip(shape)
            .background(color)
            .then(if (selected) Modifier.border(2.dp, palette.textOnDark, shape) else Modifier)
            .semantics {
                contentDescription = "Intro color"
                this.selected = selected
            }
            .clickable(onClickLabel = "Use intro color") { onClick() },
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
private fun ColorSwatch(color: Color, label: String, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .navFocus(CircleShape)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = label }
            .clickable(onClickLabel = label) { onClick() },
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
private fun ComboChip(combo: ThemeCombo, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = combo.label }
            .clickable(onClickLabel = combo.label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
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

// ---- effects ----

@Composable
private fun EffectsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val effects = LocalLynEffects.current
    val chosenLabel = EffectPresets.label(state.design.effectPreset)
    var confirmForce by remember { mutableStateOf(false) }

    ConfigCard {
        FieldLabel("PRESET")
        ChipRow {
            EffectPresets.ALL.forEach { id ->
                PillChip(
                    label = EffectPresets.label(id),
                    selected = state.design.effectPreset == id,
                ) { viewModel.setEffectPreset(id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        EffectsPreview(effects = effects)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "PERFORMANCE: SOLID TINTED GLASS, NO BLUR, SHINE OR SENSORS, SHORT FADES. " +
                "QUALITY: ONE CACHED BLURRED WALLPAPER FOR ALL PANELS AND SOFT SHADOWS. " +
                "IDGAF: LIVE GLASS, REFRACTION, GYRO SHINE, PARALLAX, ALBUM COLOR GLOW AND WAVE MOTION.",
            color = palette.surfaceSecondary,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        if (effects.forcedReason != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "AUTO: PERFORMANCE (${effects.forcedReason}). YOUR CHOICE COMES BACK WHEN CLEAR.",
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
            if (state.design.effectPreset != EffectPresets.PERFORMANCE) {
                Spacer(Modifier.height(8.dp))
                PillButton(
                    label = "FORCE $chosenLabel",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                ) { confirmForce = true }
            }
        }
        if (effects.forceOverride) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (effects.autoReason != null) {
                    "FORCE ON: $chosenLabel IGNORES ${effects.autoReason}."
                } else {
                    "FORCE ON: $chosenLabel RUNS EVEN WITH BATTERY SAVER OR DEVICE HEAT."
                },
                color = palette.accentCoral,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(8.dp))
            PillButton(
                label = "STOP FORCING",
                bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                fg = palette.textOnDark,
            ) { viewModel.setEffectForce(false) }
        }
        if (!effects.visible) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "EFFECTS AND SENSORS PAUSE WHILE THE LAUNCHER IS NOT VISIBLE.",
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
            )
        }
    }

    if (confirmForce) {
        val reason = effects.autoReason ?: "SYSTEM LIMIT"
        ConfirmDialog(
            title = "FORCE EFFECTS?",
            body = "THE SYSTEM REPORTS $reason. PERFORMANCE MODE IS ON TO KEEP THE DEVICE COOL " +
                "AND SAVE BATTERY. IF YOU FORCE $chosenLabel, THE LAUNCHER IGNORES $reason. " +
                "THE DEVICE CAN GET HOTTER OR THE BATTERY CAN DRAIN FASTER.",
            confirmLabel = "FORCE $chosenLabel",
            onDismiss = { confirmForce = false },
            onConfirm = {
                confirmForce = false
                viewModel.setEffectForce(true)
            },
        )
    }
}

/** Live sample of the active preset: glass panel, wallpaper blobs, shine/glow and motion. */
@Composable
private fun EffectsPreview(
    effects: LynEffects,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    val pulse: State<Float> = rememberEffectPulse(effects.richAnimations)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.bg,
                        palette.accentCoral.copy(alpha = 0.46f),
                        palette.accentAmber.copy(alpha = 0.30f),
                        palette.bg,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val wave = if (effects.richAnimations) sin(pulse.value * 2f * PI.toFloat()) else 0f
            val radius = size.minDimension * 0.42f
            val blobAlpha = if (effects.quality) 0.30f else 0.44f
            drawCircle(
                color = palette.accentCoral.copy(alpha = blobAlpha),
                radius = radius,
                center = Offset(size.width * 0.18f, size.height * 0.34f),
            )
            drawCircle(
                color = palette.accentAmber.copy(alpha = 0.36f),
                radius = radius * 0.85f,
                center = Offset(size.width * 0.80f, size.height * 0.56f + wave * 6f),
            )
            drawCircle(
                color = palette.accentRose.copy(alpha = 0.28f),
                radius = radius * 0.75f,
                center = Offset(size.width * 0.55f, size.height * 0.95f - wave * 4f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .height(46.dp)
                .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 10.dp, blur = false),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = EffectPresets.label(effects.effective),
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
        if (effects.richAnimations) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        rotationZ = 20f
                        translationX = (pulse.value - 0.5f) * 260.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun rememberEffectPulse(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "effectPulse")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "effectPulseValue",
    )
}

// ---- controller prompts ----

@Composable
private fun ControllerPromptsSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val prompts = LocalControllerPrompts.current
    val previewFamily = prompts.previewFamily
    val connected = prompts.connectedName ?: "NONE"

    ConfigCard {
        FieldLabel("PROMPT FAMILY")
        ChipRow {
            ControllerPromptFamilies.ALL.forEach { family ->
                PillChip(
                    label = ControllerPromptFamilies.label(family),
                    selected = state.design.promptFamily == family,
                ) { viewModel.setPromptFamily(family) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT STYLE")
        ChipRow {
            ControllerPromptStyles.ALL.forEach { style ->
                PillChip(
                    label = ControllerPromptStyles.label(style),
                    selected = state.design.promptStyle == style,
                ) { viewModel.setPromptStyle(style) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FieldLabel("LIVE STATE")
        Text(
            text = "LAST INPUT: ${ControllerPromptInput.label(prompts.lastInput)} · " +
                "PROMPTS: ${ControllerPromptFamilies.label(prompts.resolvedFamily)} · " +
                "${ControllerPromptStyles.label(prompts.style)}\n" +
                "CONNECTED PAD: $connected",
            color = palette.surfaceSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        FieldLabel("PROMPT PREVIEW")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = controllerPromptHints(previewFamily),
                family = previewFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        FieldLabel("LIVE HINTS")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bg)
                .padding(vertical = 10.dp),
        ) {
            PromptHintBar(
                hints = promptHints(prompts),
                family = prompts.resolvedFamily,
                style = prompts.style,
                modifier = Modifier.fillMaxWidth(),
                background = false,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "HINTS SWITCH BETWEEN TOUCH AND CONTROLLER BY LAST INPUT. " +
                "AUTO MATCHES THE CONNECTED PAD. GLYPHS RECOLOR WITH THE THEME. " +
                "SOURCE PACK: DEFAULT, LIGHT, RETRO, ALT, ALT 2, STYLIZED.",
            color = palette.surfaceSecondary,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

// ---- dialogs ----

private data class FolderDraft(
    val id: String,
    val title: String,
    val accent: String,
    val packages: List<String>,
    val isNew: Boolean,
)

private fun newFolderDraft(existing: List<FolderSpec>): FolderDraft {
    var n = System.currentTimeMillis() % 2_176_782_336L
    var id: String
    do {
        id = "folder_" + n.toString(36)
        n += 1
    } while (existing.any { it.id == id })
    return FolderDraft(id = id, title = "", accent = "coral", packages = emptyList(), isNew = true)
}

@Composable
private fun FolderEditorDialog(
    draft: FolderDraft,
    installedApps: List<AppEntry>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (FolderSpec) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val iconShape = rememberIconShape()
    var title by remember(draft.id) { mutableStateOf(draft.title) }
    var accent by remember(draft.id) { mutableStateOf(draft.accent) }
    var selected by remember(draft.id) { mutableStateOf(draft.packages.toSet()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = if (draft.isNew) "NEW FOLDER" else "EDIT FOLDER",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel("TITLE")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "FOLDER NAME",
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { raw ->
                        title = raw.filter { !it.isISOControl() }.take(20)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Folder title" },
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("ACCENT")
            ChipRow {
                listOf("coral", "amber", "rose").forEach { key ->
                    PillChip(label = key.uppercase(), selected = accent == key) { accent = key }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("APPS // ${selected.size} OF 12")
            if (installedApps.isEmpty()) {
                Text(
                    text = "NO INSTALLED APPS FOUND",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    installedApps.forEach { app ->
                        val checked = app.packageName in selected
                        val icon = rememberAppIcon(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navFocus(RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { this.selected = checked }
                                .clickable(onClickLabel = if (checked) "Remove ${app.label}" else "Add ${app.label}") {
                                    selected = when {
                                        checked -> selected - app.packageName
                                        selected.size >= 12 -> selected
                                        else -> selected + app.packageName
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(iconShape)
                                    .background(palette.surfacePrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = palette.textOnLight,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                color = if (checked) palette.textOnDark else palette.surfaceSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (checked) "OK" else "ADD",
                                color = if (checked) palette.accentAmber else palette.surfaceSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canDelete) {
                    PillButton(
                        label = "DELETE",
                        bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = palette.accentRose,
                        onClick = onDelete,
                    )
                }
                Spacer(Modifier.weight(1f))
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = "SAVE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                    enabled = selected.isNotEmpty(),
                ) {
                    val cleanTitle = title.trim().uppercase().take(20).ifBlank {
                        draft.id.removePrefix("folder_").replace('_', ' ').uppercase().take(20)
                    }
                    onSave(
                        FolderSpec(
                            id = draft.id,
                            title = cleanTitle.ifBlank { "FOLDER" },
                            accentKey = accent,
                            packages = installedApps
                                .filter { it.packageName in selected }
                                .map { it.packageName }
                                .distinct()
                                .take(12),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
                PillButton(
                    label = confirmLabel,
                    bg = palette.accentRose,
                    fg = palette.bg,
                    onClick = onConfirm,
                )
            }
        }
    }
}

/** Waits for one controller button or key, assigns it, or cancels. */
@Composable
private fun KeyCaptureDialog(
    action: String,
    currentLabel: String,
    onDismiss: () -> Unit,
    onCapture: (Int) -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val focusRequester = remember { FocusRequester() }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    if (native.repeatCount > 0) return@onPreviewKeyEvent true
                    val code = native.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_ESCAPE) {
                        onDismiss()
                        return@onPreviewKeyEvent true
                    }
                    if (ControlActions.isAssignable(code)) {
                        onCapture(code)
                        return@onPreviewKeyEvent true
                    }
                    note = "KEY NOT ALLOWED. PRESS A CONTROLLER BUTTON OR ANOTHER KEY."
                    true
                }
                .focusable()
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(18.dp),
        ) {
            Text(
                text = "KEY MAPPING",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PRESS A BUTTON FOR ${ControlActions.label(action)}",
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CURRENT KEY: $currentLabel",
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
            )
            note?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = palette.accentRose,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.25f),
                    fg = palette.textOnDark,
                    onClick = onDismiss,
                )
            }
        }
    }
}

// ---- building blocks ----

/** Search index for the CONFIG sections: id to title and keywords. */
private val ConfigSectionSearch: List<Pair<String, String>> = listOf(
    "effects" to "EFFECTS // PRESET performance quality idgaf force battery blur animation",
    "system" to "SYSTEM LINKS default launcher home app notification access media session permission",
    "palette" to "PALETTE & THEME colors custom themes edit copy duplicate reset saturation tone mode wallpaper suggested combos",
    "glass_layout" to "ICON SHAPE & GLASS tablet dock rail split card radius grid gap blur strength tint opacity main card border width shadow depth",
    "home_pages" to "HOME PAGES scroll direction horizontal vertical swipe page bar",
    "key_mapping" to "KEY MAPPING controller buttons reset defaults bind swap",
    "game_intro" to "GAME INTRO startup animation effect color speed angle custom video",
    "glass_icons" to "GLASS ICONS layer color per app override mono foreground",
    "wallpaper" to "WALLPAPER style strength pick image",
    "app_index" to "APP INDEX apps layout grid waterfall carousel show icons",
    "cleaner" to "CLEANER SCREEN hide titles subtitles controller help bar status labels app names",
    "prompts" to "CONTROLLER PROMPTS family style live state preview hints gamepad",
    "artifact" to "ARTIFACT IMAGE default hero image remove art",
    "media_wave" to "MEDIA WAVE sound background animation style color speed height album",
    "sound" to "SOUND // FEEDBACK tap volume haptics vibrate",
    "packs" to "PACKS // SAFE MODE active pack files import reset defaults last message status",
    "backup" to "BACKUP export import save load restore",
    "folders" to "FOLDERS home add edit apps",
    "hidden" to "HIDDEN APPS unhide show",
)

private fun configSectionMatches(id: String, needle: String): Boolean {
    if (needle.isBlank()) return false
    val text = ConfigSectionSearch.firstOrNull { it.first == id }?.second ?: id
    val query = needle.trim().lowercase()
    // Each word must match, so "wave height" and "height wave" both find the wave section.
    return query.split(' ').filter { it.isNotBlank() }.all { word -> text.contains(word) }
}

private fun configQueryHasMatch(query: String): Boolean =
    ConfigSectionSearch.any { configSectionMatches(it.first, query) }

/** One collapsible CONFIG section. Only the open section shows its content. */
@Composable
private fun ConfigSection(
    id: String,
    title: String,
    subtitle: String,
    expanded: String?,
    onToggle: (String) -> Unit,
    query: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val needle = query.trim().lowercase()
    val searching = needle.isNotEmpty()
    if (searching && !configSectionMatches(id, needle)) return
    val open = if (searching) true else expanded == id
    val palette = LocalLynPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClickLabel = if (open) "Hide $title" else "Show $title") { onToggle(id) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                if (!open) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = palette.surfaceSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (open) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f),
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (open) "HIDE" else "OPEN",
                    color = if (open) palette.bg else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
            }
        }
        if (open) {
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun ConfigCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(18.dp),
        content = content,
    )
}

@Composable
private fun FieldLabel(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .clickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    bg: Color,
    fg: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.2f))
            .clickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) fg else fg.copy(alpha = 0.4f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
        Text(
            text = format(local),
            color = palette.accentAmber,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
        )
    }
    Slider(
        value = local,
        onValueChange = { local = it.coerceIn(range.start, range.endInclusive) },
        onValueChangeFinished = { onCommit(local) },
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = palette.accentCoral,
            activeTrackColor = palette.accentCoral,
            inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(12.dp))
            .semantics { contentDescription = label },
    )
}

@Composable
private fun ConfigRow(
    title: String,
    description: String,
    actionLabel: String,
    radiusDp: Float,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radiusDp.dp))
            .navFocus(RoundedCornerShape(radiusDp.dp))
            .clickable(onClickLabel = title) { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                color = palette.surfaceSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentCoral)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Opens a system settings page. Falls back to the top-level settings page. */
private fun openSystemSettings(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
