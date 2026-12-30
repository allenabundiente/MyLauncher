package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.lynlauncher.plugin.BentoCard
import com.example.lynlauncher.plugin.BentoCardTypes
import com.example.lynlauncher.plugin.CardLooks
import com.example.lynlauncher.plugin.DesktopPanels
import com.example.lynlauncher.plugin.DesktopWindow
import com.example.lynlauncher.plugin.DesktopWindows
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.plugin.ThemeProfiles
import com.example.lynlauncher.plugin.WidgetTints
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Per-widget appearance editor. Base card opacity, hologram tint, border on/off, border opacity
 * and corner radius are saved for this card only. The preview updates live while the controls
 * move. The tint colors only the base card: content and borders keep their own colors.
 */
@Composable
fun WidgetLookDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onSave: (borderEnabled: Boolean, borderOpacity: Float, cornerRadiusDp: Float?, backgroundOpacity: Float, tint: String) -> Unit,
    backgroundOpacity: Float = 1f,
    tint: String = WidgetTints.NONE,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val dialogRadius = geometry.cardRadiusDp.dp
    var cardOpacity by remember(card.id) { mutableFloatStateOf(backgroundOpacity.coerceIn(0f, 1f)) }
    var tintId by remember(card.id) { mutableStateOf(WidgetTints.clean(tint)) }
    var borderOn by remember(card.id) { mutableStateOf(card.borderEnabled) }
    var borderOpacity by remember(card.id) { mutableFloatStateOf(card.borderOpacity) }
    var useCustomRadius by remember(card.id) { mutableStateOf(card.cornerRadiusDp != null) }
    var radius by remember(card.id) { mutableFloatStateOf(card.cornerRadiusDp ?: geometry.cardRadiusDp) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(dialogRadius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WIDGET LOOK · ${BentoCardTypes.label(card.type)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = onDismiss)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {

            // Live preview: same fill, tint, border and radius the grid uses.
            val previewShape = RoundedCornerShape(radius.coerceIn(0f, 40f).dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.accentCoral.copy(alpha = 0.35f), palette.accentAmber.copy(alpha = 0.25f)),
                        ),
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glass(
                            fill = bentoCardFill(card),
                            shape = previewShape,
                            elevation = 8.dp,
                            blur = false,
                            showBorder = borderOn,
                            borderOpacity = borderOpacity,
                            opacityScale = cardOpacity,
                            holoTint = widgetTintColor(tintId, palette),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PREVIEW",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                        val borderLabel = if (borderOn) {
                            "BORDER ${(borderOpacity * 100).toInt()}%"
                        } else {
                            "BORDER OFF"
                        }
                        val tintLabel = if (tintId == WidgetTints.NONE) "" else " · ${WidgetTints.label(tintId)} TINT"
                        Text(
                            text = "CARD ${(cardOpacity * 100).toInt()}%$tintLabel · " +
                                "$borderLabel · RADIUS ${radius.toInt()} DP",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            val activeLook = CardLooks.match(cardOpacity, tintId)
            SettingsChipRow(
                label = "CARD LOOK",
                value = activeLook?.label ?: "CUSTOM",
            ) {
                CardLooks.ALL.forEach { preset ->
                    SettingsChoiceChip(
                        label = preset.label,
                        selected = activeLook?.id == preset.id,
                        swatch = if (preset.tint == WidgetTints.NONE) null else widgetTintColor(preset.tint, palette),
                        description = "Card look ${preset.label}",
                    ) {
                        cardOpacity = preset.opacity
                        tintId = preset.tint
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            SettingsSliderRow(
                label = "CARD OPACITY",
                value = cardOpacity,
                range = 0f..1f,
                format = { "${(it * 100).toInt()}%" },
                live = true,
            ) { cardOpacity = it }
            Spacer(Modifier.height(8.dp))

            LookTintRow(
                selectedId = tintId,
                onPick = { picked ->
                    tintId = picked
                    // A tint needs a visible base card: raise opacity from 0 when a tint is picked.
                    if (picked != WidgetTints.NONE && cardOpacity < 0.05f) cardOpacity = 1f
                },
            )
            if (WidgetTints.isCustom(tintId)) {
                val channels = WidgetTints.customChannels(tintId) ?: Triple(57, 230, 255)
                val red = channels.first
                val green = channels.second
                val blue = channels.third
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT RED",
                    value = red.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(it.toInt(), green, blue) }
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT GREEN",
                    value = green.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(red, it.toInt(), blue) }
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT BLUE",
                    value = blue.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(red, green, it.toInt()) }
            }
            Spacer(Modifier.height(8.dp))

            SettingsToggleRow(
                label = "BORDER",
                on = borderOn,
            ) { borderOn = it }
            Spacer(Modifier.height(10.dp))

            if (borderOn) {
                SettingsSliderRow(
                    label = "BORDER OPACITY",
                    value = borderOpacity,
                    range = 0.05f..1f,
                    format = { "${(it * 100).toInt()}%" },
                    live = true,
                ) { borderOpacity = it }
                Spacer(Modifier.height(6.dp))
            }

            SettingsToggleRow(
                label = "CUSTOM CORNER RADIUS",
                on = useCustomRadius,
                offLabel = "DEFAULT ${geometry.cardRadiusDp.toInt()} DP",
            ) { useCustomRadius = it }
            Spacer(Modifier.height(8.dp))
            if (useCustomRadius) {
                SettingsSliderRow(
                    label = "CORNER RADIUS",
                    value = radius,
                    range = 0f..40f,
                    format = { "${it.toInt()} DP" },
                    live = true,
                ) { radius = it }
                Spacer(Modifier.height(6.dp))
            }
            SettingsNote("SAVED FOR THIS WIDGET ONLY. TINT COLORS THE BASE CARD ONLY: CONTENT AND BORDERS KEEP THEIR COLORS.")
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onDismiss)
                DialogChip("SAVE", palette.accentCoral, palette.bg) {
                    onSave(
                        borderOn,
                        borderOpacity,
                        if (useCustomRadius) radius else null,
                        cardOpacity.coerceIn(0f, 1f),
                        WidgetTints.clean(tintId),
                    )
                }
            }
        }
    }
}

