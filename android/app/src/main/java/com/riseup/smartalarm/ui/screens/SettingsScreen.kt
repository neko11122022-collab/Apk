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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.alarm.PermissionHelper
import com.riseup.smartalarm.alarm.PermissionStatus
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.components.SegmentedControl
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.StatusSuccess
import com.riseup.smartalarm.ui.theme.StatusWarning

@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissionStatus: PermissionStatus,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    on24HourChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTestVolume: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.settings_title),
            subtitle = "com.riseup.smartalarm · v1.0.0"
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard {
                    Text(
                        text = stringResource(R.string.language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedControl(
                        options = listOf("English", "မြန်မာ"),
                        selectedIndex = if (settings.language == "my") 1 else 0,
                        onSelect = { idx -> onLanguageChange(if (idx == 1) "my" else "en") }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.appearance),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedControl(
                        options = listOf(
                            stringResource(R.string.dark_mode),
                            stringResource(R.string.light_mode)
                        ),
                        selectedIndex = if (settings.isDarkMode) 0 else 1,
                        onSelect = { idx -> onDarkModeChange(idx == 0) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.time_format),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedControl(
                        options = listOf(
                            stringResource(R.string.format_12h),
                            stringResource(R.string.format_24h)
                        ),
                        selectedIndex = if (settings.is24HourFormat) 1 else 0,
                        onSelect = { idx -> on24HourChange(idx == 1) }
                    )
                }
            }

            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.alarm_volume),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = onTestVolume) {
                            Text(stringResource(R.string.test_volume), color = tokens.accent)
                        }
                    }
                    Slider(
                        value = settings.alarmVolume,
                        onValueChange = onVolumeChange,
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.accent,
                            activeTrackColor = tokens.accent
                        )
                    )
                    HorizontalDivider(color = tokens.divider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsSwitchRow(
                        title = stringResource(R.string.vibration),
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onVibrationChange
                    )
                    HorizontalDivider(color = tokens.divider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsSwitchRow(
                        title = stringResource(R.string.notifications),
                        checked = settings.notificationsEnabled,
                        onCheckedChange = onNotificationsChange
                    )
                }
            }

            item {
                GlassCard {
                    Text(
                        text = stringResource(R.string.permissions_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PermissionRow(
                        title = stringResource(R.string.perm_exact_alarm),
                        description = stringResource(R.string.perm_exact_alarm_desc),
                        granted = permissionStatus.canScheduleExactAlarms,
                        onAction = { PermissionHelper.openExactAlarmSettings(context) }
                    )
                    HorizontalDivider(color = tokens.divider, modifier = Modifier.padding(vertical = 10.dp))
                    PermissionRow(
                        title = stringResource(R.string.perm_notifications),
                        description = stringResource(R.string.perm_notifications_desc),
                        granted = permissionStatus.notificationsGranted,
                        onAction = {
                            onRequestNotificationPermission()
                            PermissionHelper.openNotificationSettings(context)
                        }
                    )
                    HorizontalDivider(color = tokens.divider, modifier = Modifier.padding(vertical = 10.dp))
                    PermissionRow(
                        title = stringResource(R.string.perm_full_screen),
                        description = stringResource(R.string.perm_full_screen_desc),
                        granted = permissionStatus.canUseFullScreenIntent,
                        onAction = { PermissionHelper.openFullScreenIntentSettings(context) }
                    )
                    HorizontalDivider(color = tokens.divider, modifier = Modifier.padding(vertical = 10.dp))
                    PermissionRow(
                        title = stringResource(R.string.perm_battery),
                        description = stringResource(R.string.perm_battery_desc),
                        granted = permissionStatus.ignoringBatteryOptimizations,
                        onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.accent
            )
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.secondaryText
            )
        }
        if (granted) {
            Text(
                text = stringResource(R.string.status_granted),
                style = MaterialTheme.typography.labelLarge,
                color = StatusSuccess,
                modifier = Modifier.padding(start = 10.dp)
            )
        } else {
            TextButton(onClick = onAction) {
                Text(
                    text = stringResource(R.string.grant),
                    color = StatusWarning
                )
            }
        }
    }
}
