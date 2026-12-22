package com.riseup.smartalarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import java.time.DayOfWeek
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorDialog(
    initialAlarm: AlarmEntity?,
    settings: UserSettings,
    quotes: List<MotivationQuoteEntity>,
    sounds: List<SoundItemEntity>,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onOpenSoundSettings: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultTime = remember { LocalTime.now().plusHours(1) }

    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: defaultTime.hour) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: 0) }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var repeatMask by remember { mutableIntStateOf(initialAlarm?.repeatDaysBitmask ?: 0) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: settings.vibrationEnabled) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: settings.defaultSnoozeMinutes) }
    var selectedSoundUri by remember { mutableStateOf(initialAlarm?.soundUri ?: settings.defaultSoundUri) }
    var selectedSoundName by remember { mutableStateOf(initialAlarm?.soundName ?: settings.defaultSoundName) }
    var selectedQuoteId by remember { mutableStateOf<Long?>(initialAlarm?.motivationQuoteId ?: quotes.firstOrNull()?.id) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isDark) Color(0xFF0E1118) else Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = tokens.secondaryText)
                }
                Text(
                    text = stringResource(if (initialAlarm == null) R.string.add_alarm else R.string.edit_alarm),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = {
                        val saved = AlarmEntity(
                            id = initialAlarm?.id ?: 0L,
                            hour = hour,
                            minute = minute,
                            label = label.trim(),
                            repeatDaysBitmask = repeatMask,
                            isEnabled = true,
                            vibrate = vibrate,
                            snoozeMinutes = snoozeMinutes,
                            soundUri = selectedSoundUri,
                            soundName = selectedSoundName,
                            motivationQuoteId = selectedQuoteId
                        )
                        onSave(saved)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(stringResource(R.string.save), color = Color.White)
                }
            }

            // Hour / Minute Picker Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeStepper(
                    value = hour,
                    label = "HH",
                    onDecrement = { hour = (hour + 23) % 24 },
                    onIncrement = { hour = (hour + 1) % 24 }
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                    color = tokens.accent,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                TimeStepper(
                    value = minute,
                    label = "MM",
                    onDecrement = { minute = (minute + 59) % 60 },
                    onIncrement = { minute = (minute + 1) % 60 }
                )
            }

            // Label Input
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.alarm_label_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )

            // Repeat Weekdays Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${stringResource(R.string.repeat_days)} · ${TimeFormatting.formatRepeatSummary(repeatMask, settings.language)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val selected = AlarmScheduleCalculator.isDaySelected(repeatMask, day)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (selected) tokens.accent else tokens.cardFill)
                                .border(
                                    1.dp,
                                    if (selected) tokens.accent else tokens.cardBorder,
                                    CircleShape
                                )
                                .clickable {
                                    repeatMask = AlarmScheduleCalculator.toggleDay(repeatMask, day)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = TimeFormatting.formatShortDay(day, settings.language),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Snooze Duration Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${stringResource(R.string.snooze_duration)} · ${snoozeMinutes} min",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.secondaryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 9, 10, 15).forEach { mins ->
                        val selected = snoozeMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) tokens.accent else tokens.cardFill)
                                .border(1.dp, if (selected) tokens.accent else tokens.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { snoozeMinutes = mins },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Custom Alarm Audio Picker (user-imported files only)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.alarm_sound),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.secondaryText
                    )
                    TextButton(onClick = onOpenSoundSettings) {
                        Text(stringResource(R.string.open_sound_settings), color = tokens.accent)
                    }
                }
                if (sounds.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.cardFill)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSoundSettings)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.no_custom_sound_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText
                        )
                    }
                } else {
                    sounds.forEach { sound ->
                        val selected = sound.uri == selectedSoundUri
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tokens.accentSoft else tokens.cardFill)
                                .border(1.dp, if (selected) tokens.accent else tokens.cardBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedSoundUri = sound.uri
                                    selectedSoundName = sound.title
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sound.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Text(
                                    text = stringResource(R.string.selected_default),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                }
            }

            // Motivation Quote Selector
            if (quotes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.motivation_message),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.secondaryText
                    )
                    quotes.take(5).forEach { quote ->
                        val selected = quote.id == selectedQuoteId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tokens.accentSoft else tokens.cardFill)
                                .border(1.dp, if (selected) tokens.accent else tokens.cardBorder, RoundedCornerShape(14.dp))
                                .clickable { selectedQuoteId = quote.id }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quote.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Vibration Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vibrate_with_alarm),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Switch(
                    checked = vibrate,
                    onCheckedChange = { vibrate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = tokens.accent
                    )
                )
            }
        }
    }
}

@Composable
private fun TimeStepper(
    value: Int,
    label: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = onIncrement) {
            Text("+", style = MaterialTheme.typography.headlineMedium, color = tokens.accent)
        }
        Text(
            text = String.format(java.util.Locale.US, "%02d", value),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 48.sp,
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
        TextButton(onClick = onDecrement) {
            Text("−", style = MaterialTheme.typography.headlineMedium, color = tokens.accent)
        }
    }
}
