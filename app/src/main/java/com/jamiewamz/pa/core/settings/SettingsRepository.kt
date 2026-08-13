package com.jamiewamz.pa.core.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "pa_settings")

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw exception
        }
        .map { values ->
            AppSettings(
                biometricEnabled = values[Keys.BIOMETRIC_ENABLED] ?: true,
                lockTimeoutMillis = (values[Keys.LOCK_TIMEOUT_MILLIS] ?: 0L)
                    .coerceAtLeast(0L),
                themeMode = values[Keys.THEME_MODE]
                    ?.let { runCatching { enumValueOf<ThemeMode>(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                dailyBriefingEnabled = values[Keys.DAILY_BRIEFING_ENABLED] ?: true,
                dailyBriefingHour = (values[Keys.DAILY_BRIEFING_HOUR] ?: 7).coerceIn(0, 23),
            )
        }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLockTimeoutMillis(timeout: Long) {
        require(timeout >= 0) { "Lock timeout cannot be negative" }
        context.settingsDataStore.edit { it[Keys.LOCK_TIMEOUT_MILLIS] = timeout }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyBriefing(enabled: Boolean, hour: Int) {
        require(hour in 0..23) { "Briefing hour must be between 0 and 23" }
        context.settingsDataStore.edit {
            it[Keys.DAILY_BRIEFING_ENABLED] = enabled
            it[Keys.DAILY_BRIEFING_HOUR] = hour
        }
    }

    private object Keys {
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_TIMEOUT_MILLIS = longPreferencesKey("lock_timeout_millis")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_BRIEFING_ENABLED = booleanPreferencesKey("daily_briefing_enabled")
        val DAILY_BRIEFING_HOUR = intPreferencesKey("daily_briefing_hour")
    }
}

