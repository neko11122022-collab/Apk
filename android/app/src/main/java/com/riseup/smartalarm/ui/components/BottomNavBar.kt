package com.riseup.smartalarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.ui.navigation.RiseUpTab
import com.riseup.smartalarm.ui.theme.LocalGlassTokens

private data class NavTabItem(
    val tab: RiseUpTab,
    val labelRes: Int,
    val icon: ImageVector
)

private val mainTabs = listOf(
    NavTabItem(RiseUpTab.CLOCK, R.string.nav_clock, Icons.Rounded.Schedule),
    NavTabItem(RiseUpTab.ALARMS, R.string.nav_alarms, Icons.Rounded.Alarm),
    NavTabItem(RiseUpTab.ROUTINE, R.string.nav_routine, Icons.Rounded.CheckCircle),
    NavTabItem(RiseUpTab.SOUNDS, R.string.nav_sounds, Icons.Rounded.GraphicEq),
    NavTabItem(RiseUpTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings)
)

@Composable
fun FloatingBottomNavBar(
    currentTab: RiseUpTab,
    onSelectTab: (RiseUpTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(28.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .height(66.dp)
            .clip(shape)
            .background(if (tokens.isDark) Color(0xE810131A) else Color(0xF0FFFFFF))
            .border(1.dp, tokens.cardBorder, shape)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        mainTabs.forEach { item ->
            val selected = currentTab == item.tab
            val tint by animateColorAsState(
                targetValue = if (selected) tokens.accent else tokens.secondaryText,
                animationSpec = tween(180),
                label = "nav_tint"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectTab(item.tab) }
                    )
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = stringResource(item.labelRes),
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
