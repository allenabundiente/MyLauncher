package com.example.rigellauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.rigellauncher.feedback.LocalRigelFeedback
import com.example.rigellauncher.plugin.DockPin
import com.example.rigellauncher.theme.LocalRigelPalette

/**
 * Floating vertical rail for tablets. All pins come from launcher_layout.json (dockPins).
 */
@Composable
fun CommandRailDock(
    pins: List<DockPin>,
    activeTab: RigelTab,
    onSelectTab: (RigelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val feedback = LocalRigelFeedback.current
    val items = pins.mapNotNull { pin -> DockPin.tabIdFor(pin.action)?.let { RigelTab.fromId(it) to pin } }
    Column(
        modifier = modifier
            .width(72.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(30.dp), elevation = 18.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.forEach { (tab, pin) ->
            val isSelected = tab == activeTab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) palette.accentCoral else Color.Transparent)
                    .semantics {
                        contentDescription = "${pin.label} tab"
                        selected = isSelected
                    }
                    .clickable(onClickLabel = "Open ${pin.label} tab") {
                        feedback?.dockTap()
                        onSelectTab(tab)
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = pin.label,
                    color = if (isSelected) palette.bg else palette.surfaceSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                )
            }
        }
    }
}

/**
 * Phone dock: a pill with the pins on the left and a rose CMD pill on the right.
 * CMD opens the APPS tab and focuses its search field.
 */
@Composable
fun SplitPillDock(
    pins: List<DockPin>,
    activeTab: RigelTab,
    onSelectTab: (RigelTab) -> Unit,
    onCommand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRigelPalette.current
    val feedback = LocalRigelFeedback.current
    val items = pins.mapNotNull { pin -> DockPin.tabIdFor(pin.action)?.let { RigelTab.fromId(it) to pin } }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 18.dp)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (tab, pin) ->
                val isSelected = tab == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) palette.accentCoral else Color.Transparent)
                        .semantics {
                            contentDescription = "${pin.label} tab"
                            selected = isSelected
                        }
                        .clickable(onClickLabel = "Open ${pin.label} tab") {
                            feedback?.dockTap()
                            onSelectTab(tab)
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pin.label,
                        color = if (isSelected) palette.bg else palette.surfaceSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.3.sp,
                    )
                }
            }
        }

        Spacer(Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentRose)
                .semantics { contentDescription = "Command: search apps" }
                .clickable(onClickLabel = "Open app search") {
                    feedback?.dockTap()
                    onCommand()
                }
                .padding(horizontal = 14.dp, vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "CMD",
                color = palette.bg,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}