/**
 * Desktop window appearance editor. Uses the same card look presets, opacity, tint, border and
 * corner radius as the widget look dialog. The look is saved for this window panel only.
 */
@Composable
fun WindowLookDialog(
    window: DesktopWindow,
    onDismiss: () -> Unit,
    onSave: (borderEnabled: Boolean, borderOpacity: Float, cornerRadiusDp: Float?, backgroundOpacity: Float, tint: String) -> Unit,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val dialogRadius = geometry.cardRadiusDp.dp
    val key = window.panel
    var cardOpacity by remember(key) { mutableFloatStateOf(window.backgroundOpacity.coerceIn(0f, 1f)) }
    var tintId by remember(key) { mutableStateOf(WidgetTints.clean(window.tint)) }
    var borderOn by remember(key) { mutableStateOf(window.borderEnabled) }
    var borderOpacity by remember(key) { mutableFloatStateOf(window.borderOpacity) }
    var useCustomRadius by remember(key) { mutableStateOf(window.cornerRadiusDp != null) }
    var radius by remember(key) { mutableFloatStateOf(window.cornerRadiusDp ?: DesktopWindows.DEFAULT_RADIUS_DP) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .controllerDialog(onDismiss)
                .glass(palette.surfaceContrast, RoundedCornerShape(dialogRadius), blur = false)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WINDOW LOOK · ${DesktopPanels.label(key)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = onDismiss)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {

            // Live preview: same fill, tint, border and radius the window frame uses.
            val previewShape = RoundedCornerShape(radius.coerceIn(0f, 40f).dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.accentCoral.copy(alpha = 0.35f), palette.accentAmber.copy(alpha = 0.25f)),
                        ),
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glass(
                            fill = palette.surfaceContrast,
                            shape = previewShape,
                            elevation = 8.dp,
                            blur = false,
                            showBorder = borderOn,
                            borderOpacity = borderOpacity,
                            opacityScale = cardOpacity,
                            holoTint = widgetTintColor(tintId, palette),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PREVIEW",
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                        val borderLabel = if (borderOn) {
                            "BORDER ${(borderOpacity * 100).toInt()}%"
                        } else {
                            "BORDER OFF"
                        }
                        val tintLabel = if (tintId == WidgetTints.NONE) "" else " · ${WidgetTints.label(tintId)} TINT"
                        Text(
                            text = "CARD ${(cardOpacity * 100).toInt()}%$tintLabel · " +
                                "$borderLabel · RADIUS ${radius.toInt()} DP",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            val activeLook = CardLooks.match(cardOpacity, tintId)
            SettingsChipRow(
                label = "CARD LOOK",
                value = activeLook?.label ?: "CUSTOM",
            ) {
                CardLooks.ALL.forEach { preset ->
                    SettingsChoiceChip(
                        label = preset.label,
                        selected = activeLook?.id == preset.id,
                        swatch = if (preset.tint == WidgetTints.NONE) null else widgetTintColor(preset.tint, palette),
                        description = "Card look ${preset.label}",
                    ) {
                        cardOpacity = preset.opacity
                        tintId = preset.tint
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            SettingsSliderRow(
                label = "CARD OPACITY",
                value = cardOpacity,
                range = 0f..1f,
                format = { "${(it * 100).toInt()}%" },
                live = true,
            ) { cardOpacity = it }
            Spacer(Modifier.height(8.dp))

            LookTintRow(
                selectedId = tintId,
                onPick = { picked ->
                    tintId = picked
                    // A tint needs a visible base card: raise opacity from 0 when a tint is picked.
                    if (picked != WidgetTints.NONE && cardOpacity < 0.05f) cardOpacity = 1f
                },
            )
            if (WidgetTints.isCustom(tintId)) {
                val channels = WidgetTints.customChannels(tintId) ?: Triple(57, 230, 255)
                val red = channels.first
                val green = channels.second
                val blue = channels.third
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT RED",
                    value = red.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(it.toInt(), green, blue) }
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT GREEN",
                    value = green.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(red, it.toInt(), blue) }
                Spacer(Modifier.height(6.dp))
                SettingsSliderRow(
                    label = "TINT BLUE",
                    value = blue.toFloat(),
                    range = 0f..255f,
                    format = { it.toInt().toString() },
                    live = true,
                ) { tintId = WidgetTints.customFromChannels(red, green, it.toInt()) }
            }
            Spacer(Modifier.height(8.dp))

            SettingsToggleRow(
                label = "BORDER",
                on = borderOn,
            ) { borderOn = it }
            Spacer(Modifier.height(10.dp))

            if (borderOn) {
                SettingsSliderRow(
                    label = "BORDER OPACITY",
                    value = borderOpacity,
                    range = 0.05f..1f,
                    format = { "${(it * 100).toInt()}%" },
                    live = true,
                ) { borderOpacity = it }
                Spacer(Modifier.height(6.dp))
            }

            SettingsToggleRow(
                label = "CUSTOM CORNER RADIUS",
                on = useCustomRadius,
                offLabel = "DEFAULT ${DesktopWindows.DEFAULT_RADIUS_DP.toInt()} DP",
            ) { useCustomRadius = it }
            Spacer(Modifier.height(8.dp))
            if (useCustomRadius) {
                SettingsSliderRow(
                    label = "CORNER RADIUS",
                    value = radius,
                    range = 0f..40f,
                    format = { "${it.toInt()} DP" },
                    live = true,
                ) { radius = it }
                Spacer(Modifier.height(6.dp))
            }
            SettingsNote("SAVED FOR THIS WINDOW ONLY. TINT COLORS THE BASE CARD ONLY: CONTENT AND BORDERS KEEP THEIR COLORS.")
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onDismiss)
                DialogChip("SAVE", palette.accentCoral, palette.bg) {
                    onSave(
                        borderOn,
                        borderOpacity,
                        if (useCustomRadius) radius else null,
                        cardOpacity.coerceIn(0f, 1f),
                        WidgetTints.clean(tintId),
                    )
                }
            }
        }
    }
}

