package com.example.lynlauncher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.data.AppEntry
import com.example.lynlauncher.data.AppShortcut
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/** Opens the Android app settings page for [app]. Falls back to the top settings page. */
internal fun openAppInfo(context: Context, app: AppEntry) {
    val details = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${app.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(details) }.isSuccess) return
    runCatching {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * Long-press menu for an app icon.
 * Actions: open the app, run one of its Android app shortcuts, open Android app info, edit a web
 * app, rename the icon, pin it as a HOME card, or hide it. Renaming runs in the same dialog.
 * Pinning reports back when the HOME grid is full.
 */
@Composable
fun AppActionDialog(
    app: AppEntry,
    shortcuts: List<AppShortcut> = emptyList(),
    onShortcut: (AppShortcut) -> Unit = {},
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenInfo: () -> Unit,
    onRename: (String?) -> Unit,
    onHide: () -> Unit,
    onPin: () -> Boolean,
    onFavorite: (() -> Unit)? = null,
    /** Opens CONFIG > WEB APPS ready to edit this web app. Shown only for web apps. */
    onEditWebApp: (() -> Unit)? = null,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    val icon = rememberAppIcon(app)
    val iconShape = rememberIconShape()
    var renaming by remember(app.packageName, app.activityName) { mutableStateOf(false) }
    var draft by remember(app.packageName, app.activityName) { mutableStateOf(app.label) }
    var error by remember(app.packageName, app.activityName) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(radius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(iconShape)
                        .background(palette.surfacePrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = app.label,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(iconShape),
                        )
                    } else {
                        Text(
                            text = app.label.take(1).uppercase(),
                            color = palette.textOnLight,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        color = palette.textOnDark,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            app.webUrl != null -> app.webUrl
                            app.isWebApp -> "WEB APP · BROWSER SHORTCUT"
                            else -> app.packageName
                        },
                        color = palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .navFocus(CircleShape)
                        .clip(CircleShape)
                        .background(palette.surfaceSecondary.copy(alpha = 0.22f))
                        .semantics { contentDescription = "Close" }
                        .navClickable(onClickLabel = "Close") { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyph(tint = palette.textOnDark, iconSize = 13.dp)
                }
            }
            Spacer(Modifier.height(10.dp))

            if (!renaming) {
                ActionRow("OPEN APP", "Launch this app", palette.accentCoral) { onOpen() }
                shortcuts.forEach { shortcut ->
                    ActionRow(
                        title = shortcut.label.uppercase(),
                        subtitle = "App shortcut",
                        accent = palette.accentAmber,
                    ) { onShortcut(shortcut) }
                }
                if (app.isWebApp && onEditWebApp != null) {
                    ActionRow("EDIT WEB APP", "Change its name, link, icon or browser in CONFIG", palette.accentCoral) {
                        onEditWebApp()
                    }
                }
                if (!app.isWebApp) {
                    ActionRow("APP INFO", "Open Android app settings", palette.accentAmber) { onOpenInfo() }
                }
                ActionRow("RENAME", "Set a short label for this icon", palette.accentRose) {
                    renaming = true
                    error = null
                }
                ActionRow("PIN TO HOME", "Add an app shortcut card to the HOME grid", palette.accentCoral) {
                    val ok = onPin()
                    if (!ok) error = "COULD NOT PIN. THE HOME GRID HAS NO FREE SPACE."
                }
                if (onFavorite != null) {
                    ActionRow(
                        if (app.favorite) "REMOVE FAVORITE" else "ADD FAVORITE",
                        "Mark this app as a favorite in GAME mode",
                        palette.accentAmber,
                    ) { onFavorite() }
                }
                ActionRow("HIDE APP", "Hide it from APPS, folders, GAME and HOME shortcuts", palette.accentRose) {
                    onHide()
                }
                error?.let { message ->
                    Text(
                        text = message,
                        color = palette.accentRose,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    )
                }
            } else {
                Text(
                    text = "NEW LABEL",
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceSecondary.copy(alpha = 0.18f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = "APP NAME",
                            color = palette.surfaceSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { raw -> draft = raw.filterNot { it.isISOControl() }.take(24) },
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
                            .semantics { contentDescription = "App label" },
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "LEAVE EMPTY AND SAVE TO RESET THE NAME.",
                    color = palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    ActionChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark) {
                        draft = app.label
                        renaming = false
                    }
                    ActionChip("SAVE", palette.accentCoral, palette.bg) {
                        val clean = draft.filterNot { it.isISOControl() }.trim()
                        onRename(clean.ifEmpty { null })
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navClickable(onClickLabel = title) { onClick() }
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accent),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                color = palette.surfaceSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = ">",
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ActionChip(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .navClickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1,
        )
    }
}
