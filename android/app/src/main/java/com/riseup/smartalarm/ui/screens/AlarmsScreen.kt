package com.riseup.smartalarm.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.theme.LocalGlassTokens

@Composable
fun AlarmsScreen(
    settings: UserSettings,
    alarms: List<AlarmEntity>,
    quotes: List<MotivationQuoteEntity>,
    sounds: List<SoundItemEntity>,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.alarms_title),
            subtitle = "${alarms.count { it.isEnabled }} active · ${alarms.size} total",
            trailing = {
                FloatingActionButton(
                    onClick = {
                        editingAlarm = null
                        showEditor = true
                    },
                    shape = CircleShape,
                    containerColor = tokens.accent,
                    contentColor = Color.White,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_alarm)
                    )
                }
            }
        )

        if (alarms.isEmpty()) {
            GlassCard(
                modifier = Modifier.padding(top = 16.dp),
                onClick = {
                    editingAlarm = null
                    showEditor = true
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.no_alarms_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.no_alarms_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.secondaryText
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRowCard(
                        alarm = alarm,
                        settings = settings,
                        linkedQuote = quotes.firstOrNull { it.id == alarm.motivationQuoteId },
                        onClick = {
                            editingAlarm = alarm
                            showEditor = true
                        },
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                        onDelete = { onDeleteAlarm(alarm) }
                    )
                }
            }
        }
    }

    if (showEditor) {
        AlarmEditorDialog(
            initialAlarm = editingAlarm,
            settings = settings,
            quotes = quotes,
            sounds = sounds,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveAlarm(updated)
                showEditor = false
            }
        )
    }
}

@Composable
private fun AlarmRowCard(
    alarm: AlarmEntity,
    settings: UserSettings,
    linkedQuote: MotivationQuoteEntity?,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val (timeStr, suffix) = TimeFormatting.formatHourMinute(
        alarm.hour,
        alarm.minute,
        settings.is24HourFormat
    )
    val contentAlpha = if (alarm.isEnabled) 1f else 0.55f

    GlassCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 36.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = contentAlpha)
                    )
                    if (suffix.isNotEmpty()) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = suffix,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.accent.copy(alpha = contentAlpha),
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        if (alarm.label.isNotBlank()) {
                            append(alarm.label)
                            append(" · ")
                        }
                        append(TimeFormatting.formatRepeatSummary(alarm.repeatDaysBitmask, settings.language))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.secondaryText.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (linkedQuote != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = linkedQuote.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_alarm),
                        tint = tokens.secondaryText
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = tokens.accent
                    )
                )
            }
        }
    }
}
