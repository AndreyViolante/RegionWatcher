package com.example.regionwatcher.overlay

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.example.regionwatcher.R
import com.example.regionwatcher.data.AppSettingsRepository
import com.example.regionwatcher.model.Region
import com.example.regionwatcher.util.ScreenMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Serviço que exibe, via SYSTEM_ALERT_WINDOW, o overlay de seleção da região a ser monitorada.
 * É um serviço de curta duração e interativo (não precisa ser foreground): existe apenas
 * enquanto o usuário está ajustando o retângulo de seleção.
 */
class OverlaySelectionService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepository: AppSettingsRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var rootView: FrameLayout? = null
    private lateinit var selectionView: SelectionOverlayView

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        settingsRepository = AppSettingsRepository(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (rootView == null) {
            showOverlay()
        }
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        val screenSize = ScreenMetrics.getScreenSize(this)
        val screenWidth = screenSize.x.toFloat()
        val screenHeight = screenSize.y.toFloat()

        // Retângulo inicial: um box de tamanho razoável centralizado na tela.
        val initialWidth = (screenWidth * 0.5f).coerceAtLeast(120f)
        val initialHeight = (screenHeight * 0.25f).coerceAtLeast(120f)
        val initialLeft = (screenWidth - initialWidth) / 2f
        val initialTop = (screenHeight - initialHeight) / 2f

        selectionView = SelectionOverlayView(this).apply {
            setInitialRect(initialLeft, initialTop, initialLeft + initialWidth, initialTop + initialHeight)
        }

        val container = FrameLayout(this)
        container.addView(
            selectionView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val buttonBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val cancelButton = Button(this).apply {
            text = getString(R.string.overlay_cancel)
            setOnClickListener { stopSelf() }
        }
        val confirmButton = Button(this).apply {
            text = getString(R.string.overlay_confirm)
            setOnClickListener { confirmSelection() }
        }
        buttonBar.addView(cancelButton)
        buttonBar.addView(confirmButton)

        val barParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = (screenHeight * 0.08f).roundToInt()
        }
        container.addView(buttonBar, barParams)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(container, params)
        rootView = container
    }

    private fun confirmSelection() {
        val selected = selectionView.currentRegion()
        val region = Region(
            left = selected.left.roundToInt(),
            top = selected.top.roundToInt(),
            right = selected.right.roundToInt(),
            bottom = selected.bottom.roundToInt()
        )
        serviceScope.launch {
            settingsRepository.saveRegion(region)
            stopSelf()
        }
    }

    override fun onDestroy() {
        rootView?.let { windowManager.removeView(it) }
        rootView = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
