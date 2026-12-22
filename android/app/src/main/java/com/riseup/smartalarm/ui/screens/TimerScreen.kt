package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import java.util.Locale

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
    val isActive = state.isRunning || state.isPaused
    val progressTarget = if (isActive) {
        TimerLogic.computeProgress(state.remainingMillis, state.totalMillis)
    } else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(180),
        label = "timer_progress"
    )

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
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        )

        if (!isActive) {
            GlassCard {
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
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.accentSoft)
                                    .border(1.dp, tokens.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .clickable { onPickerChange(0, mins, 0) }
                                    .padding(vertical = 8.dp),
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
                Canvas(modifier = Modifier.size(264.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    drawArc(
                        color = tokens.accent.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(ElectricBlue, ElectricBlueBright, ElectricBlue)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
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

        // Options Card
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
                    Switch(
                        checked = state.soundEnabled,
                        onCheckedChange = onSoundToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accent)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.vibration), color = MaterialTheme.colorScheme.onBackground)
                    Switch(
                        checked = state.vibrateEnabled,
                        onCheckedChange = onVibrateToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accent)
                    )
                }
            }
        }

        // Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isActive) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.timer_reset))
                }
            }
            val canStart = TimerLogic.hmsToMillis(state.pickerHours, state.pickerMinutes, state.pickerSeconds) > 0L
            Button(
                onClick = {
                    when {
                        state.isRunning -> onPause()
                        state.isPaused -> onResume()
                        else -> onStart()
                    }
                },
                enabled = isActive || canStart,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White
                )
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
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = onInc) {
            Text("+", fontSize = 26.sp, color = tokens.accent)
        }
        Text(
            text = String.format(Locale.US, "%02d", value),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 42.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.secondaryText
        )
        TextButton(onClick = onDec) {
            Text("−", fontSize = 26.sp, color = tokens.accent)
        }
    }
}
