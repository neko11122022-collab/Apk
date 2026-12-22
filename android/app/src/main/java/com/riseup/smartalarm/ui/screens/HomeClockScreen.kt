package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    var nowInstant by remember { mutableStateOf(Instant.now()) }
    var showCitySheet by remember { mutableStateOf(false) }

    // Smooth ~16fps refresh when showing analog clock faces; 1s when digital
    val isAnalog = settings.clockFaceStyle != "digital"
    LaunchedEffect(isAnalog) {
        while (true) {
            nowInstant = Instant.now()
            delay(if (isAnalog) 60L else 1_000L)
        }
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
        contentPadding = PaddingValues(top = 10.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.nav_clock),
                subtitle = "${stringResource(R.string.device_timezone)}: ${deviceZone.id}",
                trailing = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        }

        // Clock Face Selector Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clockFaceOptions.forEach { option ->
                    val selected = option.id == settings.clockFaceStyle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) tokens.accent else tokens.cardFill)
                            .border(
                                1.dp,
                                if (selected) tokens.accent else tokens.cardBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectClockFace(option.id) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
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

        // Hero Clock Card (Animated Digital <-> 4 Analog Clock Faces)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (tokens.isDark) {
                                listOf(Color(0xFF0E1526), Color(0xFF07090F))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xFFEEF4FF))
                            }
                        )
                    )
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(28.dp))
                    .padding(vertical = 26.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = settings.clockFaceStyle,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.95f, animationSpec = tween(180)))
                        },
                        label = "clock_face_transition"
                    ) { faceStyle ->
                        if (faceStyle == "digital") {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = TimeFormatting.formatClock(
                                            localNow,
                                            is24Hour = settings.is24HourFormat,
                                            includeSeconds = false
                                        ),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontSize = 72.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = String.format(java.util.Locale.US, "%02d", localNow.second),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = ElectricBlueBright,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSoft),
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
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.accentSoft)
                        .clickable { showCitySheet = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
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
        item {
            GlassCard {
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

        // Additional User-Selected World Clock Cities
        items(pinnedCities, key = { it.id }) { city ->
            val zone = ZoneId.of(city.zoneId)
            val cityNow = nowInstant.atZone(zone)
            GlassCard {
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
                        Spacer(modifier = Modifier.size(4.dp))
                        IconButton(
                            onClick = { onToggleCity(city.id) },
                            modifier = Modifier.size(32.dp)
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
            containerColor = if (tokens.isDark) Color(0xFF0E1118) else Color.White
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (added) tokens.accentSoft else tokens.cardFill)
                                .border(1.dp, if (added) tokens.accent else tokens.cardBorder, RoundedCornerShape(16.dp))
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
                            Icon(
                                imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (added) tokens.accent else tokens.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
