package com.riseup.smartalarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.ui.motion.LocalHapticsEnabled
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.navigation.RiseUpTab
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens

private data class NavItem(
    val tab: RiseUpTab,
    val labelRes: Int,
    val icon: ImageVector
)

private val navItems = listOf(
    NavItem(RiseUpTab.CLOCK, R.string.nav_clock, Icons.Rounded.Public),
    NavItem(RiseUpTab.ALARM, R.string.nav_alarms, Icons.Rounded.Alarm),
    NavItem(RiseUpTab.TIMER, R.string.nav_timer, Icons.Rounded.HourglassTop),
    NavItem(RiseUpTab.STOPWATCH, R.string.nav_stopwatch, Icons.Rounded.Timer)
)

/**
 * Floating iOS 26 Liquid Glass navigation capsule with EXACTLY 4 tabs:
 * Clock, Alarm, Timer, Stopwatch.
 * Features a fluid spring-gliding glass indicator pill, specular rim highlight,
 * icon scale morphing, touch-reactive light bloom, and haptic feedback.
 */
@Composable
fun FloatingBottomNavBar(
    currentTab: RiseUpTab,
    onSelectTab: (RiseUpTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val capsuleShape = RoundedCornerShape(32.dp)
    val selectedIndex = navItems.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)

    val capsuleFill = if (tokens.isDark) {
        Brush.verticalGradient(listOf(Color(0xE8171B26), Color(0xDC0D1017)))
    } else {
        Brush.verticalGradient(listOf(Color(0xF8FFFFFF), Color(0xEEF2F6FD)))
    }
    val capsuleBorder = if (tokens.isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
                ElectricBlueBright.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0x1E0F172A),
                ElectricBlue.copy(alpha = 0.22f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .shadow(
                    elevation = if (tokens.isDark) 20.dp else 14.dp,
                    shape = capsuleShape,
                    ambientColor = ElectricBlue.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.65f else 0.22f)
                )
                .clip(capsuleShape)
                .background(capsuleFill)
                .border(1.dp, capsuleBorder, capsuleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / navItems.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 340f
                ),
                label = "liquid_nav_indicator_offset"
            )

            // Fluidly gliding translucent glass capsule highlight following the selected tab
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(25.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (tokens.isDark) {
                                listOf(
                                    ElectricBlueBright.copy(alpha = 0.26f),
                                    ElectricBlue.copy(alpha = 0.14f)
                                )
                            } else {
                                listOf(
                                    ElectricBlue.copy(alpha = 0.18f),
                                    ElectricBlue.copy(alpha = 0.09f)
                                )
                            }
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.78f),
                                ElectricBlueBright.copy(alpha = if (tokens.isDark) 0.28f else 0.22f)
                            )
                        ),
                        shape = RoundedCornerShape(25.dp)
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = item.tab == currentTab
                    val tint by animateColorAsState(
                        targetValue = if (selected) {
                            if (tokens.isDark) ElectricBlueBright else tokens.accent
                        } else {
                            tokens.secondaryText
                        },
                        animationSpec = RiseUpMotion.SoftColor,
                        label = "nav_tint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 0.96f,
                        animationSpec = RiseUpMotion.GentleBounce,
                        label = "nav_icon_scale"
                    )
                    val iconLift by animateFloatAsState(
                        targetValue = if (selected) -2f else 0f,
                        animationSpec = RiseUpMotion.MorphFloat,
                        label = "nav_icon_lift"
                    )
                    val labelAlpha by animateFloatAsState(
                        targetValue = if (selected) 1f else 0.76f,
                        animationSpec = RiseUpMotion.FastFade,
                        label = "nav_label_alpha"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .liquidTouchPhysics(
                                enabled = true,
                                pressedScale = 0.90f,
                                enableTilt = false,
                                enableSpecular = true,
                                enableHaptic = false,
                                shape = RoundedCornerShape(25.dp)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (!selected && hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(item.tab)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes),
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconLift * density
                                    }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer { alpha = labelAlpha }
                            )
                        }
                    }
                }
            }
        }
    }
}
