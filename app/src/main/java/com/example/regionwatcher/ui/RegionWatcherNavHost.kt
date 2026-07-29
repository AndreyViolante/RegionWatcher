package com.example.regionwatcher.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.regionwatcher.util.PermissionUtils
import com.example.regionwatcher.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class Screen { MAIN, SETTINGS }

/**
 * Navegação simples entre a tela principal e a de configurações, sem depender da
 * biblioteca navigation-compose (mantém as dependências do projeto mínimas).
 */
@Composable
fun RegionWatcherNavHost(
    viewModel: MainViewModel,
    permissionRefreshTrigger: Int,
    errorMessage: String?,
    onErrorShown: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotification: () -> Unit,
    onGrantBattery: () -> Unit,
    onSelectRegion: () -> Unit,
    onToggleMonitoring: () -> Unit
) {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val hasOverlayPermission = remember(permissionRefreshTrigger) {
        PermissionUtils.hasOverlayPermission(context)
    }
    val hasNotificationPermission = remember(permissionRefreshTrigger) {
        PermissionUtils.hasNotificationPermission(context)
    }
    val hasBatteryExemption = remember(permissionRefreshTrigger) {
        PermissionUtils.isIgnoringBatteryOptimizations(context)
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(errorMessage)
                onErrorShown()
            }
        }
    }

    val region by viewModel.region.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when (screen) {
            Screen.MAIN -> MainScreen(
                modifier = Modifier.padding(padding),
                hasOverlayPermission = hasOverlayPermission,
                hasNotificationPermission = hasNotificationPermission,
                hasBatteryExemption = hasBatteryExemption,
                region = region,
                isMonitoring = isMonitoring,
                onGrantOverlay = onGrantOverlay,
                onGrantNotification = onGrantNotification,
                onGrantBattery = onGrantBattery,
                onSelectRegion = onSelectRegion,
                onToggleMonitoring = onToggleMonitoring,
                onOpenSettings = { screen = Screen.SETTINGS }
            )
            Screen.SETTINGS -> SettingsScreen(
                modifier = Modifier.padding(padding),
                settings = settings,
                onCaptureIntervalChange = viewModel::updateCaptureIntervalMs,
                onSensitivityChange = viewModel::updateSensitivityPercent,
                onDebounceChange = viewModel::updateDebounceSeconds,
                onAlertTypeChange = viewModel::updateAlertType,
                onBack = { screen = Screen.MAIN }
            )
        }
    }
}
