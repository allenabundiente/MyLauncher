package com.example.lynlauncher.ui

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
import androidx.compose.foundation.layout.width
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
import com.example.lynlauncher.plugin.NoteDoc
import com.example.lynlauncher.plugin.NoteDocs
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Per-widget appearance editor. Border on/off, border opacity and corner radius are saved
 * for this card only. The preview updates live while the sliders move.
 */
@Composable
fun WidgetLookDialog(
    card: BentoCard,
    onDismiss: () -> Unit,
    onSave: (borderEnabled: Boolean, borderOpacity: Float, cornerRadiusDp: Float?) -> Unit,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val dialogRadius = geometry.cardRadiusDp.dp
    var borderOn by remember(card.id) { mutableStateOf(card.borderEnabled) }
    var borderOpacity by remember(card.id) { mutableFloatStateOf(card.borderOpacity) }
    var useCustomRadius by remember(card.id) { mutableStateOf(card.cornerRadiusDp != null) }
    var radius by remember(card.id) { mutableFloatStateOf(card.cornerRadiusDp ?: geometry.cardRadiusDp) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
            Spacer(Modifier.height(12.dp))

            // Live preview: same fill, border and radius the grid uses.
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
                        Text(
                            text = if (borderOn) "BORDER ${(borderOpacity * 100).toInt()}% · RADIUS ${radius.toInt()} DP" else "BORDER OFF · RADIUS ${radius.toInt()} DP",
                            color = palette.mutedText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            LookToggleRow(
                title = "BORDER",
                value = if (borderOn) "ON" else "OFF",
                active = borderOn,
            ) { borderOn = !borderOn }
            Spacer(Modifier.height(10.dp))

            if (borderOn) {
                LookSlider(
                    label = "BORDER OPACITY",
                    valueText = "${(borderOpacity * 100).toInt()}%",
                    value = borderOpacity,
                    range = 0.05f..1f,
                    onChange = { borderOpacity = it },
                )
                Spacer(Modifier.height(6.dp))
            }

            LookToggleRow(
                title = "CUSTOM CORNER RADIUS",
                value = if (useCustomRadius) "ON" else "DEFAULT ${geometry.cardRadiusDp.toInt()} DP",
                active = useCustomRadius,
            ) { useCustomRadius = !useCustomRadius }
            Spacer(Modifier.height(8.dp))
            if (useCustomRadius) {
                LookSlider(
                    label = "CORNER RADIUS",
                    valueText = "${radius.toInt()} DP",
                    value = radius,
                    range = 0f..40f,
                    onChange = { radius = it },
                )
                Spacer(Modifier.height(6.dp))
            }
            Text(
                text = "SAVED FOR THIS WIDGET ONLY. OTHER WIDGETS KEEP THEIR OWN LOOK.",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                DialogChip("CANCEL", palette.surfaceSecondary.copy(alpha = 0.25f), palette.textOnDark, onDismiss)
                DialogChip("SAVE", palette.accentCoral, palette.bg) {
                    onSave(borderOn, borderOpacity, if (useCustomRadius) radius else null)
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
            CardOptionRow("WIDGET LOOK", "Border, border opacity and corner radius", palette.accentAmber) {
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
private fun LookToggleRow(title: String, value: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalLynPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navFocus(RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .navClickable(onClickLabel = title) { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.9.sp,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (active) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.25f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = value,
                color = if (active) palette.bg else palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun LookSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
            Text(
                text = valueText,
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
            )
        }
        androidx.compose.material3.Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { onChange(it.coerceIn(range.start, range.endInclusive)) },
            valueRange = range,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = palette.accentCoral,
                activeTrackColor = palette.accentCoral,
                inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(12.dp))
                .navSlider(value.coerceIn(range.start, range.endInclusive), range, onChange)
                .semantics { contentDescription = label },
        )
    }
}

