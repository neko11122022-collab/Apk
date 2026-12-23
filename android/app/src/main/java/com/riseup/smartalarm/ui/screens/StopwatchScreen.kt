package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.domain.StopwatchLap
import com.riseup.smartalarm.domain.StopwatchLogic
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.LiquidPlayPauseIcon
import com.riseup.smartalarm.ui.motion.LocalLiquidGlassQuality
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.liquidGlassLayer
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.StatusError
import com.riseup.smartalarm.ui.theme.StatusSuccess

data class StopwatchUiState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<StopwatchLap> = emptyList()
)

@Composable
fun StopwatchScreen(
    state: StopwatchUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val quality = LocalLiquidGlassQuality.current
    val (bestLapNum, slowestLapNum) = remember(state.laps) {
        StopwatchLogic.findBestAndSlowestLapNumbers(state.laps)
    }

    val targetFontSize = if (state.elapsedMillis >= 3_600_000L) 44f else 58f
    val animatedFontSize by animateFloatAsState(
        targetValue = targetFontSize,
        animationSpec = RiseUpMotion.MorphFloat,
        label = "sw_font_size"
    )

    val pulseTransition = rememberInfiniteTransition(label = "sw_glow")
    val runningGlow by if (state.isRunning && quality.isHighMotion) {
        pulseTransition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sw_glow_alpha"
        )
    } else {
        remember { mutableFloatStateOf(0.08f) }
    }

    val primaryBtnColor by animateColorAsState(
        targetValue = if (state.isRunning) StatusError else tokens.accent,
        animationSpec = RiseUpMotion.SoftColor,
        label = "sw_primary_color"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.stopwatch_title),
            trailing = {
                LiquidGlassIconButton(
                    onClick = onOpenSettings,
                    filled = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        val heroShape = RoundedCornerShape(30.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidTouchPhysics(
                    pressedScale = 0.98f,
                    enableTilt = true,
                    enableSpecular = true,
                    shape = heroShape
                )
                .liquidGlassLayer(
                    shape = heroShape,
                    accentHighlight = state.isRunning,
                    elevated = true
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricBlue.copy(alpha = runningGlow), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.6f
                        ),
                        radius = size.maxDimension * 0.6f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
                .padding(vertical = 38.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = StopwatchLogic.formatMillis(state.elapsedMillis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = animatedFontSize.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassButton(
                onClick = { if (state.isRunning) onLap() else onReset() },
                enabled = state.isRunning || state.elapsedMillis > 0L,
                isPrimary = false,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                AnimatedContent(
                    targetState = state.isRunning,
                    transitionSpec = {
                        (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f, animationSpec = RiseUpMotion.GentleBounce)) togetherWith
                            (fadeOut(tween(110)) + scaleOut(targetScale = 0.7f))
                    },
                    label = "sw_secondary_icon"
                ) { running ->
                    Icon(
                        imageVector = if (running) Icons.Rounded.Flag else Icons.Rounded.Refresh,
                        contentDescription = null
                    )
                }
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = if (state.isRunning) {
                        stringResource(R.string.stopwatch_lap)
                    } else {
                        stringResource(R.string.timer_reset)
                    }
                )
            }
            LiquidGlassButton(
                onClick = { if (state.isRunning) onPause() else onStart() },
                isPrimary = true,
                containerColor = primaryBtnColor,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                LiquidPlayPauseIcon(isPlaying = state.isRunning, tint = Color.White)
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = if (state.isRunning) {
                        stringResource(R.string.timer_pause)
                    } else {
                        stringResource(R.string.timer_start)
                    },
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (state.laps.isEmpty()) {
            GlassCard {
                Text(
                    text = stringResource(R.string.stopwatch_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.secondaryText
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.laps, key = { it.number }) { lap ->
                    val isBest = lap.number == bestLapNum
                    val isSlowest = lap.number == slowestLapNum
                    val rowColor by animateColorAsState(
                        targetValue = when {
                            isBest -> StatusSuccess
                            isSlowest -> StatusError
                            else -> MaterialTheme.colorScheme.onBackground
                        },
                        animationSpec = RiseUpMotion.SoftColor,
                        label = "lap_color"
                    )
                    val rowShape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = RiseUpMotion.PageOffset,
                                fadeOutSpec = tween(160)
                            )
                            .liquidTouchPhysics(
                                pressedScale = 0.975f,
                                enableTilt = false,
                                enableSpecular = true,
                                shape = rowShape
                            )
                            .background(
                                when {
                                    isBest -> StatusSuccess.copy(alpha = 0.14f)
                                    isSlowest -> StatusError.copy(alpha = 0.14f)
                                    else -> tokens.cardFill
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isBest -> StatusSuccess.copy(alpha = 0.38f)
                                    isSlowest -> StatusError.copy(alpha = 0.38f)
                                    else -> tokens.cardBorder
                                },
                                rowShape
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${stringResource(R.string.stopwatch_lap)} ${lap.number}" + when {
                                    isBest -> " · ${stringResource(R.string.stopwatch_best)}"
                                    isSlowest -> " · ${stringResource(R.string.stopwatch_slowest)}"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = rowColor
                            )
                            Text(
                                text = StopwatchLogic.formatMillis(lap.totalMillis),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = tokens.secondaryText
                            )
                        }
                        Text(
                            text = StopwatchLogic.formatMillis(lap.splitMillis),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = rowColor
                        )
                    }
                }
            }
        }
    }
}
