package com.riseup.smartalarm.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.alarm.PermissionHelper
import com.riseup.smartalarm.alarm.PermissionStatus
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.media.AudioProcessor
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.components.SegmentedControl
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.LiquidGlassSwitch
import com.riseup.smartalarm.ui.motion.LiquidPlayPauseIcon
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.StatusSuccess
import com.riseup.smartalarm.ui.theme.StatusWarning

@Composable
fun SettingsScreen(
    settings: UserSettings,
    sounds: List<SoundItemEntity>,
    permissionStatus: PermissionStatus,
    previewActiveUri: String?,
    previewIsPlaying: Boolean,
    previewPositionMs: Long,
    previewDurationMs: Long,
    audioProcessing: Boolean,
    audioProgress: Float,
    audioError: String?,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    on24HourChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPlayPausePreview: (String) -> Unit,
    onPlayRegionPreview: (String, Long, Long) -> Unit,
    onPausePreview: () -> Unit,
    onStopPreview: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSetDefaultSound: (SoundItemEntity) -> Unit,
    onDeleteSound: (SoundItemEntity) -> Unit,
    onImportDirectAudio: (Uri, String) -> Unit,
    onSaveTrimmedMp3: (Uri, String, Long, Long) -> Unit,
    onClearAudioError: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var editorRequest by remember { mutableStateOf<AudioEditorRequest?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    // Collapsible sections with smooth spring morphing
    var generalExpanded by remember { mutableStateOf(true) }
    var soundExpanded by remember { mutableStateOf(true) }
    var permissionsExpanded by remember { mutableStateOf(true) }
    var aboutExpanded by remember { mutableStateOf(true) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = AudioProcessor.resolveDisplayName(context, uri)
            if (AudioProcessor.isMp4Video(context, uri, name)) {
                onClearAudioError()
                editorRequest = AudioEditorRequest(uri, name, isMp4Conversion = true)
            } else {
                onImportDirectAudio(uri, name)
            }
        }
    }

    val mp4Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = AudioProcessor.resolveDisplayName(context, uri)
            onClearAudioError()
            editorRequest = AudioEditorRequest(uri, name, isMp4Conversion = true)
        }
    }

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.1.0"
        }.getOrDefault("1.1.0")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.settings_title),
                onBack = onBack
            )
        }

        // ---- GENERAL SECTION ----
        item {
            CollapsibleSectionHeading(
                text = stringResource(R.string.section_general),
                expanded = generalExpanded,
                onToggle = { generalExpanded = !generalExpanded }
            )
        }

        item {
            AnimatedVisibility(
                visible = generalExpanded,
                enter = expandVertically(animationSpec = tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
            ) {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.language), style = MaterialTheme.typography.labelLarge, color = tokens.secondaryText)
                            SegmentedControl(
                                options = listOf("English", "မြန်မာ"),
                                selectedIndex = if (settings.language == "my") 1 else 0,
                                onSelect = { idx -> onLanguageChange(if (idx == 1) "my" else "en") }
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.labelLarge, color = tokens.secondaryText)
                            SegmentedControl(
                                options = listOf(stringResource(R.string.dark_mode), stringResource(R.string.light_mode)),
                                selectedIndex = if (settings.isDarkMode) 0 else 1,
                                onSelect = { idx -> onDarkModeChange(idx == 0) }
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.time_format), style = MaterialTheme.typography.labelLarge, color = tokens.secondaryText)
                            SegmentedControl(
                                options = listOf(stringResource(R.string.format_12h), stringResource(R.string.format_24h)),
                                selectedIndex = if (settings.is24HourFormat) 1 else 0,
                                onSelect = { idx -> on24HourChange(idx == 1) }
                            )
                        }
                        SettingsToggleRow(
                            label = stringResource(R.string.haptic_feedback),
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange
                        )
                        SettingsToggleRow(
                            label = stringResource(R.string.vibration),
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onVibrationChange
                        )
                        SettingsToggleRow(
                            label = stringResource(R.string.notifications),
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onNotificationsChange
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.alarm_volume), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                                Text("${(settings.alarmVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = tokens.accent)
                            }
                            Slider(
                                value = settings.alarmVolume,
                                onValueChange = onVolumeChange,
                                valueRange = 0.1f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                            )
                        }
                    }
                }
            }
        }

        // ---- ALARM SOUND & AUDIO EDITOR SECTION (CUSTOM USER FILES ONLY) ----
        item {
            CollapsibleSectionHeading(
                text = stringResource(R.string.section_alarm_sound),
                expanded = soundExpanded,
                onToggle = { soundExpanded = !soundExpanded }
            )
        }

        item {
            AnimatedVisibility(
                visible = soundExpanded,
                enter = expandVertically(animationSpec = tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = {
                                audioPicker.launch(
                                    arrayOf(
                                        "audio/mpeg",
                                        "audio/mp4",
                                        "audio/x-m4a",
                                        "audio/wav",
                                        "audio/x-wav",
                                        "audio/aac",
                                        "video/mp4",
                                        "audio/*"
                                    )
                                )
                            },
                            isPrimary = true,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.import_audio), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        LiquidGlassButton(
                            onClick = { mp4Picker.launch(arrayOf("video/mp4")) },
                            isPrimary = false,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.import_mp4), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (sounds.isEmpty()) {
                        GlassCard {
                            Text(
                                text = stringResource(R.string.no_custom_sound_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.secondaryText
                            )
                        }
                    } else {
                        sounds.forEach { sound ->
                            val isSelectedDefault = settings.defaultSoundUri == sound.uri
                            val isActive = previewActiveUri == sound.uri
                            GlassCard(
                                padding = 14.dp,
                                accentHighlight = isSelectedDefault || isActive
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sound.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = sound.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isSelectedDefault) {
                                                Text(
                                                    text = stringResource(R.string.selected_default),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = tokens.accent,
                                                    modifier = Modifier.padding(end = 6.dp)
                                                )
                                            } else {
                                                TextButton(onClick = { onSetDefaultSound(sound) }) {
                                                    Text(stringResource(R.string.set_default), color = tokens.accent)
                                                }
                                            }
                                            LiquidGlassIconButton(
                                                onClick = {
                                                    onClearAudioError()
                                                    editorRequest = AudioEditorRequest(
                                                        sourceUri = Uri.parse(sound.uri),
                                                        suggestedName = sound.title,
                                                        isMp4Conversion = false
                                                    )
                                                },
                                                size = 36.dp
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCut,
                                                    contentDescription = stringResource(R.string.edit_trim),
                                                    tint = tokens.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            LiquidGlassIconButton(
                                                onClick = { onDeleteSound(sound) },
                                                size = 36.dp
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.delete_alarm),
                                                    tint = tokens.secondaryText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .liquidTouchPhysics(
                                                    pressedScale = 0.88f,
                                                    enableTilt = false,
                                                    enableSpecular = true,
                                                    enableHaptic = true,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .background(tokens.accentSoft)
                                                .clickable { onPlayPausePreview(sound.uri) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LiquidPlayPauseIcon(
                                                isPlaying = isActive && previewIsPlaying,
                                                tint = tokens.accent
                                            )
                                        }
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .liquidTouchPhysics(
                                                        pressedScale = 0.88f,
                                                        enableTilt = false,
                                                        enableSpecular = true,
                                                        enableHaptic = true,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .background(tokens.cardFill)
                                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(12.dp))
                                                    .clickable(onClick = onStopPreview),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Stop,
                                                    contentDescription = stringResource(R.string.stop_preview),
                                                    tint = MaterialTheme.colorScheme.onBackground,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Slider(
                                                value = previewPositionMs.toFloat().coerceIn(0f, previewDurationMs.coerceAtLeast(1L).toFloat()),
                                                onValueChange = { onSeekPreview(it.toLong()) },
                                                valueRange = 0f..previewDurationMs.coerceAtLeast(1L).toFloat(),
                                                colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent),
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.preview),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- ANDROID PERMISSIONS ----
        item {
            CollapsibleSectionHeading(
                text = stringResource(R.string.permissions_title),
                expanded = permissionsExpanded,
                onToggle = { permissionsExpanded = !permissionsExpanded }
            )
        }

        item {
            AnimatedVisibility(
                visible = permissionsExpanded,
                enter = expandVertically(animationSpec = tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
            ) {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRow(
                            title = stringResource(R.string.perm_exact_alarm),
                            desc = stringResource(R.string.perm_exact_alarm_desc),
                            granted = permissionStatus.canScheduleExactAlarms,
                            onGrant = { PermissionHelper.openExactAlarmSettings(context) }
                        )
                        PermissionRow(
                            title = stringResource(R.string.perm_notifications),
                            desc = stringResource(R.string.perm_notifications_desc),
                            granted = permissionStatus.notificationsGranted,
                            onGrant = onRequestNotificationPermission
                        )
                        PermissionRow(
                            title = stringResource(R.string.perm_full_screen),
                            desc = stringResource(R.string.perm_full_screen_desc),
                            granted = permissionStatus.canUseFullScreenIntent,
                            onGrant = { PermissionHelper.openFullScreenIntentSettings(context) }
                        )
                        PermissionRow(
                            title = stringResource(R.string.perm_battery),
                            desc = stringResource(R.string.perm_battery_desc),
                            granted = permissionStatus.ignoringBatteryOptimizations,
                            onGrant = { PermissionHelper.openBatteryOptimizationSettings(context) }
                        )
                    }
                }
            }
        }

        // ---- ABOUT SECTION ----
        item {
            CollapsibleSectionHeading(
                text = stringResource(R.string.section_about),
                expanded = aboutExpanded,
                onToggle = { aboutExpanded = !aboutExpanded }
            )
        }

        item {
            AnimatedVisibility(
                visible = aboutExpanded,
                enter = expandVertically(animationSpec = tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
            ) {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.size(10.dp))
                                Column {
                                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodySmall, color = tokens.secondaryText)
                                }
                            }
                            Text(
                                text = "${stringResource(R.string.version_label)} $versionName",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accent
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidTouchPhysics(
                                    pressedScale = 0.97f,
                                    enableTilt = false,
                                    enableSpecular = true,
                                    enableHaptic = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { showPrivacyDialog = true }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = tokens.secondaryText, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(stringResource(R.string.privacy_policy), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }
    }

    editorRequest?.let { req ->
        AudioEditorSheet(
            request = req,
            isPlayingPreview = previewActiveUri == req.sourceUri.toString() && previewIsPlaying,
            previewPositionMs = previewPositionMs,
            isProcessing = audioProcessing,
            processingProgress = audioProgress,
            errorMessage = audioError,
            onPlaySelection = onPlayRegionPreview,
            onPausePreview = onPausePreview,
            onStopPreview = onStopPreview,
            onSaveTrimmedMp3 = { srcUri, name, sMs, eMs ->
                onSaveTrimmedMp3(srcUri, name, sMs, eMs)
            },
            onDismiss = {
                if (!audioProcessing) {
                    editorRequest = null
                    onClearAudioError()
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = if (tokens.isDark) Color(0xF0121621) else Color.White,
            title = { Text(stringResource(R.string.privacy_policy)) },
            text = { Text(stringResource(R.string.privacy_policy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.save))
                }
            }
        )
    }
}

@Composable
private fun CollapsibleSectionHeading(
    text: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = RiseUpMotion.MorphFloat,
        label = "section_chevron"
    )
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle
            )
            .padding(top = 6.dp, start = 4.dp, end = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = tokens.accent
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevronRotation }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    desc: String,
    granted: Boolean,
    onGrant: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = tokens.secondaryText)
        }
        if (granted) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(StatusSuccess.copy(alpha = 0.16f))
                    .border(1.dp, StatusSuccess.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(stringResource(R.string.status_granted), style = MaterialTheme.typography.labelMedium, color = StatusSuccess)
            }
        } else {
            LiquidGlassButton(
                onClick = onGrant,
                isPrimary = false,
                contentColor = StatusWarning,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.grant), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
