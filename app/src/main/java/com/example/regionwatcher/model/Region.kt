package com.example.regionwatcher.model

/**
 * Representa a região retangular monitorada, em coordenadas de pixel da tela
 * (mesmo sistema de coordenadas usado pela VirtualDisplay de captura).
 */
data class Region(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)

    /** Garante que a região esteja totalmente contida em [0, screenWidth] x [0, screenHeight]. */
    fun clampTo(screenWidth: Int, screenHeight: Int): Region {
        val clampedLeft = left.coerceIn(0, screenWidth)
        val clampedTop = top.coerceIn(0, screenHeight)
        val clampedRight = right.coerceIn(clampedLeft, screenWidth)
        val clampedBottom = bottom.coerceIn(clampedTop, screenHeight)
        return Region(clampedLeft, clampedTop, clampedRight, clampedBottom)
    }
}
