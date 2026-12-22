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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.domain.WorldClockCatalog
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

@Composable
fun WorldClockScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleCity: (String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var query by remember { mutableStateOf("") }
    var nowInstant by remember { mutableStateOf(Instant.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowInstant = Instant.now()
            delay(1000L)
        }
    }

    val deviceZone = ZoneId.systemDefault()
    val filteredCities = remember(query) { WorldClockCatalog.search(query) }
    val pinnedCities = remember(settings.selectedWorldCityIds) {
        WorldClockCatalog.allCities.filter { settings.selectedWorldCityIds.contains(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.world_clock_title),
            subtitle = "${stringResource(R.string.device_timezone)}: ${deviceZone.id}",
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.search_cities_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        val displayList = if (query.isBlank()) pinnedCities else filteredCities

        LazyColumn(
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (query.isBlank()) {
                item {
                    val localZdt = nowInstant.atZone(deviceZone)
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.device_timezone),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.accent
                                )
                                Text(
                                    text = "${deviceZone.id} · ${TimeFormatting.formatOffsetLabel(deviceZone, nowInstant)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryText
                                )
                            }
                            Text(
                                text = TimeFormatting.formatClock(localZdt, settings.is24HourFormat),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            items(displayList, key = { it.id }) { city ->
                val zone = ZoneId.of(city.zoneId)
                val zdt = nowInstant.atZone(zone)
                val isAdded = settings.selectedWorldCityIds.contains(city.id)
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
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${city.country} · ${TimeFormatting.formatOffsetLabel(zone, nowInstant)} · ${TimeFormatting.formatZoneDiffFromDevice(zone, deviceZone, nowInstant)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = TimeFormatting.formatClock(zdt, settings.is24HourFormat),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (query.isNotBlank() || city.id != "yangon") {
                                IconButton(onClick = { onToggleCity(city.id) }) {
                                    Icon(
                                        imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.add_city),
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
}
