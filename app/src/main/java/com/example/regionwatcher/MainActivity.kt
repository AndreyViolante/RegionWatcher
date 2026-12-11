package com.example.regionwatcher

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.regionwatcher.overlay.OverlaySelectionService
import com.example.regionwatcher.service.MediaProjectionService
import com.example.regionwatcher.ui.RegionWatcherNavHost
import com.example.regionwatcher.ui.theme.RegionWatcherTheme
import com.example.regionwatcher.util.PermissionUtils
import com.example.regionwatcher.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    // Contador incrementado a cada onResume para forçar a releitura do estado das permissões,
    // já que elas são concedidas em telas do sistema fora do nosso controle.
    private var permissionRefreshTrigger by mutableIntStateOf(0)
    private var errorMessage by mutableStateOf<String?>(null)

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            permissionRefreshTrigger++
        }

    private val batteryOptimizationLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            permissionRefreshTrigger++
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            permissionRefreshTrigger++
        }

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                startMonitoringService(result.resultCode, result.data!!)
            } else {
                errorMessage = getString(R.string.capture_permission_denied)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            RegionWatcherTheme {
                RegionWatcherNavHost(
                    viewModel = viewModel,
                    permissionRefreshTrigger = permissionRefreshTrigger,
                    errorMessage = errorMessage,
                    onErrorShown = { errorMessage = null },
                    onGrantOverlay = ::requestOverlayPermission,
                    onGrantNotification = ::requestNotificationPermission,
                    onGrantBattery = ::requestBatteryOptimizationExemption,
                    onSelectRegion = ::startRegionSelection,
                    onToggleMonitoring = ::toggleMonitoring
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionRefreshTrigger++
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestBatteryOptimizationExemption() {
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:$packageName")
        )
        batteryOptimizationLauncher.launch(intent)
    }

    private fun startRegionSelection() {
        if (!PermissionUtils.hasOverlayPermission(this)) {
            errorMessage = getString(R.string.error_grant_permissions_first)
            return
        }
        startService(Intent(this, OverlaySelectionService::class.java))
    }

    private fun toggleMonitoring() {
        if (MediaProjectionService.isRunning.value) {
            stopMonitoringService()
            return
        }

        if (viewModel.region.value == null) {
            errorMessage = getString(R.string.error_select_region_first)
            return
        }
        if (!PermissionUtils.hasOverlayPermission(this)) {
            errorMessage = getString(R.string.error_grant_permissions_first)
            return
        }

        val projectionManager =
            getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    private fun startMonitoringService(resultCode: Int, resultData: Intent) {
        val intent = Intent(this, MediaProjectionService::class.java).apply {
            action = MediaProjectionService.ACTION_START
            putExtra(MediaProjectionService.EXTRA_RESULT_CODE, resultCode)
            putExtra(MediaProjectionService.EXTRA_RESULT_DATA, resultData)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopMonitoringService() {
        val intent = Intent(this, MediaProjectionService::class.java).apply {
            action = MediaProjectionService.ACTION_STOP
        }
        startService(intent)
    }
}
