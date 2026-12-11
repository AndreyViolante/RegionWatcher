package com.example.regionwatcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.regionwatcher.R
import com.example.regionwatcher.model.AlertType
import com.example.regionwatcher.model.AppSettings

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    settings: AppSettings,
    onCaptureIntervalChange: (Long) -> Unit,
    onSensitivityChange: (Int) -> Unit,
    onDebounceChange: (Int) -> Unit,
    onAlertTypeChange: (AlertType) -> Unit,
    onBack: () -> Unit
) {
    var intervalSeconds by remember { mutableFloatStateOf(settings.captureIntervalMs / 1000f) }
    var sensitivity by remember { mutableIntStateOf(settings.sensitivityPercent) }
    var debounce by remember { mutableIntStateOf(settings.debounceSeconds) }

    LaunchedEffect(settings.captureIntervalMs) { intervalSeconds = settings.captureIntervalMs / 1000f }
    LaunchedEffect(settings.sensitivityPercent) { sensitivity = settings.sensitivityPercent }
    LaunchedEffect(settings.debounceSeconds) { debounce = settings.debounceSeconds }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Column {
            Text(stringResource(R.string.settings_capture_interval), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.settings_capture_interval_value, intervalSeconds),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = intervalSeconds,
                onValueChange = { intervalSeconds = it },
                onValueChangeFinished = { onCaptureIntervalChange((intervalSeconds * 1000).toLong()) },
                valueRange = 0.2f..5f
            )
        }

        Divider()

        Column {
            Text(stringResource(R.string.settings_sensitivity), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.settings_sensitivity_value, sensitivity),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = sensitivity.toFloat(),
                onValueChange = { sensitivity = it.toInt() },
                onValueChangeFinished = { onSensitivityChange(sensitivity) },
                valueRange = 0f..100f
            )
        }

        Divider()

        Column {
            Text(stringResource(R.string.settings_debounce), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.settings_debounce_value, debounce),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = debounce.toFloat(),
                onValueChange = { debounce = it.toInt() },
                onValueChangeFinished = { onDebounceChange(debounce) },
                valueRange = 1f..60f
            )
        }

        Divider()

        Column {
            Text(stringResource(R.string.settings_alert_type), style = MaterialTheme.typography.titleMedium)
            AlertTypeOption(
                label = stringResource(R.string.alert_type_vibrate),
                selected = settings.alertType == AlertType.VIBRATE,
                onClick = { onAlertTypeChange(AlertType.VIBRATE) }
            )
            AlertTypeOption(
                label = stringResource(R.string.alert_type_sound),
                selected = settings.alertType == AlertType.SOUND,
                onClick = { onAlertTypeChange(AlertType.SOUND) }
            )
            AlertTypeOption(
                label = stringResource(R.string.alert_type_both),
                selected = settings.alertType == AlertType.BOTH,
                onClick = { onAlertTypeChange(AlertType.BOTH) }
            )
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.btn_back))
        }
    }
}

@Composable
private fun AlertTypeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label)
    }
}
