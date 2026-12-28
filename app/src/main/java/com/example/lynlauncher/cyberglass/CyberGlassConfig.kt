package com.example.lynlauncher.cyberglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lynlauncher.plugin.DesktopWidget
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette
import com.example.lynlauncher.ui.glass
import com.example.lynlauncher.ui.navClickable
import com.example.lynlauncher.ui.navFocus
import com.example.lynlauncher.ui.navSlider

@Composable
private fun CyberCard(content: @Composable ColumnScope.() -> Unit) {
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
private fun CyberLabel(text: String) {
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
private fun CyberNote(text: String) {
    val palette = LocalLynPalette.current
    Text(
        text = text,
        color = palette.mutedText,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    )
}

@Composable
private fun CyberChips(
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (label, chosen) ->
            val palette = LocalLynPalette.current
            val shape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .navFocus(shape)
                    .clip(shape)
                    .background(if (chosen) palette.accentCoral else palette.surfaceSecondary.copy(alpha = 0.22f))
                    .then(if (chosen) Modifier.border(1.5.dp, palette.accentAmber, shape) else Modifier)
                    .semantics {
                        contentDescription = label
                        selected = chosen
                    }
                    .navClickable(onClickLabel = label) { onPick(index) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (chosen) palette.bg else palette.textOnDark,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

@Composable
private fun CyberToggleRow(
    label: String,
    value: Boolean,
    onChange: (Boolean) -> Unit,
) {
    CyberLabel(label)
    CyberChips(listOf("ON" to value, "OFF" to !value)) { index -> onChange(index == 0) }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun CyberSliderRow(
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

/** Live sample of the Cyber Glass look: glass base, accent edge, notched frame and hazard stripes. */
@Composable
internal fun CyberGlassPreview(settings: CyberGlassSettings, modifier: Modifier = Modifier) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val style = settings.surfaceFor()
    // When the add-on already applies here, the glass hook draws the frame and applies the blur
    // and opacity. Draw the sample frame here only when the hook is off, so one frame shows.
    val hooked = cyberGlassActive(settings)
    val shape = RoundedCornerShape(geometry.cardRadiusDp.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .glass(
                fill = palette.surfaceContrast,
                shape = shape,
                elevation = 6.dp,
                opacityScale = if (hooked) 1f else style.opacity,
                blurScale = if (hooked) 1f else style.blur,
            )
            .then(
                if (hooked) {
                    Modifier
                } else {
                    Modifier.cyberOverlay(
                        style = style,
                        softGlow = !style.performance,
                        radiusDp = geometry.cardRadiusDp,
                    )
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text(
                text = "CYBER GLASS PREVIEW",
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "GLASS BASE · ACCENT FRAME · HAZARD STRIPES",
                color = palette.mutedText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
            )
        }
    }
}

/**
 * CONFIG > CYBER GLASS. Two separate toggles, both off by default, plus the accent, glass and
 * frame controls. Per-widget overrides live in the second card when desktop widgets exist.
 */
@Composable
fun CyberGlassConfigSection(
    settings: CyberGlassSettings,
    widgets: List<DesktopWidget>,
    onUpdate: (CyberGlassSettings) -> Unit,
) {
    var editingWidget by remember { mutableStateOf<String?>(null) }
    Box {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CyberCard {
            CyberLabel("CYBER GLASS ADD-ON")
            CyberNote(
                "An optional add-on for the launcher and its Dex desktop mode. Both toggles are off " +
                    "by default, so everything looks and works as before. Glass stays the base: " +
                    "blur, translucency, a thin light edge and soft depth. The accent adds notched " +
                    "or angled frames, corner brackets and hazard stripes drawn with Canvas. One " +
                    "accent color per theme; the default is lime. Text stays readable on any wallpaper.",
            )
            Spacer(Modifier.height(10.dp))
            CyberToggleRow(label = "THEME ADD-ON", value = settings.themeOn) { on ->
                onUpdate(settings.copy(themeOn = on))
            }
            CyberToggleRow(label = "DESKTOP ADD-ON", value = settings.desktopOn) { on ->
                onUpdate(settings.copy(desktopOn = on))
            }
            Text(
                text = "THEME: ${if (settings.themeOn) "ON" else "OFF"} · DESKTOP: ${if (settings.desktopOn) "ON" else "OFF"}",
                color = LocalLynPalette.current.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            )
        }
        CyberCard {
            CyberLabel("ACCENT & GLASS")
            CyberNote(
                "Controls for the add-on. They apply when a toggle above is on. Corner style and " +
                    "border decoration are drawn around every glass panel; performance mode turns " +
                    "off live blur and uses solid translucent fills.",
            )
            Spacer(Modifier.height(10.dp))
            CyberLabel("ACCENT")
            CyberChips(CyberAccents.ALL.map { CyberAccents.label(it) to (it == settings.accent) }) { index ->
                onUpdate(settings.copy(accent = CyberAccents.ALL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberSliderRow(
                label = "BLUR STRENGTH",
                value = settings.blur,
                range = 0f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(blur = next)) }
            CyberSliderRow(
                label = "GLASS OPACITY",
                value = settings.opacity,
                range = 0.4f..1f,
                format = { (it * 100).toInt().toString() + "%" },
            ) { next -> onUpdate(settings.copy(opacity = next)) }
            Spacer(Modifier.height(10.dp))
            CyberLabel("CORNER STYLE")
            CyberChips(CyberCorners.ALL.map { CyberCorners.label(it) to (it == settings.corner) }) { index ->
                onUpdate(settings.copy(corner = CyberCorners.ALL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberLabel("BORDER DECORATION")
            CyberChips(CyberBorders.ALL.map { CyberBorders.label(it) to (it == settings.border) }) { index ->
                onUpdate(settings.copy(border = CyberBorders.ALL[index]))
            }
            Spacer(Modifier.height(10.dp))
            CyberToggleRow(label = "PERFORMANCE MODE", value = settings.performance) { on ->
                onUpdate(settings.copy(performance = on))
            }
            Spacer(Modifier.height(4.dp))
            CyberGlassPreview(settings)
        }
        CyberCard {
            CyberLabel("PER-WIDGET STYLE")
            CyberNote(
                "Give one desktop widget its own accent, corner, border, blur and opacity. " +
                    "A widget with no override follows the global controls above. You can also " +
                    "long press a desktop widget and tap CYBER STYLE.",
            )
            Spacer(Modifier.height(10.dp))
            if (widgets.isEmpty()) {
                CyberNote(
                    "No desktop widgets yet. Turn DESKTOP ADD-ON on, open Desktop Mode and tap ADD WIDGET.",
                )
            } else {
                val palette = LocalLynPalette.current
                widgets.forEach { widget ->
                    val style = settings.widgetStyles[widget.id] ?: CyberWidgetStyle.NONE
                    val shape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .navFocus(shape)
                            .clip(shape)
                            .background(palette.surfaceSecondary.copy(alpha = 0.16f))
                            .navClickable(onClickLabel = "Edit style for ${CyberWidgets.displayName(widget.type)}") {
                                editingWidget = widget.id
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = CyberWidgets.displayName(widget.type),
                            color = palette.textOnDark,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = if (style.isEmpty) "FOLLOW GLOBAL" else "CUSTOM",
                            color = if (style.isEmpty) palette.mutedText else palette.accentAmber,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
        }
        editingWidget?.let { id ->
            val widget = widgets.firstOrNull { it.id == id }
            if (widget == null) {
                LaunchedEffect(id) { editingWidget = null }
            } else {
                CyberWidgetStyleDialog(
                    widget = widget,
                    style = settings.widgetStyles[id] ?: CyberWidgetStyle.NONE,
                    global = settings,
                    onSave = { style ->
                        val next = settings.widgetStyles.toMutableMap()
                        if (style.isEmpty) next.remove(id) else next[id] = style
                        onUpdate(settings.copy(widgetStyles = next))
                        editingWidget = null
                    },
                    onDismiss = { editingWidget = null },
                )
            }
        }
    }
}
