package com.riseup.smartalarm.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.media.AudioWaveformExtractor
import com.riseup.smartalarm.media.WaveformData
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidPlayPauseIcon
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.StatusError
import java.util.Locale

data class AudioEditorRequest(
    val sourceUri: Uri,
    val suggestedName: String,
    val isMp4Conversion: Boolean
)

/**
 * Interactive Liquid Glass waveform editor and MP4-to-MP3 trimming sheet.
 * Strictly visual/interaction layer — audio decoding & MP3 encoding pipelines remain unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEditorSheet(
    request: AudioEditorRequest,
    isPlayingPreview: Boolean,
    previewPositionMs: Long,
    isProcessing: Boolean,
    processingProgress: Float,
    errorMessage: String?,
    onPlaySelection: (uri: String, startMs: Long, endMs: Long) -> Unit,
    onPausePreview: () -> Unit,
    onStopPreview: () -> Unit,
    onSaveTrimmedMp3: (sourceUri: Uri, outputName: String, startMs: Long, endMs: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var waveform by remember(request.sourceUri) { mutableStateOf<WaveformData?>(null) }
    var loadError by remember(request.sourceUri) { mutableStateOf<String?>(null) }
    var isLoadingWaveform by remember(request.sourceUri) { mutableStateOf(true) }
    var rangeStart by remember(request.sourceUri) { mutableFloatStateOf(0f) }
    var rangeEnd by remember(request.sourceUri) { mutableFloatStateOf(1f) }
    var outputName by remember(request.sourceUri) { mutableStateOf(request.suggestedName.substringBeforeLast('.')) }

    LaunchedEffect(request.sourceUri) {
        isLoadingWaveform = true
        loadError = null
        val result = AudioWaveformExtractor.extractWaveform(context, request.sourceUri, barCount = 96)
        result.onSuccess { data ->
            waveform = data
            rangeStart = 0f
            // Keep default selection manageable if video/track is long (first 30s)
            rangeEnd = if (data.durationMs > 30_000L) {
                (30_000f / data.durationMs.toFloat()).coerceIn(0.15f, 1f)
            } else 1f
        }.onFailure { err ->
            loadError = err.message ?: "Unsupported audio format."
        }
        isLoadingWaveform = false
    }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    val durationMs = waveform?.durationMs ?: 0L
    val startMs = (rangeStart * durationMs).toLong()
    val endMs = (rangeEnd * durationMs).toLong().coerceAtLeast(startMs + 500L).coerceAtMost(durationMs.coerceAtLeast(500L))

    val rawPlayheadRatio = if (durationMs > 0L) {
        (previewPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val smoothPlayheadRatio by animateFloatAsState(
        targetValue = rawPlayheadRatio,
        animationSpec = tween(durationMillis = 120),
        label = "editor_playhead"
    )
    val smoothConversionProgress by animateFloatAsState(
        targetValue = processingProgress.coerceIn(0f, 1f),
        animationSpec = RiseUpMotion.ProgressRing,
        label = "editor_conversion_progress"
    )

    ModalBottomSheet(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = if (tokens.isDark) Color(0xF210141E) else Color(0xFAFFFFFF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 690.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tokens.accent
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (request.isMp4Conversion) {
                            stringResource(R.string.import_mp4)
                        } else {
                            stringResource(R.string.audio_editor_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(onClick = onDismiss, enabled = !isProcessing) {
                    Text(stringResource(R.string.cancel), color = tokens.secondaryText)
                }
            }

            OutlinedTextField(
                value = outputName,
                onValueChange = { outputName = it },
                label = { Text(stringResource(R.string.output_name_hint)) },
                singleLine = true,
                enabled = !isProcessing,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Real Decoded Waveform Visualization with Liquid Glass highlight & smooth playhead
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(134.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (tokens.isDark) {
                                listOf(Color(0xFF0A0F1A), Color(0xFF06080E))
                            } else {
                                listOf(Color(0xFFF6F9FF), Color(0xFFECF2FC))
                            }
                        )
                    )
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoadingWaveform -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = tokens.accent
                            )
                            Text(
                                text = "Analyzing waveform…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.secondaryText
                            )
                        }
                    }

                    loadError != null -> {
                        Text(
                            text = loadError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusError
                        )
                    }

                    waveform != null -> {
                        val peaks = waveform!!.peaks
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val count = peaks.size.coerceAtLeast(1)
                            val slotW = size.width / count
                            val barW = (slotW * 0.62f).coerceAtLeast(2f)
                            val midY = size.height / 2f

                            val startX = rangeStart * size.width
                            val endX = rangeEnd * size.width

                            // Subtle translucent selection band
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        tokens.accent.copy(alpha = 0.14f),
                                        ElectricBlueBright.copy(alpha = 0.06f),
                                        tokens.accent.copy(alpha = 0.14f)
                                    )
                                ),
                                topLeft = Offset(startX, 0f),
                                size = Size((endX - startX).coerceAtLeast(0f), size.height)
                            )

                            peaks.forEachIndexed { idx, amp ->
                                val ratio = idx.toFloat() / count.toFloat()
                                val inRange = ratio in rangeStart..rangeEnd
                                val played = isPlayingPreview && ratio <= smoothPlayheadRatio && inRange
                                val barH = (amp * size.height * 0.86f).coerceAtLeast(6f)
                                val barColor = when {
                                    played -> ElectricBlueBright
                                    inRange -> tokens.accent
                                    else -> tokens.secondaryText.copy(alpha = 0.25f)
                                }
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(idx * slotW + (slotW - barW) / 2f, midY - barH / 2f),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }

                            // Glowing rounded trim boundary handles
                            drawLine(
                                color = ElectricBlueBright,
                                start = Offset(startX, 4f),
                                end = Offset(startX, size.height - 4f),
                                strokeWidth = 3.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = ElectricBlueBright, radius = 4.5.dp.toPx(), center = Offset(startX, 6f))
                            drawLine(
                                color = ElectricBlueBright,
                                start = Offset(endX, 4f),
                                end = Offset(endX, size.height - 4f),
                                strokeWidth = 3.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = ElectricBlueBright, radius = 4.5.dp.toPx(), center = Offset(endX, 6f))

                            // Live smooth playhead indicator while previewing
                            if (isPlayingPreview) {
                                val playX = smoothPlayheadRatio * size.width
                                drawLine(
                                    color = Color.White.copy(alpha = 0.35f),
                                    start = Offset(playX, 0f),
                                    end = Offset(playX, size.height),
                                    strokeWidth = 6.dp.toPx()
                                )
                                drawLine(
                                    color = Color.White,
                                    start = Offset(playX, 0f),
                                    end = Offset(playX, size.height),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        }
                    }
                }
            }

            if (waveform != null && loadError == null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RangeSlider(
                        value = rangeStart..rangeEnd,
                        onValueChange = { newRange ->
                            if (!isProcessing) {
                                val minSpan = if (durationMs > 0L) (500f / durationMs).coerceIn(0.02f, 0.2f) else 0.05f
                                if (newRange.endInclusive - newRange.start >= minSpan) {
                                    rangeStart = newRange.start
                                    rangeEnd = newRange.endInclusive
                                }
                            }
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlueBright,
                            activeTrackColor = tokens.accent
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.trim_start)}: ${formatShortTime(startMs)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = tokens.secondaryText
                        )
                        Text(
                            text = formatShortTime((endMs - startMs).coerceAtLeast(0L)),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = tokens.accent
                        )
                        Text(
                            text = "${stringResource(R.string.trim_end)}: ${formatShortTime(endMs)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = tokens.secondaryText
                        )
                    }
                }

                // Liquid Glass Region Preview Playback Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            if (isPlayingPreview) {
                                onPausePreview()
                            } else {
                                onPlaySelection(request.sourceUri.toString(), startMs, endMs)
                            }
                        },
                        enabled = !isProcessing,
                        isPrimary = false,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        LiquidPlayPauseIcon(isPlaying = isPlayingPreview, tint = tokens.accent)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isPlayingPreview) {
                                stringResource(R.string.pause_preview)
                            } else {
                                stringResource(R.string.preview_selection)
                            }
                        )
                    }
                    LiquidGlassButton(
                        onClick = onStopPreview,
                        enabled = !isProcessing && isPlayingPreview,
                        isPrimary = false,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.stop_preview)
                        )
                    }
                }
            }

            // Smooth expanding conversion progress panel
            AnimatedVisibility(
                visible = isProcessing,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(150))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.processing_audio),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accent
                        )
                        Text(
                            text = "${(smoothConversionProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = tokens.accent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { smoothConversionProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = tokens.accent,
                        trackColor = tokens.accentSoft
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError
                )
            }

            LiquidGlassButton(
                onClick = {
                    onStopPreview()
                    onSaveTrimmedMp3(
                        request.sourceUri,
                        outputName.trim().ifBlank { "RISEUP Alarm" },
                        startMs,
                        endMs
                    )
                },
                enabled = !isProcessing && !isLoadingWaveform && loadError == null && waveform != null,
                isPrimary = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = stringResource(R.string.save_trimmed_mp3),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
        }
    }
}

private fun formatShortTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1_000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (ms.coerceAtLeast(0L) % 1_000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}
