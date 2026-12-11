package com.example.regionwatcher.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.regionwatcher.R

/** IDs e canais de notificação usados pelo app. Criados uma única vez, na inicialização. */
object NotificationChannels {

    const val CHANNEL_SERVICE = "region_watcher_service"
    const val CHANNEL_ALERT = "region_watcher_alert"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val serviceChannel = NotificationChannel(
            CHANNEL_SERVICE,
            context.getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.service_channel_description)
            setShowBadge(false)
        }

        // O som do alerta é tocado explicitamente pelo AlertManager (via Ringtone, no fluxo
        // de alarme), então o canal fica sem som próprio para não tocar duas vezes.
        val alertChannel = NotificationChannel(
            CHANNEL_ALERT,
            context.getString(R.string.alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.alert_channel_description)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(serviceChannel)
        manager.createNotificationChannel(alertChannel)
    }
}
