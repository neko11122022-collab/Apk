package com.riseup.smartalarm.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val (bestLapNum, slowestLapNum) = remember(state.laps) {
        StopwatchLogic.findBestAndSlowestLapNumbers(state.laps)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.stopwatch_title),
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (tokens.isDark) {
                            listOf(Color(0xFF0E1526), Color(0xFF07090F))
                        } else {
                            listOf(Color(0xFFFFFFFF), Color(0xFFEEF4FF))
                        }
                    )
                )
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(28.dp))
                .padding(vertical = 36.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = StopwatchLogic.formatMillis(state.elapsedMillis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (state.elapsedMillis >= 3_600_000L) 44.sp else 58.sp,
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
            OutlinedButton(
                onClick = {
                    if (state.isRunning) onLap() else onReset()
                },
                enabled = state.isRunning || state.elapsedMillis > 0L,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = if (state.isRunning) {
                        stringResource(R.string.stopwatch_lap)
                    } else {
                        stringResource(R.string.timer_reset)
                    }
                )
            }
            Button(
                onClick = { if (state.isRunning) onPause() else onStart() },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isRunning) StatusError else tokens.accent
                )
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White
                )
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
                contentPadding = PaddingValues(bottom = 114.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.laps, key = { it.number }) { lap ->
                    val isBest = lap.number == bestLapNum
                    val isSlowest = lap.number == slowestLapNum
                    val rowColor = when {
                        isBest -> StatusSuccess
                        isSlowest -> StatusError
                        else -> MaterialTheme.colorScheme.onBackground
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    isBest -> StatusSuccess.copy(alpha = 0.12f)
                                    isSlowest -> StatusError.copy(alpha = 0.12f)
                                    else -> tokens.cardFill
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isBest -> StatusSuccess.copy(alpha = 0.35f)
                                    isSlowest -> StatusError.copy(alpha = 0.35f)
                                    else -> tokens.cardBorder
                                },
                                RoundedCornerShape(16.dp)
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
