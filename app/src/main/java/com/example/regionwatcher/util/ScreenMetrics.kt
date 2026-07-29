package com.example.regionwatcher.util

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.view.WindowManager

/**
 * Fornece o tamanho e a densidade reais da tela, usados tanto pelo overlay de seleção
 * quanto pela VirtualDisplay de captura, garantindo que ambos usem o mesmo sistema de coordenadas.
 */
object ScreenMetrics {

    fun getScreenSize(context: Context): Point {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            Point(bounds.width(), bounds.height())
        } else {
            @Suppress("DEPRECATION")
            val display = windowManager.defaultDisplay
            val point = Point()
            @Suppress("DEPRECATION")
            display.getRealSize(point)
            point
        }
    }

    fun getDensityDpi(context: Context): Int {
        return context.resources.displayMetrics.densityDpi
    }
}
