package com.example.regionwatcher.model

/** Tipo de alerta disparado quando uma mudança é detectada na região monitorada. */
enum class AlertType {
    VIBRATE,
    SOUND,
    BOTH;

    companion object {
        fun fromStorageValue(value: String?): AlertType =
            entries.firstOrNull { it.name == value } ?: BOTH
    }
}

/** Configurações ajustáveis pelo usuário na tela de configurações. */
data class AppSettings(
    val captureIntervalMs: Long = 1000L,
    val sensitivityPercent: Int = 50,
    val debounceSeconds: Int = 10,
    val alertType: AlertType = AlertType.BOTH
)
