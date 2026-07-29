package com.example.regionwatcher.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.regionwatcher.model.AlertType
import com.example.regionwatcher.model.AppSettings
import com.example.regionwatcher.model.Region
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "region_watcher_settings")

/**
 * Repositório responsável por persistir, via DataStore, a região selecionada
 * e as configurações ajustáveis pelo usuário — sobrevivendo ao encerramento do app.
 */
class AppSettingsRepository(private val context: Context) {

    private object Keys {
        val REGION_LEFT = intPreferencesKey("region_left")
        val REGION_TOP = intPreferencesKey("region_top")
        val REGION_RIGHT = intPreferencesKey("region_right")
        val REGION_BOTTOM = intPreferencesKey("region_bottom")

        val CAPTURE_INTERVAL_MS = longPreferencesKey("capture_interval_ms")
        val SENSITIVITY_PERCENT = intPreferencesKey("sensitivity_percent")
        val DEBOUNCE_SECONDS = intPreferencesKey("debounce_seconds")
        val ALERT_TYPE = stringPreferencesKey("alert_type")
    }

    val regionFlow: Flow<Region?> = context.dataStore.data.map { prefs ->
        val left = prefs[Keys.REGION_LEFT]
        val top = prefs[Keys.REGION_TOP]
        val right = prefs[Keys.REGION_RIGHT]
        val bottom = prefs[Keys.REGION_BOTTOM]
        if (left != null && top != null && right != null && bottom != null) {
            Region(left, top, right, bottom)
        } else {
            null
        }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            captureIntervalMs = prefs[Keys.CAPTURE_INTERVAL_MS] ?: 1000L,
            sensitivityPercent = prefs[Keys.SENSITIVITY_PERCENT] ?: 50,
            debounceSeconds = prefs[Keys.DEBOUNCE_SECONDS] ?: 10,
            alertType = AlertType.fromStorageValue(prefs[Keys.ALERT_TYPE])
        )
    }

    suspend fun saveRegion(region: Region) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REGION_LEFT] = region.left
            prefs[Keys.REGION_TOP] = region.top
            prefs[Keys.REGION_RIGHT] = region.right
            prefs[Keys.REGION_BOTTOM] = region.bottom
        }
    }

    suspend fun saveCaptureIntervalMs(intervalMs: Long) {
        context.dataStore.edit { prefs -> prefs[Keys.CAPTURE_INTERVAL_MS] = intervalMs }
    }

    suspend fun saveSensitivityPercent(percent: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.SENSITIVITY_PERCENT] = percent }
    }

    suspend fun saveDebounceSeconds(seconds: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.DEBOUNCE_SECONDS] = seconds }
    }

    suspend fun saveAlertType(alertType: AlertType) {
        context.dataStore.edit { prefs -> prefs[Keys.ALERT_TYPE] = alertType.name }
    }
}
