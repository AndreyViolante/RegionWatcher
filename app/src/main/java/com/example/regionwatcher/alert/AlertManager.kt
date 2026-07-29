package com.example.regionwatcher.alert

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.regionwatcher.R
import com.example.regionwatcher.model.AlertType
import com.example.regionwatcher.util.NotificationChannels

/**
 * Dispara os alertas configurados pelo usuário (vibração e/ou notificação sonora)
 * quando uma mudança é detectada na região monitorada.
 */
class AlertManager(private val context: Context) {

    companion object {
        private const val TAG = "AlertManager"
        private const val NOTIF_ID_ALERT = 2001
        private val VIBRATION_PATTERN = longArrayOf(0, 400, 150, 400, 150, 400)
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun trigger(alertType: AlertType) {
        if (alertType == AlertType.VIBRATE || alertType == AlertType.BOTH) {
            vibrate()
        }
        if (alertType == AlertType.SOUND || alertType == AlertType.BOTH) {
            playSound()
            showAlertNotification()
        }
    }

    private fun vibrate() {
        val effect = VibrationEffect.createWaveform(VIBRATION_PATTERN, -1)
        vibrator?.vibrate(effect)
    }

    /**
     * Toca o som diretamente via Ringtone (fluxo de alarme), em vez de depender apenas
     * do som anexado ao canal de notificação — assim o alerta soa mesmo se o canal já
     * tiver sido criado sem som numa instalação anterior, ou se o volume de notificação
     * estiver baixo.
     */
    private fun playSound() {
        try {
            val soundUri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, soundUri) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            }
            ringtone.play()
        } catch (e: Exception) {
            Log.w(TAG, "Não foi possível tocar o som de alerta", e)
        }
    }

    private fun showAlertNotification() {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alert_notification_title))
            .setContentText(context.getString(R.string.alert_notification_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_ALERT, notification)
    }
}
