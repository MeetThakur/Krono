package com.meet11.krono.presentation.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.designsystem.softShadow
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType

/** Lifted off the page with rounded shoulders; lists scroll out of sight beneath it. */
@Composable
fun BottomBar(current: Tab?, onSelect: (Tab) -> Unit) {
    val c = Krono.colors
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (c.isDark) Modifier else Modifier.softShadow(Color(0xFF3C280A).copy(alpha = 0.10f), 28.dp, y = (-5).dp, blur = 22.dp, spread = 0.dp))
            .clip(KronoShape.bar)
            // In the dark there's no shadow to lift it, so it's a shade lighter than the boxes sliding under it.
            .background(if (c.isDark) lerp(c.surface, c.well, 0.55f) else c.surface)
            // The page behind shouldn't react to a tap that lands between tabs.
            .pointerInput(Unit) { detectTapGestures { } }
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .height(68.dp)
            .selectableGroup()
    ) { Tab.entries.forEach { TabItem(it, it == current, { onSelect(it) }, Modifier.weight(1f).fillMaxHeight()) } }
}

/** Side rail for tablets, foldables and landscape. */
@Composable
fun SideRail(current: Tab?, onSelect: (Tab) -> Unit) {
    Column(
        Modifier.fillMaxHeight().background(Krono.colors.surface).systemBarsPadding().width(92.dp).selectableGroup(),
        verticalArrangement = Arrangement.Center
    ) { Tab.entries.forEach { TabItem(it, it == current, { onSelect(it) }, Modifier.fillMaxWidth().padding(vertical = 14.dp)) } }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    val ink by animateColorAsState(if (selected) c.ink else c.inkSoft, label = "tab")
    Column(
        modifier.clip(KronoShape.control).selectable(selected, role = Role.Tab) { if (!selected) haptics.tick(); onSelect() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(if (selected) tab.selectedIcon() else tab.icon(), contentDescription = null, tint = ink, modifier = Modifier.size(25.dp))
        Spacer(Modifier.height(3.dp))
        Text(tab.title, style = KronoType.small, color = ink, maxLines = 1)
    }
}
