package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.domain.TimerLogic
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.LiquidGlassSwitch
import com.riseup.smartalarm.ui.motion.LiquidPlayPauseIcon
import com.riseup.smartalarm.ui.motion.LocalLiquidGlassQuality
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.RollingDigitTransition
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class TimerUiState(
    val pickerHours: Int = 0,
    val pickerMinutes: Int = 5,
    val pickerSeconds: Int = 0,
    val totalMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val label: String = "",
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true
)

@Composable
fun TimerScreen(
    state: TimerUiState,
    onPickerChange: (hours: Int, minutes: Int, seconds: Int) -> Unit,
    onLabelChange: (String) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onVibrateToggle: (Boolean) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val quality = LocalLiquidGlassQuality.current
    val isActive = state.isRunning || state.isPaused
    val progressTarget = if (isActive) {
        TimerLogic.computeProgress(state.remainingMillis, state.totalMillis)
    } else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = RiseUpMotion.ProgressRing,
        label = "timer_progress_spring"
    )

    val pulseTransition = rememberInfiniteTransition(label = "timer_pulse")
    val ringGlowAlpha by if (state.isRunning && quality.isHighMotion) {
        pulseTransition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timer_ring_glow"
        )
    } else {
        remember { mutableFloatStateOf(if (state.isPaused) 0.14f else 0.08f) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.timer_title),
            subtitle = if (isActive && state.label.isNotBlank()) state.label else null,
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

        // Smooth morph between Picker Card and Active Countdown Ring
        AnimatedContent(
            targetState = isActive,
            transitionSpec = {
                (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.92f, animationSpec = RiseUpMotion.MorphFloat)) togetherWith
                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
            },
            label = "timer_mode_morph"
        ) { active ->
            if (!active) {
                GlassCard(elevated = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimerUnitStepper(
                                label = "HR",
                                value = state.pickerHours,
                                onInc = { onPickerChange((state.pickerHours + 1) % 24, state.pickerMinutes, state.pickerSeconds) },
                                onDec = { onPickerChange((state.pickerHours + 23) % 24, state.pickerMinutes, state.pickerSeconds) }
                            )
                            Text(":", fontSize = 36.sp, color = tokens.accent)
                            TimerUnitStepper(
                                label = "MIN",
                                value = state.pickerMinutes,
                                onInc = { onPickerChange(state.pickerHours, (state.pickerMinutes + 1) % 60, state.pickerSeconds) },
                                onDec = { onPickerChange(state.pickerHours, (state.pickerMinutes + 59) % 60, state.pickerSeconds) }
                            )
                            Text(":", fontSize = 36.sp, color = tokens.accent)
                            TimerUnitStepper(
                                label = "SEC",
                                value = state.pickerSeconds,
                                onInc = { onPickerChange(state.pickerHours, state.pickerMinutes, (state.pickerSeconds + 1) % 60) },
                                onDec = { onPickerChange(state.pickerHours, state.pickerMinutes, (state.pickerSeconds + 59) % 60) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "1m", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m").forEach { (mins, text) ->
                                val chipShape = RoundedCornerShape(14.dp)
                                val interactionSource = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .liquidTouchPhysics(
                                            pressedScale = 0.90f,
                                            enableTilt = false,
                                            enableSpecular = true,
                                            enableHaptic = true,
                                            shape = chipShape
                                        )
                                        .background(tokens.accentSoft)
                                        .border(1.dp, tokens.accent.copy(alpha = 0.35f), chipShape)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) { onPickerChange(0, mins, 0) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.accent
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(272.dp)) {
                        val strokeWidth = 14.dp.toPx()
                        val diameter = size.minDimension - strokeWidth - 12.dp.toPx()
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = diameter / 2f

                        // Soft breathing radial aura inside countdown ring
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ElectricBlue.copy(alpha = ringGlowAlpha), Color.Transparent),
                                center = center,
                                radius = radius * 1.18f
                            ),
                            radius = radius * 1.18f,
                            center = center
                        )

                        // Track
                        drawArc(
                            color = tokens.accent.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        // Luminous progress arc
                        val sweep = 360f * animatedProgress
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(ElectricBlue, ElectricBlueBright, ElectricBlue)
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        // Luminous tip orb riding the leading edge of the progress ring
                        if (animatedProgress > 0.01f) {
                            val angleRad = ((-90f + sweep) * PI / 180.0)
                            val tip = Offset(
                                x = center.x + (radius * cos(angleRad)).toFloat(),
                                y = center.y + (radius * sin(angleRad)).toFloat()
                            )
                            drawCircle(color = ElectricBlueBright.copy(alpha = 0.45f), radius = 11.dp.toPx(), center = tip)
                            drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = tip)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = TimerLogic.formatCountdown(state.remainingMillis),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 54.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (state.label.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.secondaryText
                            )
                        }
                    }
                }
            }
        }

        // Options Card with Liquid Glass Switches
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = onLabelChange,
                    label = { Text(stringResource(R.string.timer_label_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.timer_sound), color = MaterialTheme.colorScheme.onBackground)
                    LiquidGlassSwitch(
                        checked = state.soundEnabled,
                        onCheckedChange = onSoundToggle
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.vibration), color = MaterialTheme.colorScheme.onBackground)
                    LiquidGlassSwitch(
                        checked = state.vibrateEnabled,
                        onCheckedChange = onVibrateToggle
                    )
                }
            }
        }

        // Fluid Action Controls with smooth width morphing
        val resetWidthFraction by animateFloatAsState(
            targetValue = if (isActive) 1f else 0f,
            animationSpec = RiseUpMotion.MorphFloat,
            label = "timer_reset_reveal"
        )
        val buttonsSpacing = if (isActive) 12.dp else 0.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(buttonsSpacing)
        ) {
            if (resetWidthFraction > 0.02f) {
                LiquidGlassButton(
                    onClick = onReset,
                    isPrimary = false,
                    modifier = Modifier
                        .weight(resetWidthFraction.coerceAtLeast(0.01f))
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.timer_reset), maxLines = 1, softWrap = false)
                }
            }
            val canStart = TimerLogic.hmsToMillis(state.pickerHours, state.pickerMinutes, state.pickerSeconds) > 0L
            LiquidGlassButton(
                onClick = {
                    when {
                        state.isRunning -> onPause()
                        state.isPaused -> onResume()
                        else -> onStart()
                    }
                },
                enabled = isActive || canStart,
                isPrimary = true,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                LiquidPlayPauseIcon(isPlaying = state.isRunning, tint = Color.White)
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = when {
                        state.isRunning -> stringResource(R.string.timer_pause)
                        state.isPaused -> stringResource(R.string.timer_resume)
                        else -> stringResource(R.string.timer_start)
                    },
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun TimerUnitStepper(
    label: String,
    value: Int,
    onInc: () -> Unit,
    onDec: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LiquidGlassIconButton(
            onClick = onInc,
            size = 42.dp,
            filled = true
        ) {
            Text("+", fontSize = 24.sp, color = tokens.accent)
        }
        RollingDigitTransition(text = String.format(Locale.US, "%02d", value)) { formatted ->
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 42.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.secondaryText
        )
        LiquidGlassIconButton(
            onClick = onDec,
            size = 42.dp,
            filled = true
        ) {
            Text("−", fontSize = 24.sp, color = tokens.accent)
        }
    }
}
