package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.domain.WorldClockCatalog
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.LocalHapticsEnabled
import com.riseup.smartalarm.ui.motion.LocalLiquidGlassQuality
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.motion.RollingDigitTransition
import com.riseup.smartalarm.ui.motion.liquidGlassLayer
import com.riseup.smartalarm.ui.motion.liquidTouchPhysics
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

private data class ClockFaceOption(
    val id: String,
    val labelRes: Int
)

private val clockFaceOptions = listOf(
    ClockFaceOption("digital", R.string.clock_face_digital),
    ClockFaceOption("swiss", R.string.clock_face_swiss),
    ClockFaceOption("electric", R.string.clock_face_electric),
    ClockFaceOption("chrono", R.string.clock_face_chrono),
    ClockFaceOption("radial", R.string.clock_face_radial)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeClockScreen(
    settings: UserSettings,
    alarms: List<AlarmEntity>,
    onSelectClockFace: (String) -> Unit,
    onToggleCity: (String) -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val quality = LocalLiquidGlassQuality.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    var nowInstant by remember { mutableStateOf(Instant.now()) }
    var showCitySheet by remember { mutableStateOf(false) }

    // Smooth ~30fps refresh for fluid analog hands; 1s for digital
    val isAnalog = settings.clockFaceStyle != "digital"
    LaunchedEffect(isAnalog) {
        while (true) {
            nowInstant = Instant.now()
            delay(if (isAnalog) 32L else 1_000L)
        }
    }

    // Subtle breathing glow behind the hero clock face
    val breatheTransition = rememberInfiniteTransition(label = "clock_breathe")
    val breatheAlpha by if (quality.isHighMotion) {
        breatheTransition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe_alpha"
        )
    } else {
        remember { mutableFloatStateOf(0.18f) }
    }

    val deviceZone = ZoneId.systemDefault()
    val myanmarZone = ZoneId.of("Asia/Yangon")
    val localNow: ZonedDateTime = nowInstant.atZone(deviceZone)
    val myanmarNow: ZonedDateTime = nowInstant.atZone(myanmarZone)

    val nextAlarm = remember(alarms, nowInstant) {
        alarms.filter { it.isEnabled && it.nextTriggerMillis > nowInstant.toEpochMilli() }
            .minByOrNull { it.nextTriggerMillis }
    }

    val pinnedCities = remember(settings.selectedWorldCityIds) {
        WorldClockCatalog.allCities.filter {
            settings.selectedWorldCityIds.contains(it.id) && it.id != "yangon"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.nav_clock),
                subtitle = "${stringResource(R.string.device_timezone)}: ${deviceZone.id}",
                trailing = {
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
                }
            )
        }

        // Animated Clock Face Selector Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clockFaceOptions.forEach { option ->
                    val selected = option.id == settings.clockFaceStyle
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) tokens.accent else tokens.cardFill,
                        animationSpec = RiseUpMotion.SoftColor,
                        label = "face_chip_bg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (selected) Color.White.copy(alpha = 0.34f) else tokens.cardBorder,
                        animationSpec = RiseUpMotion.SoftColor,
                        label = "face_chip_border"
                    )
                    val chipScale by animateFloatAsState(
                        targetValue = if (selected) 1.04f else 1f,
                        animationSpec = RiseUpMotion.GentleBounce,
                        label = "face_chip_scale"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .liquidTouchPhysics(
                                pressedScale = 0.91f,
                                enableTilt = false,
                                enableSpecular = true,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .background(chipBg)
                            .border(1.dp, chipBorder, RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (!selected && hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectClockFace(option.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Hero Liquid Glass Clock Card (Animated Digital <-> 4 Analog Clock Faces)
        item {
            val heroShape = RoundedCornerShape(30.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidTouchPhysics(
                        pressedScale = 0.985f,
                        enableTilt = true,
                        enableSpecular = true,
                        shape = heroShape
                    )
                    .liquidGlassLayer(shape = heroShape, accentHighlight = true, elevated = true)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ElectricBlue.copy(alpha = breatheAlpha * if (tokens.isDark) 0.9f else 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.44f),
                                radius = size.minDimension * 0.65f
                            ),
                            radius = size.minDimension * 0.65f,
                            center = Offset(size.width * 0.5f, size.height * 0.44f)
                        )
                    }
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = settings.clockFaceStyle,
                        transitionSpec = {
                            (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.90f, animationSpec = RiseUpMotion.MorphFloat)) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                        },
                        label = "clock_face_transition"
                    ) { faceStyle ->
                        if (faceStyle == "digital") {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    RollingDigitTransition(
                                        text = TimeFormatting.formatClock(
                                            localNow,
                                            is24Hour = settings.is24HourFormat,
                                            includeSeconds = false
                                        )
                                    ) { timeText ->
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontSize = 72.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Spacer(modifier = Modifier.size(8.dp))
                                    RollingDigitTransition(
                                        text = String.format(java.util.Locale.US, "%02d", localNow.second),
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    ) { secText ->
                                        Text(
                                            text = secText,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = ElectricBlueBright
                                        )
                                    }
                                }
                                if (!settings.is24HourFormat) {
                                    Text(
                                        text = TimeFormatting.formatAmPm(localNow, settings.language),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ElectricBlue
                                    )
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AnalogClockFace(
                                    style = faceStyle,
                                    now = localNow,
                                    diameter = 236.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = buildString {
                                        append(TimeFormatting.formatClock(localNow, settings.is24HourFormat, includeSeconds = true))
                                        if (!settings.is24HourFormat) {
                                            append(" ")
                                            append(TimeFormatting.formatAmPm(localNow, settings.language))
                                        }
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = ElectricBlueBright
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = TimeFormatting.formatDateHeading(localNow, settings.language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${TimeFormatting.formatOffsetLabel(deviceZone, nowInstant)} · ${deviceZone.id}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.secondaryText.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Next Upcoming Alarm Card
        item {
            GlassCard(onClick = onOpenAlarms) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSoft)
                                .border(1.dp, tokens.accent.copy(alpha = 0.30f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.next_alarm_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.secondaryText
                            )
                            if (nextAlarm != null) {
                                val (hm, suf) = TimeFormatting.formatHourMinute(
                                    nextAlarm.hour,
                                    nextAlarm.minute,
                                    settings.is24HourFormat
                                )
                                val countdown = TimeFormatting.formatCountdown(
                                    Duration.between(nowInstant, Instant.ofEpochMilli(nextAlarm.nextTriggerMillis)),
                                    settings.language
                                )
                                Text(
                                    text = "$hm ${suf.trim()} · $countdown",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.no_upcoming_alarm),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // World Clock Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.world_clock_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val addShape = RoundedCornerShape(16.dp)
                val interactionSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .liquidTouchPhysics(
                            pressedScale = 0.92f,
                            enableTilt = false,
                            enableSpecular = true,
                            enableHaptic = true,
                            shape = addShape
                        )
                        .background(tokens.accentSoft)
                        .border(1.dp, tokens.accent.copy(alpha = 0.30f), addShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { showCitySheet = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_city),
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.add_city),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accent
                    )
                }
            }
        }

        // Pinned Myanmar Standard Time UTC+6:30 Card
        item(key = "yangon_pinned") {
            GlassCard(accentHighlight = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Yangon · Myanmar",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${stringResource(R.string.myanmar_time_label)} · UTC+6:30 · ${TimeFormatting.formatZoneDiffFromDevice(myanmarZone, deviceZone, nowInstant)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accent
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = TimeFormatting.formatClock(myanmarNow, settings.is24HourFormat),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (!settings.is24HourFormat) {
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = TimeFormatting.formatAmPm(myanmarNow, settings.language),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.secondaryText,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Additional User-Selected World Clock Cities with smooth appearance/removal animations
        items(pinnedCities, key = { it.id }) { city ->
            val zone = ZoneId.of(city.zoneId)
            val cityNow = nowInstant.atZone(zone)
            GlassCard(
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(260),
                    placementSpec = RiseUpMotion.PageOffset,
                    fadeOutSpec = tween(180)
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.city,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${city.country} · ${TimeFormatting.formatOffsetLabel(zone, nowInstant)} · ${TimeFormatting.formatZoneDiffFromDevice(zone, deviceZone, nowInstant)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = TimeFormatting.formatClock(cityNow, settings.is24HourFormat),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        LiquidGlassIconButton(
                            onClick = { onToggleCity(city.id) },
                            size = 32.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.remove_city),
                                tint = tokens.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        val results = remember(searchQuery) { WorldClockCatalog.search(searchQuery) }

        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = if (tokens.isDark) Color(0xF210141E) else Color(0xFAFFFFFF)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.add_city),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.search_cities_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { it.id }) { city ->
                        val added = settings.selectedWorldCityIds.contains(city.id) || city.id == "yangon"
                        val zone = ZoneId.of(city.zoneId)
                        val rowBg by animateColorAsState(
                            targetValue = if (added) tokens.accentSoft else tokens.cardFill,
                            animationSpec = RiseUpMotion.SoftColor,
                            label = "city_row_bg"
                        )
                        val rowBorder by animateColorAsState(
                            targetValue = if (added) tokens.accent else tokens.cardBorder,
                            animationSpec = RiseUpMotion.SoftColor,
                            label = "city_row_border"
                        )
                        val rowShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = tween(180),
                                    placementSpec = RiseUpMotion.PageOffset
                                )
                                .liquidTouchPhysics(
                                    enabled = city.id != "yangon",
                                    pressedScale = 0.965f,
                                    enableTilt = false,
                                    enableSpecular = true,
                                    enableHaptic = true,
                                    shape = rowShape
                                )
                                .background(rowBg)
                                .border(1.dp, rowBorder, rowShape)
                                .clickable(enabled = city.id != "yangon") { onToggleCity(city.id) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${city.city}, ${city.country}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${TimeFormatting.formatOffsetLabel(zone, nowInstant)} · ${TimeFormatting.formatZoneDiffFromDevice(zone, deviceZone, nowInstant)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryText
                                )
                            }
                            AnimatedContent(
                                targetState = added,
                                transitionSpec = {
                                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.6f, animationSpec = RiseUpMotion.GentleBounce)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.6f))
                                },
                                label = "city_check_morph"
                            ) { isAdded ->
                                Icon(
                                    imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (isAdded) tokens.accent else tokens.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
