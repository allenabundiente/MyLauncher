package com.example.lynlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.lynlauncher.feedback.LocalLynFeedback
import com.example.lynlauncher.plugin.DockPin
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * Narrow floating icon rail for tablets. All pins come from launcher_layout.json (dockPins).
 * The button order, hidden buttons and icon size come from the dock choices in CONFIG.
 */
@Composable
fun CommandRailDock(
    pins: List<DockPin>,
    activeTab: LynTab,
    onSelectTab: (LynTab) -> Unit,
    modifier: Modifier = Modifier,
    selectedFocusRequester: FocusRequester? = null,
    iconSize: Dp = 21.dp,
) {
    val palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    val items = pins.mapNotNull { pin -> DockPin.tabIdFor(pin.action)?.let { LynTab.fromId(it) to pin } }
    val itemSize = maxOf(44.dp, iconSize + 22.dp)
    Column(
        modifier = modifier
            .width(itemSize + 14.dp)
            .glass(palette.surfaceContrast, RoundedCornerShape(29.dp), elevation = 18.dp)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.forEach { (tab, pin) ->
            val isSelected = tab == activeTab
            Box(
                modifier = Modifier
                    .size(itemSize)
                    .then(
                        if (isSelected && selectedFocusRequester != null) {
                            Modifier.focusRequester(selectedFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .navFocus(RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) palette.accentCoral else Color.Transparent)
                    .semantics {
                        contentDescription = "${pin.label} tab"
                        selected = isSelected
                    }
                    .navClickable(onClickLabel = "Open ${pin.label} tab") {
                        feedback?.dockTap()
                        onSelectTab(tab)
                    },
                contentAlignment = Alignment.Center,
            ) {
                TabIcon(
                    tab = tab,
                    tint = if (isSelected) palette.bg else palette.textOnDark,
                    iconSize = iconSize,
                )
            }
        }
    }
}

/**
 * Phone bottom glass dock with icon controls. The pins come from launcher_layout.json.
 * Search moved to the top pill bar, so the dock holds only tab icons.
 */
@Composable
fun SplitPillDock(
    pins: List<DockPin>,
    activeTab: LynTab,
    onSelectTab: (LynTab) -> Unit,
    modifier: Modifier = Modifier,
    selectedFocusRequester: FocusRequester? = null,
    iconSize: Dp = 21.dp,
) {
    val     palette = LocalLynPalette.current
    val feedback = LocalLynFeedback.current
    val items = pins.mapNotNull { pin -> DockPin.tabIdFor(pin.action)?.let { LynTab.fromId(it) to pin } }
    val itemSize = maxOf(44.dp, iconSize + 22.dp)
    Row(
        modifier = modifier
            .glass(palette.surfaceContrast, RoundedCornerShape(999.dp), elevation = 18.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (tab, pin) ->
            val isSelected = tab == activeTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(itemSize)
                    .then(
                        if (isSelected && selectedFocusRequester != null) {
                            Modifier.focusRequester(selectedFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .navFocus(RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) palette.accentCoral else Color.Transparent)
                    .semantics {
                        contentDescription = "${pin.label} tab"
                        selected = isSelected
                    }
                    .navClickable(onClickLabel = "Open ${pin.label} tab") {
                        feedback?.dockTap()
                        onSelectTab(tab)
                    },
                contentAlignment = Alignment.Center,
            ) {
                TabIcon(
                    tab = tab,
                    tint = if (isSelected) palette.bg else palette.textOnDark,
                    iconSize = iconSize,
                )
            }
        }
    }
}
