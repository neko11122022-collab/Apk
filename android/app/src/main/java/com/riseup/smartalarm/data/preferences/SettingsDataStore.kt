package com.riseup.smartalarm.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.riseup.smartalarm.domain.WorldClockCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.riseUpDataStore: DataStore<Preferences> by preferencesDataStore(name = "riseup_settings")

data class UserSettings(
    val language: String = "en",
    val isDarkMode: Boolean = true,
    val is24HourFormat: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val alarmVolume: Float = 0.85f,
    val defaultSnoozeMinutes: Int = 9,
    val defaultSoundUri: String = "builtin://horizon_pulse",
    val defaultSoundName: String = "Horizon Pulse",
    val selectedWorldCityIds: Set<String> = WorldClockCatalog.defaultSelectedIds
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ALARM_VOLUME = floatPreferencesKey("alarm_volume")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_minutes")
        val DEFAULT_SOUND_URI = stringPreferencesKey("default_sound_uri")
        val DEFAULT_SOUND_NAME = stringPreferencesKey("default_sound_name")
        val WORLD_CITY_IDS = stringSetPreferencesKey("world_city_ids")
    }

    val settingsFlow: Flow<UserSettings> = context.riseUpDataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE] ?: "en",
            isDarkMode = prefs[Keys.DARK_MODE] ?: true,
            is24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            alarmVolume = (prefs[Keys.ALARM_VOLUME] ?: 0.85f).coerceIn(0.1f, 1f),
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 9,
            defaultSoundUri = prefs[Keys.DEFAULT_SOUND_URI] ?: "builtin://horizon_pulse",
            defaultSoundName = prefs[Keys.DEFAULT_SOUND_NAME] ?: "Horizon Pulse",
            selectedWorldCityIds = prefs[Keys.WORLD_CITY_IDS] ?: WorldClockCatalog.defaultSelectedIds
        )
    }

    suspend fun setLanguage(language: String) {
        context.riseUpDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.riseUpDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun set24HourFormat(enabled: Boolean) {
        context.riseUpDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.riseUpDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.riseUpDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAlarmVolume(volume: Float) {
        context.riseUpDataStore.edit { it[Keys.ALARM_VOLUME] = volume.coerceIn(0.1f, 1f) }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.riseUpDataStore.edit { it[Keys.DEFAULT_SNOOZE] = minutes.coerceIn(1, 30) }
    }

    suspend fun setDefaultSound(uri: String, name: String) {
        context.riseUpDataStore.edit {
            it[Keys.DEFAULT_SOUND_URI] = uri
            it[Keys.DEFAULT_SOUND_NAME] = name
        }
    }

    suspend fun toggleWorldCity(cityId: String) {
        context.riseUpDataStore.edit { prefs ->
            val current = prefs[Keys.WORLD_CITY_IDS] ?: WorldClockCatalog.defaultSelectedIds
            prefs[Keys.WORLD_CITY_IDS] = if (current.contains(cityId) && current.size > 1) {
                current - cityId
            } else {
                current + cityId
            }
        }
    }
}