/** Full card options menu, reached from edit mode OPTIONS and the controller context button. */
@Composable
fun CardOptionsDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onLook: () -> Unit,
    onStyle: (() -> Unit)?,
    onCyberStyle: (() -> Unit)? = null,
    onNote: (() -> Unit)?,
    onControls: (() -> Unit)?,
    onEnterEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CARD · ${BentoCardTypes.label(card.type)}",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                )
                CloseChip(onClick = onDismiss)
            }
            Spacer(Modifier.height(8.dp))
            CardOptionRow("WIDGET LOOK", "Card opacity, tint, border and corner radius", palette.accentAmber) {
                onDismiss()
                onLook()
            }
            if (onCyberStyle != null) {
                CardOptionRow("CYBER STYLE", "Accent, corner, border, blur and opacity for this widget", palette.accentCoral) {
                    onDismiss()
                    onCyberStyle()
                }
            }
            if (onStyle != null) {
                CardOptionRow("STYLE", "Change the style of this widget", palette.accentCoral) {
                    onDismiss()
                    onStyle()
                }
            }
            if (onNote != null) {
                CardOptionRow("EDIT NOTE", "Text, header, formatting and checklist", palette.accentRose) {
                    onDismiss()
                    onNote()
                }
            }
            if (onControls != null) {
                CardOptionRow("EDIT TILES", "Choose and reorder the control tiles", palette.accentCoral) {
                    onDismiss()
                    onControls()
                }
            }
            CardOptionRow("EDIT LAYOUT", "Select this card, then move and resize it", palette.accentAmber) {
                onDismiss()
                onEnterEdit()
            }
            CardOptionRow("REMOVE CARD", "Delete it from this page", palette.accentRose) {
                onDismiss()
                onRemove()
            }
        }
    }
}

