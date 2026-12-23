package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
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

@Composable
fun RoutineScreen(
    settings: UserSettings,
    tasks: List<RoutineTaskEntity>,
    completedTaskIds: List<Long>,
    onBack: (() -> Unit)? = null,
    onAddTask: (title: String, reminderEnabled: Boolean, hour: Int, minute: Int) -> Unit,
    onToggleCompleted: (taskId: Long, completed: Boolean) -> Unit,
    onDeleteTask: (RoutineTaskEntity) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var showAddDialog by remember { mutableStateOf(false) }

    val completedCount = tasks.count { completedTaskIds.contains(it.id) }
    val rawProgress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = RiseUpMotion.ProgressRing,
        label = "routine_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.routine_title),
            subtitle = "$completedCount / ${tasks.size} completed today",
            onBack = onBack,
            trailing = {
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = ElectricBlue.copy(alpha = 0.4f),
                            spotColor = ElectricBlue.copy(alpha = 0.4f)
                        )
                        .liquidTouchPhysics(
                            pressedScale = 0.87f,
                            enableTilt = false,
                            enableSpecular = true,
                            enableHaptic = true,
                            shape = CircleShape
                        )
                        .background(Brush.verticalGradient(listOf(ElectricBlueBright, tokens.accent)))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { showAddDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_task), tint = Color.White)
                }
            }
        )

        GlassCard(accentHighlight = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.daily_progress),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = tokens.accent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = tokens.accent,
                trackColor = tokens.cardBorder
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (tasks.isEmpty()) {
            GlassCard(onClick = { showAddDialog = true }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.no_tasks_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.no_tasks_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.secondaryText
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    val done = completedTaskIds.contains(task.id)
                    val checkScale by animateFloatAsState(
                        targetValue = if (done) 1.12f else 1f,
                        animationSpec = RiseUpMotion.GentleBounce,
                        label = "task_check_scale"
                    )
                    GlassCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = RiseUpMotion.PageOffset,
                            fadeOutSpec = tween(160)
                        ),
                        accentHighlight = done,
                        onClick = { onToggleCompleted(task.id, !done) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (done) "Completed" else "Incomplete",
                                    tint = if (done) tokens.accent else tokens.secondaryText,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer {
                                            scaleX = checkScale
                                            scaleY = checkScale
                                        }
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                                Column {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (done) 0.55f else 1f)
                                    )
                                    if (task.reminderEnabled) {
                                        val (t, s) = TimeFormatting.formatHourMinute(
                                            task.reminderHour,
                                            task.reminderMinute,
                                            settings.is24HourFormat
                                        )
                                        Text(
                                            text = "Reminder · $t $s".trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.accent
                                        )
                                    }
                                }
                            }
                            LiquidGlassIconButton(onClick = { onDeleteTask(task) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete_alarm),
                                    tint = tokens.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var reminderEnabled by remember { mutableStateOf(false) }
        var hour by remember { mutableIntStateOf(7) }
        var minute by remember { mutableIntStateOf(0) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = if (tokens.isDark) Color(0xF0121621) else Color.White,
            title = { Text(stringResource(R.string.add_task)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.task_title_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.task_reminder_time))
                        LiquidGlassSwitch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }
                    AnimatedVisibility(
                        visible = reminderEnabled,
                        enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(200)),
                        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(150))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("−") }
                            Text(
                                text = String.format(java.util.Locale.US, "%02d:%02d", hour, minute),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                            )
                            TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+h") }
                            TextButton(onClick = { minute = (minute + 15) % 60 }) { Text("+15m") }
                        }
                    }
                }
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddTask(title, reminderEnabled, hour, minute)
                            showAddDialog = false
                        }
                    },
                    isPrimary = true,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
