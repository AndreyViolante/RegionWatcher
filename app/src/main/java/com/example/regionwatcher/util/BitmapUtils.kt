package com.example.regionwatcher.util

import android.graphics.Bitmap
import android.media.Image

/** Funções auxiliares para converter frames capturados pelo ImageReader em Bitmap. */
object BitmapUtils {

    /**
     * Converte uma [Image] no formato RGBA_8888 (formato usado pelo ImageReader da captura)
     * em um [Bitmap], removendo o padding de linha (row stride) quando necessário.
     */
    fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width

        val bitmapWidth = image.width + rowPadding / pixelStride
        val rawBitmap = Bitmap.createBitmap(bitmapWidth, image.height, Bitmap.Config.ARGB_8888)
        rawBitmap.copyPixelsFromBuffer(buffer)

        return if (rowPadding == 0) {
            rawBitmap
        } else {
            val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, image.width, image.height)
            rawBitmap.recycle()
            cropped
        }
    }
}