@Composable
private fun CardOptionRow(title: String, subtitle: String, accent: Color, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navClickable(onClickLabel = title) { onClick() }
            .padding(horizontal = 6.dp, vertical = 10.dp),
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
            )
            Text(
                text = subtitle,
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
            )
        }
        Text(">", color = accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
internal fun CloseChip(onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(palette.surfaceSecondary.copy(alpha = 0.22f))
            .semantics { contentDescription = "Close" }
            .navClickable(onClickLabel = "Close") { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "CLOSE",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
internal fun DialogChip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .semantics { contentDescription = label }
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

@Composable
private fun LookTintRow(selectedId: String, onPick: (String) -> Unit) {
    val palette = LocalLynPalette.current
    val current = WidgetTints.clean(selectedId)
    val customOn = WidgetTints.isCustom(current)
    SettingsChipRow(
        label = "HOLOGRAM TINT",
        value = if (customOn) {
            "CUSTOM ${WidgetTints.customHex(current).orEmpty()}"
        } else {
            WidgetTints.label(current)
        },
    ) {
        WidgetTints.ALL.forEach { id ->
            SettingsChoiceChip(
                label = WidgetTints.label(id),
                selected = current == id,
                swatch = widgetTintColor(id, palette),
                description = "Tint ${WidgetTints.label(id)}",
            ) { onPick(id) }
        }
        SettingsChoiceChip(
            label = "CUSTOM",
            selected = customOn,
            swatch = if (customOn) widgetTintColor(current, palette) else palette.accentCoral,
            description = "Tint CUSTOM",
        ) {
            onPick(if (customOn) current else WidgetTints.custom(ThemeProfiles.hex(palette.accentCoral)))
        }
    }
}
