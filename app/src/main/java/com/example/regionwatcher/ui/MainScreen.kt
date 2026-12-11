package com.example.regionwatcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.regionwatcher.R
import com.example.regionwatcher.model.Region

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasBatteryExemption: Boolean,
    region: Region?,
    isMonitoring: Boolean,
    onGrantOverlay: () -> Unit,
    onGrantNotification: () -> Unit,
    onGrantBattery: () -> Unit,
    onSelectRegion: () -> Unit,
    onToggleMonitoring: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.main_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = stringResource(R.string.permissions_section_title),
            style = MaterialTheme.typography.titleMedium
        )
        PermissionRow(
            label = stringResource(R.string.permission_overlay),
            granted = hasOverlayPermission,
            grantedText = stringResource(R.string.permission_overlay_granted),
            missingText = stringResource(R.string.permission_overlay_missing),
            onGrant = onGrantOverlay
        )
        PermissionRow(
            label = stringResource(R.string.permission_notifications),
            granted = hasNotificationPermission,
            grantedText = stringResource(R.string.permission_notifications_granted),
            missingText = stringResource(R.string.permission_notifications_missing),
            onGrant = onGrantNotification
        )
        PermissionRow(
            label = stringResource(R.string.permission_battery),
            granted = hasBatteryExemption,
            grantedText = stringResource(R.string.permission_battery_granted),
            missingText = stringResource(R.string.permission_battery_missing),
            onGrant = onGrantBattery
        )

        Divider()

        Text(
            text = stringResource(R.string.region_section_title),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = if (region != null) {
                stringResource(
                    R.string.region_set_format,
                    region.left,
                    region.top,
                    region.width,
                    region.height
                )
            } else {
                stringResource(R.string.region_not_set)
            },
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedButton(onClick = onSelectRegion, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.btn_select_region))
        }

        Divider()

        Text(
            text = if (isMonitoring) {
                stringResource(R.string.monitoring_status_running)
            } else {
                stringResource(R.string.monitoring_status_stopped)
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = onToggleMonitoring, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isMonitoring) {
                    stringResource(R.string.btn_stop_monitoring)
                } else {
                    stringResource(R.string.btn_start_monitoring)
                }
            )
        }

        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.btn_settings))
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    grantedText: String,
    missingText: String,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (granted) grantedText else missingText,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (!granted) {
            Button(onClick = onGrant) {
                Text(stringResource(R.string.btn_grant))
            }
        }
    }
}
