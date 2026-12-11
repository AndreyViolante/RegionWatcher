package com.example.regionwatcher.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.regionwatcher.data.AppSettingsRepository
import com.example.regionwatcher.model.AlertType
import com.example.regionwatcher.model.AppSettings
import com.example.regionwatcher.model.Region
import com.example.regionwatcher.service.MediaProjectionService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = AppSettingsRepository(application)

    val region: StateFlow<Region?> = settingsRepository.regionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val isMonitoring: StateFlow<Boolean> = MediaProjectionService.isRunning

    fun updateCaptureIntervalMs(intervalMs: Long) {
        viewModelScope.launch { settingsRepository.saveCaptureIntervalMs(intervalMs) }
    }

    fun updateSensitivityPercent(percent: Int) {
        viewModelScope.launch { settingsRepository.saveSensitivityPercent(percent) }
    }

    fun updateDebounceSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.saveDebounceSeconds(seconds) }
    }

    fun updateAlertType(alertType: AlertType) {
        viewModelScope.launch { settingsRepository.saveAlertType(alertType) }
    }
}
