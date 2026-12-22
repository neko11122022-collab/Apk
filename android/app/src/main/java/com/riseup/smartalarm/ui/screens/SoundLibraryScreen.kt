package com.riseup.smartalarm.ui.screens

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.theme.LocalGlassTokens

@Composable
fun SoundLibraryScreen(
    settings: UserSettings,
    sounds: List<SoundItemEntity>,
    previewingUri: String?,
    onTogglePreview: (String) -> Unit,
    onSelectDefault: (SoundItemEntity) -> Unit,
    onImportAudio: (uri: String, title: String) -> Unit,
    onDeleteImported: (SoundItemEntity) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onTestVibration: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "Custom Alarm Audio"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                }
            }
            onImportAudio(uri.toString(), displayName.substringBeforeLast("."))
        }
    }

    val builtIn = sounds.filter { it.isBuiltIn }
    val imported = sounds.filter { !it.isBuiltIn }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.sounds_title),
            subtitle = settings.defaultSoundName
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.import_audio), color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onTestVibration,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.vibration_test), maxLines = 1)
                    }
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
                            text = stringResource(R.string.vibration),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Switch(
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onToggleVibration,
                            colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent)
                        )
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.built_in_sounds),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.secondaryText,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(builtIn, key = { it.uri }) { sound ->
                SoundRow(
                    sound = sound,
                    isSelected = sound.uri == settings.defaultSoundUri,
                    isPreviewing = sound.uri == previewingUri,
                    onPreview = { onTogglePreview(sound.uri) },
                    onSelect = { onSelectDefault(sound) },
                    onDelete = null
                )
            }

            if (imported.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.imported_sounds),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.secondaryText
                    )
                }
                items(imported, key = { it.uri }) { sound ->
                    SoundRow(
                        sound = sound,
                        isSelected = sound.uri == settings.defaultSoundUri,
                        isPreviewing = sound.uri == previewingUri,
                        onPreview = { onTogglePreview(sound.uri) },
                        onSelect = { onSelectDefault(sound) },
                        onDelete = { onDeleteImported(sound) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundRow(
    sound: SoundItemEntity,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onPreview: () -> Unit,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val tokens = LocalGlassTokens.current
    GlassCard(onClick = onSelect) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onPreview) {
                    Icon(
                        imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (isPreviewing) R.string.stop_preview else R.string.preview),
                        tint = tokens.accent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sound.title,
                        style = MaterialTheme.typography.titleSmall,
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
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (isSelected) R.string.selected_default else R.string.set_default),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) tokens.accent else tokens.secondaryText,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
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
