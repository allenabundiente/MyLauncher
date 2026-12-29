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

// ---- dialogs ----

/**
 * CONFIG > WEB APPS. Adds a typed website app, adds pinned browser shortcuts as apps,
 * and lists and removes the saved web apps. Every value goes through [WebApps] checks.
 */
@Composable
internal fun WebAppsSection(
    editRequestId: String? = null,
    editRequestTick: Int = 0,
    onEditRequestDone: () -> Unit = {},
) {
    val palette = LocalLynPalette.current
    val context = LocalContext.current
    var webApps by remember { mutableStateOf(WebApps.list(context)) }
    var name by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf("") }
    var editLink by remember { mutableStateOf("") }
    var editBrowser by remember { mutableStateOf("") }
    var editMessage by remember { mutableStateOf<String?>(null) }
    var editHasIcon by remember { mutableStateOf(false) }
    var browsers by remember { mutableStateOf(emptyList<BrowserChoice>()) }
    var pickingIconId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val shortcuts = remember { runCatching { WebApps.pinnedShortcuts(context) }.getOrDefault(emptyList()) }
    // EDIT from the app long-press menu: load the saved web app into the edit card, or report it is gone.
    LaunchedEffect(editRequestTick, editRequestId) {
        val targetId = editRequestId ?: return@LaunchedEffect
        webApps = WebApps.list(context)
        val web = WebApps.find(context, targetId)
        if (web == null) {
            editMessage = null
            message = "WEB APP NOT FOUND. IT MAY HAVE BEEN REMOVED."
        } else {
            editingId = web.id
            editName = web.label
            editLink = web.url
            editBrowser = web.linkBrowser
            editMessage = null
            editHasIcon = WebApps.iconFile(context, web.id) != null
            message = null
            browsers = runCatching { WebApps.browsers(context) }.getOrDefault(emptyList())
        }
        onEditRequestDone()
    }
    // Images are copied into app storage with ArtStorage, so no storage or network permission is needed.
    val pickWebIcon = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pickingIconId
        pickingIconId = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        scope.launch {
            val saved = withContext(Dispatchers.IO) { WebApps.setIcon(appContext, target, uri) }
            webApps = WebApps.list(context)
            val editing = webApps.firstOrNull { it.id == target }
            if (editingId == target) {
                editHasIcon = editing != null && WebApps.iconFile(appContext, target) != null
                editMessage = if (saved) {
                    "WEB APP ICON SAVED: ${editing?.label.orEmpty()}"
                } else {
                    "IMAGE NOT SAVED: PICK AN IMAGE UNDER 8 MB"
                }
            }
            if (saved) message = "WEB APP ICON SAVED: ${editing?.label.orEmpty()}"
        }
    }

    ConfigCard {
        FieldLabel("WEB APPS // ${webApps.size} OF ${WebApps.MAX_APPS}")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Add a website as an app, like YouTube from Brave. It opens in your default browser, " +
                "or in the browser you pick for that link. " +
                "Tap Edit to change a web app name, link, icon or browser. " +
                "With LYN as the default Home app, Add to Home screen in Brave asks you to add it here. " +
                "Web apps show in Apps, folders, Home shortcuts, GAME, search and the Home card widget.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        if (webApps.isEmpty()) {
            Text(
                text = "NO WEB APPS YET.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
            )
        } else {
            webApps.forEach { web ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = web.label,
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (web.isShortcut) {
                                "BROWSER SHORTCUT · ${web.browserPackage}"
                            } else if (web.linkBrowser.isNotEmpty()) {
                                "${web.url} · ${WebApps.browserLabel(context, web.linkBrowser)}"
                            } else {
                                web.url
                            },
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PillButton(
                        label = "EDIT",
                        bg = palette.accentAmber.copy(alpha = 0.8f),
                        fg = palette.bg,
                    ) {
                        editingId = web.id
                        editName = web.label
                        editLink = web.url
                        editBrowser = web.linkBrowser
                        editMessage = null
                        editHasIcon = WebApps.iconFile(context, web.id) != null
                        message = null
                        browsers = runCatching { WebApps.browsers(context) }.getOrDefault(emptyList())
                    }
                    PillButton(
                        label = "REMOVE",
                        bg = palette.accentRose.copy(alpha = 0.8f),
                        fg = palette.bg,
                    ) {
                        WebApps.remove(context, web.id)
                        if (editingId == web.id) {
                            editingId = null
                            editMessage = null
                        }
                        webApps = WebApps.list(context)
                        message = "WEB APP REMOVED"
                    }
                }
            }
        }
        webApps.firstOrNull { it.id == editingId }?.let { editing ->
            Spacer(Modifier.height(12.dp))
            val preview = rememberAppIcon(WebApps.toAppEntry(editing))
            val previewShape = rememberIconShape()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(previewShape)
                        .background(palette.surfacePrimary.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = "Web app icon preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = editing.label.take(1).uppercase(),
                            color = palette.textOnLight,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
                Column {
                    FieldLabel("EDIT WEB APP")
                    Text(
                        text = "ICON PREVIEW",
                        color = palette.mutedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            WebAppField(
                value = editName,
                placeholder = "APP NAME, LIKE YOUTUBE",
                description = "Web app name",
                onValueChange = { raw -> editName = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_LABEL) },
            )
            if (editing.isShortcut) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Browser shortcut: you can change the name. The link comes from the browser.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            } else {
                Spacer(Modifier.height(6.dp))
                WebAppField(
                    value = editLink,
                    placeholder = "LINK, LIKE youtube.com",
                    description = "Web app link",
                    onValueChange = { raw -> editLink = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_URL) },
                )
                Spacer(Modifier.height(8.dp))
                FieldLabel("APP ICON")
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(
                        label = "PICK IMAGE",
                        bg = palette.accentCoral,
                        fg = palette.bg,
                    ) {
                        pickingIconId = editing.id
                        editMessage = null
                        message = null
                        pickWebIcon.launch(arrayOf("image/*"))
                    }
                    PillButton(
                        label = "REMOVE IMAGE",
                        bg = if (editHasIcon) palette.accentRose.copy(alpha = 0.8f) else palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = if (editHasIcon) palette.bg else palette.textOnDark,
                    ) {
                        if (!editHasIcon) {
                            editMessage = "NO CUSTOM ICON TO REMOVE"
                        } else {
                            val removed = WebApps.removeIcon(context, editing.id)
                            webApps = WebApps.list(context)
                            editHasIcon = false
                            editMessage = if (removed) {
                                "WEB APP ICON REMOVED: ${editing.label} SHOWS ITS LETTER TILE"
                            } else {
                                "ICON COULD NOT BE REMOVED"
                            }
                            if (removed) message = "WEB APP ICON REMOVED: ${editing.label}"
                        }
                    }
                    if (editHasIcon) {
                        Text(
                            text = "CUSTOM ICON SET",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick an image for this web app icon. It is copied into app storage, " +
                        "cropped to a center square and shrunk. Remove image deletes it and shows the letter tile again.",
                    color = palette.mutedText,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(8.dp))
                FieldLabel("OPEN LINK WITH")
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val defaultSelected = editBrowser.isEmpty()
                    PillButton(
                        label = "DEFAULT BROWSER",
                        bg = if (defaultSelected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f),
                        fg = if (defaultSelected) palette.bg else palette.textOnDark,
                    ) { editBrowser = "" }
                    browsers.forEach { browser ->
                        val selected = editBrowser == browser.packageName
                        PillButton(
                            label = browser.label.uppercase(),
                            bg = if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f),
                            fg = if (selected) palette.bg else palette.textOnDark,
                        ) { editBrowser = browser.packageName }
                    }
                }
                if (editBrowser.isNotEmpty() && browsers.none { it.packageName == editBrowser }) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "This browser is not in the list. Pick an installed browser or Default browser.",
                        color = palette.accentAmber,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                PillButton(
                    label = "CANCEL",
                    bg = palette.surfaceSecondary.copy(alpha = 0.3f),
                    fg = palette.textOnDark,
                ) {
                    editingId = null
                    editMessage = null
                }
                PillButton(
                    label = "SAVE",
                    bg = palette.accentCoral,
                    fg = palette.bg,
                ) {
                    val updated = WebApps.update(context, editing.id, editName, editLink, editBrowser)
                    if (updated == null) {
                        editMessage = "ENTER A NAME AND A VALID HTTP OR HTTPS LINK. CHOOSE AN INSTALLED BROWSER OR DEFAULT BROWSER."
                    } else {
                        webApps = WebApps.list(context)
                        editingId = null
                        editMessage = null
                        message = "WEB APP SAVED: ${updated.label}"
                    }
                }
            }
            editMessage?.let { text ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        FieldLabel("+ ADD WEB APP")
        Spacer(Modifier.height(6.dp))
        WebAppField(
            value = name,
            placeholder = "APP NAME, LIKE YOUTUBE",
            description = "Web app name",
            onValueChange = { raw -> name = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_LABEL) },
        )
        Spacer(Modifier.height(6.dp))
        WebAppField(
            value = link,
            placeholder = "LINK, LIKE youtube.com",
            description = "Web app link",
            onValueChange = { raw -> link = raw.filterNot { it.isISOControl() }.take(WebApps.MAX_URL) },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            PillButton(
                label = "SAVE",
                bg = palette.accentCoral,
                fg = palette.bg,
            ) {
                val added = WebApps.add(context, name, link)
                if (added == null) {
                    message = "ENTER A NAME AND A VALID HTTP OR HTTPS LINK. MAX ${WebApps.MAX_APPS} WEB APPS."
                } else {
                    name = ""
                    link = ""
                    webApps = WebApps.list(context)
                    message = "WEB APP ADDED: ${added.label}"
                }
            }
        }
        message?.let { text ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 13.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        FieldLabel("INSTALLED BROWSER SHORTCUTS // ${shortcuts.size}")
        Spacer(Modifier.height(4.dp))
        if (shortcuts.isEmpty()) {
            Text(
                text = "No browser shortcuts found. Set LYN as the default Home, then use Add to Home screen " +
                    "in your browser. You can also type a link above.",
                color = palette.mutedText,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        } else {
            shortcuts.forEach { info ->
                val pkg = info.getPackage()
                val shortcutId = info.id
                val label = WebApps.shortcutLabel(info)
                val added = webApps.any { it.browserPackage == pkg && it.shortcutId == shortcutId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$pkg · BROWSER SHORTCUT",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (added) {
                        Text(
                            text = "ADDED",
                            color = palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                    } else {
                        PillButton(
                            label = "ADD",
                            bg = palette.accentCoral,
                            fg = palette.bg,
                        ) {
                            val web = WebApps.addShortcut(context, info)
                            if (web == null) {
                                message = "COULD NOT ADD THIS SHORTCUT."
                            } else {
                                webApps = WebApps.list(context)
                                message = "WEB APP ADDED: ${web.label}"
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WebAppField(
    value: String,
    placeholder: String,
    description: String,
    onValueChange: (String) -> Unit,
) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(palette.surfaceSecondary.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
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
                .semantics { contentDescription = description },
        )
    }
}

internal data class FolderDraft(
    val id: String,
    val title: String,
    val accent: String,
    val packages: List<String>,
    val isNew: Boolean,
)

internal fun newFolderDraft(existing: List<FolderSpec>): FolderDraft {
    var n = System.currentTimeMillis() % 2_176_782_336L
    var id: String
    do {
        id = "folder_" + n.toString(36)
        n += 1
    } while (existing.any { it.id == id })
    return FolderDraft(id = id, title = "", accent = "coral", packages = emptyList(), isNew = true)
}

@Composable
internal fun FolderEditorDialog(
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
                        color = palette.mutedText,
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
                    color = palette.mutedText,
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
                                .navClickable(onClickLabel = if (checked) "Remove ${app.label}" else "Add ${app.label}") {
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
                                    .background(palette.surfaceSecondary.copy(alpha = 0.16f)),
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
                                        color = palette.textOnDark,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                color = if (checked) palette.textOnDark else palette.mutedText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (checked) "OK" else "ADD",
                                color = if (checked) palette.accentAmber else palette.mutedText,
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

