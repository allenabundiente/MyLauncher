package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Shared settings controls for the Cyber Glass, desktop and widget settings. Every surface uses
 * the same card, labels, notes, chips, toggles and sliders, so they look and behave the same.
 */

/** Glass card around one settings group. */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(palette.surfaceContrast, RoundedCornerShape(radius))
            .padding(16.dp),
        content = content,
    )
}

/** Title at the top of a settings card or group. */
@Composable
fun SettingsSectionTitle(text: String, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.accentAmber,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
        modifier = modifier.padding(top = 2.dp, bottom = 4.dp),
    )
}

/** Label for a field that has no chip row or slider of its own. */
@Composable
fun SettingsFieldLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.textOnDark,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 0.7.sp,
        modifier = modifier.padding(top = 2.dp, bottom = 2.dp),
    )
}

/** Small helper text under a control. Never used for errors. */
@Composable
fun SettingsNote(text: String, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.mutedText,
        fontFamily = FontFamily.Monospace,
        fontSize = 8.sp,
        lineHeight = 12.sp,
        modifier = modifier,
    )
}

/** One pill chip for a choice. Selected chips show the accent fill and a bright edge. */
@Composable
fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    swatch: Color? = null,
    description: String = label,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .heightIn(min = 34.dp)
            .navFocus(shape)
            .clip(shape)
            .background(if (selected) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.20f))
            .then(if (selected) Modifier.border(1.dp, palette.accentAmber, shape) else Modifier)
            .semantics {
                contentDescription = description
                this.selected = selected
            }
            .navClickable(onClickLabel = description) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(swatch),
            )
        }
        Text(
            text = label,
            color = if (selected) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

/** One pill chip for an action, such as CLOSE, RESET or SAVE. */
@Composable
fun SettingsActionChip(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    description: String = label,
    onClick: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .heightIn(min = 34.dp)
            .navFocus(shape)
            .clip(shape)
            .background(if (primary) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.20f))
            .then(if (primary) Modifier.border(1.dp, palette.accentAmber, shape) else Modifier)
            .semantics { contentDescription = description }
            .navClickable(onClickLabel = description) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) palette.bg else palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

/** Label plus a scrollable row of chips. The row never clips its chips on a narrow screen. */
@Composable
fun SettingsChipRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    chips: @Composable RowScope.() -> Unit,
) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp,
            )
            if (value != null) {
                Text(
                    text = value,
                    color = palette.accentAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = chips,
        )
    }
}

/** Scrollable row of chips from label and selected pairs, with no label of its own. */
@Composable
fun SettingsChipOptions(
    options: List<Pair<String, Boolean>>,
    modifier: Modifier = Modifier,
    onPick: (Int) -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (label, chosen) ->
            SettingsChoiceChip(label = label, selected = chosen) { onPick(index) }
        }
    }
}

/** Toggle with one chip for on and one chip for off. Labels can name the two states. */
@Composable
fun SettingsToggleRow(
    label: String,
    on: Boolean,
    modifier: Modifier = Modifier,
    onLabel: String = "ON",
    offLabel: String = "OFF",
    onChange: (Boolean) -> Unit,
) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsChoiceChip(label = onLabel, selected = on, description = "$label: $onLabel") { onChange(true) }
            SettingsChoiceChip(label = offLabel, selected = !on, description = "$label: $offLabel") { onChange(false) }
        }
    }
}

/**
 * Slider with its label and current value above the track. Touch drags commit on release, and
 * controller or key steps commit at once. Live rows call [onValueChange] on every move, so a
 * preview can follow the drag.
 */
@Composable
fun SettingsSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalLynPalette.current
    var local by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.7.sp,
            )
            Text(
                text = format(local),
                color = palette.accentAmber,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
            )
        }
        Slider(
            value = local.coerceIn(range.start, range.endInclusive),
            onValueChange = { next ->
                val clamped = next.coerceIn(range.start, range.endInclusive)
                local = clamped
                if (live) onValueChange(clamped)
            },
            onValueChangeFinished = { if (!live) onValueChange(local) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentCoral,
                activeTrackColor = palette.accentCoral,
                inactiveTrackColor = palette.surfaceSecondary.copy(alpha = 0.35f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(12.dp))
                .navSlider(local, range) { next ->
                    local = next
                    onValueChange(next)
                }
                .semantics { contentDescription = label },
        )
    }
}
