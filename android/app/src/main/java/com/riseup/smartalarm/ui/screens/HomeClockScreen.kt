package com.riseup.smartalarm.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

@Composable
fun HomeClockScreen(
    settings: UserSettings,
    alarms: List<AlarmEntity>,
    quotes: List<MotivationQuoteEntity>,
    onOpenWorldClock: () -> Unit,
    onOpenMotivation: () -> Unit,
    onOpenAlarms: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var nowInstant by remember { mutableStateOf(Instant.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowInstant = Instant.now()
            delay(1000L)
        }
    }

    val deviceZone = ZoneId.systemDefault()
    val localTime = nowInstant.atZone(deviceZone)
    val myanmarTime = nowInstant.atZone(AlarmScheduleCalculator.MYANMAR_ZONE)

    val nextAlarm = remember(alarms, nowInstant.epochSecond / 60) {
        alarms
            .filter { it.isEnabled }
            .map { alarm ->
                val trigger = AlarmScheduleCalculator.computeNextTriggerMillis(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysBitmask = alarm.repeatDaysBitmask,
                    nowMillis = nowInstant.toEpochMilli(),
                    zoneId = deviceZone
                )
                alarm to trigger
            }
            .minByOrNull { it.second }
    }

    val dailyQuote = remember(quotes, settings.language) {
        quotes.firstOrNull { it.isFavorite && it.language == settings.language }
            ?: quotes.firstOrNull { it.language == settings.language }
            ?: quotes.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.accent
                )
            }
            Text(
                text = if (settings.is24HourFormat) "24H" else "12H",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.secondaryText
            )
        }

        // Large Live Digital Clock Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tokens.accent.copy(alpha = if (tokens.isDark) 0.20f else 0.10f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = TimeFormatting.formatClock(localTime, settings.is24HourFormat),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 72.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!settings.is24HourFormat) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = TimeFormatting.formatAmPm(localTime, settings.language),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.accent,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                    }
                }
                Text(
                    text = String.format(
                        java.util.Locale.US,
                        ":%02d",
                        localTime.second
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = tokens.secondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = TimeFormatting.formatDateHeading(localTime, settings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${deviceZone.id} · ${TimeFormatting.formatOffsetLabel(deviceZone, nowInstant)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText
                )
            }
        }

        // Next Upcoming Alarm Card
        GlassCard(onClick = onOpenAlarms) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.next_alarm_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.secondaryText
                    )
                }
                if (nextAlarm != null) {
                    val countdown = TimeFormatting.formatCountdown(
                        Duration.ofMillis((nextAlarm.second - nowInstant.toEpochMilli()).coerceAtLeast(0L)),
                        settings.language
                    )
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accent
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (nextAlarm != null) {
                val (alarm, _) = nextAlarm
                val (timeStr, suffix) = TimeFormatting.formatHourMinute(
                    alarm.hour,
                    alarm.minute,
                    settings.is24HourFormat
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 34.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (suffix.isNotEmpty()) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = suffix,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.secondaryText,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                val labelText = alarm.label.ifBlank { stringResource(R.string.app_name) }
                Text(
                    text = "$labelText · ${TimeFormatting.formatRepeatSummary(alarm.repeatDaysBitmask, settings.language)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = stringResource(R.string.no_upcoming_alarm),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Myanmar Standard Time Card (UTC+6:30)
        GlassCard(onClick = onOpenWorldClock) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.myanmar_time_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Asia/Yangon · UTC+6:30",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryText
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = TimeFormatting.formatClock(myanmarTime, settings.is24HourFormat),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!settings.is24HourFormat) {
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = TimeFormatting.formatAmPm(myanmarTime, settings.language),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accent,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }
        }

        // Daily Motivation Quote Preview Card
        GlassCard(onClick = onOpenMotivation) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.daily_spark),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.secondaryText
                    )
                }
                Text(
                    text = stringResource(R.string.open_motivation),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = dailyQuote?.text ?: stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!dailyQuote?.author.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "— ${dailyQuote?.author}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText
                )
            }
        }
    }
}
