package com.example.regionwatcher.service

import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.example.regionwatcher.MainActivity
import com.example.regionwatcher.R
import com.example.regionwatcher.alert.AlertManager
import com.example.regionwatcher.capture.DHash
import com.example.regionwatcher.data.AppSettingsRepository
import com.example.regionwatcher.model.AlertType
import com.example.regionwatcher.model.Region
import com.example.regionwatcher.util.BitmapUtils
import com.example.regionwatcher.util.NotificationChannels
import com.example.regionwatcher.util.ScreenMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service que mantém a MediaProjection ativa, captura frames periodicamente
 * (VirtualDisplay + ImageReader), recorta a região selecionada e roda a detecção por dHash.
 */
class MediaProjectionService : Service() {

    companion object {
        const val ACTION_START = "com.example.regionwatcher.action.START"
        const val ACTION_STOP = "com.example.regionwatcher.action.STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private const val NOTIF_ID_SERVICE = 1001

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning
    }

    private lateinit var settingsRepository: AppSettingsRepository
    private lateinit var alertManager: AlertManager

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var captureJob: Job? = null

    private var region: Region = Region(0, 0, 0, 0)
    private var referenceHash: Long? = null
    private var lastAlertElapsedMs = 0L

    private val mediaProjectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        settingsRepository = AppSettingsRepository(applicationContext)
        alertManager = AlertManager(applicationContext)
        NotificationChannels.createChannels(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_STOP -> stopSelf()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            stopSelf()
            return
        }

        startForegroundCompat()

        serviceScope.launch {
            val savedRegion = settingsRepository.regionFlow.first()
            if (savedRegion == null || savedRegion.width <= 0 || savedRegion.height <= 0) {
                stopSelf()
                return@launch
            }
            region = savedRegion

            val projectionManager =
                getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, resultData)
            mediaProjection = projection
            // Obrigatório registrar o callback antes de criar a VirtualDisplay (exigido desde o Android 14).
            projection.registerCallback(mediaProjectionCallback, Handler(Looper.getMainLooper()))

            setupVirtualDisplay()
            _isRunning.value = true
            startCaptureLoop()
        }
    }

    private fun startForegroundCompat() {
        val notification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID_SERVICE,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIF_ID_SERVICE, notification)
        }
    }

    private fun buildServiceNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationChannels.CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun setupVirtualDisplay() {
        val screenSize = ScreenMetrics.getScreenSize(this)
        val dpi = ScreenMetrics.getDensityDpi(this)

        val reader = ImageReader.newInstance(screenSize.x, screenSize.y, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "RegionWatcherCapture",
            screenSize.x,
            screenSize.y,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null
        )
    }

    private fun startCaptureLoop() {
        captureJob = serviceScope.launch {
            // Lê as configurações a cada iteração, para aplicar ajustes feitos pelo usuário
            // sem precisar reiniciar o serviço (o DataStore mantém o último valor em cache).
            while (isActive) {
                val settings = settingsRepository.settingsFlow.first()
                delay(settings.captureIntervalMs)
                processFrame(settings.sensitivityPercent, settings.debounceSeconds * 1000L, settings.alertType)
            }
        }
    }

    private fun processFrame(sensitivityPercent: Int, debounceMs: Long, alertType: AlertType) {
        val image = try {
            imageReader?.acquireLatestImage()
        } catch (e: Exception) {
            null
        } ?: return

        try {
            val fullBitmap: Bitmap = BitmapUtils.imageToBitmap(image)
            val clampedRegion = region.clampTo(fullBitmap.width, fullBitmap.height)
            if (clampedRegion.width <= 0 || clampedRegion.height <= 0) {
                fullBitmap.recycle()
                return
            }

            val cropped = Bitmap.createBitmap(
                fullBitmap,
                clampedRegion.left,
                clampedRegion.top,
                clampedRegion.width,
                clampedRegion.height
            )
            fullBitmap.recycle()

            val hash = DHash.computeHash(cropped)
            cropped.recycle()

            val previousHash = referenceHash
            if (previousHash == null) {
                referenceHash = hash
                return
            }

            val distance = DHash.hammingDistance(previousHash, hash)
            val threshold = DHash.thresholdFromSensitivity(sensitivityPercent)
            val now = android.os.SystemClock.elapsedRealtime()

            if (distance >= threshold && (now - lastAlertElapsedMs) >= debounceMs) {
                lastAlertElapsedMs = now
                referenceHash = hash
                alertManager.trigger(alertType)
            }
        } finally {
            image.close()
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        captureJob?.cancel()
        serviceScope.cancel()
        mediaProjection?.unregisterCallback(mediaProjectionCallback)
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        mediaProjection = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
