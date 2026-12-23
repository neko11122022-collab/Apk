package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.LiquidGlassSwitch
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.StatusError
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

@Composable
fun AlarmsScreen(
    settings: UserSettings,
    alarms: List<AlarmEntity>,
    quotes: List<MotivationQuoteEntity>,
    sounds: List<SoundItemEntity>,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onOpenMotivation: () -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var expandedAlarmId by remember { mutableStateOf<Long?>(null) }
    var nowInstant by remember { mutableStateOf(Instant.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowInstant = Instant.now()
            delay(30_000L)
        }
    }

    val nextAlarm = remember(alarms, nowInstant) {
        alarms.filter { it.isEnabled && it.nextTriggerMillis > nowInstant.toEpochMilli() }
            .minByOrNull { it.nextTriggerMillis }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.alarms_title),
            subtitle = if (nextAlarm != null) {
                val (hm, suf) = TimeFormatting.formatHourMinute(
                    nextAlarm.hour,
                    nextAlarm.minute,
                    settings.is24HourFormat
                )
                val diff = TimeFormatting.formatCountdown(
                    Duration.between(nowInstant, Instant.ofEpochMilli(nextAlarm.nextTriggerMillis)),
                    settings.language
                )
                "${stringResource(R.string.next_alarm_label)}: $hm ${suf.trim()} · $diff"
            } else {
                stringResource(R.string.no_upcoming_alarm)
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    // Tactile luminous Add Alarm capsule button
                    val addRotation by animateFloatAsState(
                        targetValue = if (showEditor) 45f else 0f,
                        animationSpec = RiseUpMotion.GentleBounce,
                        label = "add_alarm_rot"
                    )
                    val addInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                ambientColor = ElectricBlue.copy(alpha = 0.4f),
                                spotColor = ElectricBlue.copy(alpha = 0.45f)
                            )
                            .liquidTouchPhysics(
                                pressedScale = 0.87f,
                                enableTilt = false,
                                enableSpecular = true,
                                enableHaptic = true,
                                shape = CircleShape
                            )
                            .background(
                                Brush.verticalGradient(listOf(ElectricBlueBright, tokens.accent))
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable(
                                interactionSource = addInteraction,
                                indication = null
                            ) {
                                editingAlarm = null
                                showEditor = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_alarm),
                            tint = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = addRotation }
                        )
                    }
                }
            }
        )

        // Quick links preserving Motivation & Morning Routine without adding extra bottom tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 18.dp,
                padding = 12.dp,
                onClick = onOpenMotivation
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.open_motivation),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 18.dp,
                padding = 12.dp,
                onClick = onOpenRoutine
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.routine_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (alarms.isEmpty()) {
            GlassCard(
                modifier = Modifier.padding(top = 8.dp),
                accentHighlight = true,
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
                contentPadding = PaddingValues(bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    val isExpanded = expandedAlarmId == alarm.id
                    AlarmRowCard(
                        alarm = alarm,
                        isExpanded = isExpanded,
                        settings = settings,
                        linkedQuote = quotes.firstOrNull { it.id == alarm.motivationQuoteId },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(240),
                            placementSpec = RiseUpMotion.PageOffset,
                            fadeOutSpec = tween(180)
                        ),
                        onClick = {
                            expandedAlarmId = if (isExpanded) null else alarm.id
                        },
                        onEdit = {
                            editingAlarm = alarm
                            showEditor = true
                        },
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                        onDelete = {
                            if (expandedAlarmId == alarm.id) expandedAlarmId = null
                            onDeleteAlarm(alarm)
                        }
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
            },
            onOpenSoundSettings = {
                showEditor = false
                onOpenSettings()
            }
        )
    }
}

@Composable
private fun AlarmRowCard(
    alarm: AlarmEntity,
    isExpanded: Boolean,
    settings: UserSettings,
    linkedQuote: MotivationQuoteEntity?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val (timeStr, suffix) = TimeFormatting.formatHourMinute(
        alarm.hour,
        alarm.minute,
        settings.is24HourFormat
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (alarm.isEnabled) 1f else 0.52f,
        animationSpec = RiseUpMotion.FastFade,
        label = "alarm_alpha"
    )
    val timeColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onBackground.copy(alpha = contentAlpha),
        animationSpec = RiseUpMotion.SoftColor,
        label = "alarm_time_color"
    )

    GlassCard(
        modifier = modifier,
        accentHighlight = isExpanded || alarm.isEnabled,
        elevated = isExpanded,
        onClick = onClick
    ) {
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
                            fontSize = 38.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = timeColor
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
                        if (alarm.soundName.isNotBlank() && alarm.soundUri.isNotBlank()) {
                            append(" · ")
                            append(alarm.soundName)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.secondaryText.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (linkedQuote != null && !isExpanded) {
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

            LiquidGlassSwitch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle
            )
        }

        // Smooth morphing expansion panel with alarm actions
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(animationSpec = tween(260)) + fadeIn(tween(220)),
            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = tokens.divider)
                if (linkedQuote != null) {
                    Text(
                        text = "“${linkedQuote.text}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accent
                    )
                }
                Text(
                    text = "${stringResource(R.string.snooze_duration)}: ${alarm.snoozeMinutes} min" +
                        if (alarm.vibrate) " · ${stringResource(R.string.vibration)}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onEdit,
                        isPrimary = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.edit_alarm), style = MaterialTheme.typography.labelLarge)
                    }
                    LiquidGlassButton(
                        onClick = onDelete,
                        isPrimary = false,
                        contentColor = StatusError,
                        modifier = Modifier.height(42.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete_alarm), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
