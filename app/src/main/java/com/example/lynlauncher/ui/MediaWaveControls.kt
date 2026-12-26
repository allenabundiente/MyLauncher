package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.MediaWaves
import com.example.lynlauncher.theme.LocalLynPalette
import kotlin.math.roundToInt

/**
 * Controls for the MEDIA tab sound wave background.
 * Shared by the CONFIG section and the wave popup in the MEDIA panel.
 */
@Composable
fun MediaWaveControls(
    controls: LauncherControls,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLynPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navFocus(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable { viewModel.setMediaWaveEnabled(!controls.mediaWaveEnabled) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SOUND WAVE BACKGROUND",
                    color = palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Wave lines that move with the music in the MEDIA panel. " +
                        "They follow play state and track data. No audio is recorded.",
                    color = palette.surfaceSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
            LynToggleSwitch(checked = controls.mediaWaveEnabled, onCheckedChange = viewModel::setMediaWaveEnabled)
        }
        if (controls.mediaWaveEnabled) {
            Spacer(Modifier.height(8.dp))
            WaveFieldLabel("STYLE")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaWaves.STYLES.forEach { style ->
                    WaveChip(
                        label = MediaWaves.styleLabel(style),
                        selected = controls.mediaWaveStyle == style,
                    ) { viewModel.setMediaWaveStyle(style) }
                }
            }
            Spacer(Modifier.height(10.dp))
            WaveFieldLabel("COLOR")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaWaves.COLORS.forEach { color ->
                    WaveChip(
                        label = MediaWaves.colorLabel(color),
                        selected = controls.mediaWaveColor == color,
                    ) { viewModel.setMediaWaveColor(color) }
                }
            }
            WaveSlider(
                label = "SPEED",
                value = controls.mediaWaveSpeed,
                range = 0.3f..2.5f,
                format = { "${(it * 100).roundToInt()}%" },
                onCommit = viewModel::setMediaWaveSpeed,
            )
            WaveSlider(
                label = "HEIGHT",
                value = controls.mediaWaveHeight,
                range = 0.15f..1f,
                format = { "${(it * 100).roundToInt()}%" },
                onCommit = viewModel::setMediaWaveHeight,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ALBUM COLOR USES THE COVER ART COLOR AND FALLS BACK TO THE THEME COLOR. " +
                    "THE WAVE GETS WIDER AND FASTER WHILE A TRACK PLAYS.",
                color = palette.surfaceSecondary,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun WaveFieldLabel(text: String) {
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
private fun WaveChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
            .navClickable(onClickLabel = label) { onClick() }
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
private fun WaveSlider(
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
            .navSlider(local, range) { next ->
                local = next
                onCommit(next)
            }
            .semantics { contentDescription = label },
    )
}

/** Small accent pill used by the MEDIA panel popup triggers. */
@Composable
internal fun MediaPill(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .height(30.dp)
            .navFocus(RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.25f))
            .navClickable(enabled = enabled, onClickLabel = label) { onClick() }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) fg else fg.copy(alpha = 0.45f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}

/** Pill toggle in the style of the reference image. Coral track when on, soft glow on the thumb. */
@Composable
internal fun LynToggleSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    val track by animateColorAsState(
        targetValue = if (checked) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.28f),
        label = "toggleTrack",
    )
    val thumbX by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "toggleThumb",
    )
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .size(width = 49.dp, height = 28.dp)
            .navFocus(shape)
            .clip(shape)
            .background(track)
            .then(
                if (onCheckedChange != null) {
                    Modifier.navClickable(enabled = enabled, onClickLabel = if (checked) "Turn off" else "Turn on") {
                        feedback?.toggle()
                        onCheckedChange(!checked)
                    }
                } else {
                    Modifier
                },
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbX - 3.dp)
                .size(22.dp)
                .then(
                    if (checked) {
                        Modifier.shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = palette.accentCoral,
                            spotColor = palette.accentCoral,
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape)
                .background(if (checked) Color(0xFFFFE9E4) else palette.surfaceSecondary),
        )
    }
}
