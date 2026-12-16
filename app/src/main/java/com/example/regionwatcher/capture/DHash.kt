package com.example.regionwatcher.capture

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Implementação manual do algoritmo dHash (difference hash), sem dependências externas.
 *
 * O algoritmo:
 * 1. Reduz a imagem para 9x8 pixels (perde detalhes de alta frequência, mantém a estrutura geral).
 * 2. Converte para escala de cinza usando a fórmula de luminância perceptual.
 * 3. Para cada linha, compara pixels adjacentes horizontalmente: se o pixel da esquerda é mais
 *    claro que o da direita, o bit correspondente é 1, caso contrário é 0.
 * 4. O resultado são 8 linhas x 8 comparações = 64 bits, armazenados em um Long.
 *
 * Dois hashes são comparados pela distância de Hamming (número de bits diferentes):
 * quanto menor a distância, mais parecidas as imagens; 0 = idênticas, 64 = completamente opostas.
 */
object DHash {

    private const val HASH_WIDTH = 9
    private const val HASH_HEIGHT = 8

    /** Distância de Hamming máxima possível entre dois hashes de 64 bits. */
    const val MAX_DISTANCE = HASH_HEIGHT * (HASH_WIDTH - 1)

    fun computeHash(source: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(source, HASH_WIDTH, HASH_HEIGHT, true)

        val luminance = IntArray(HASH_WIDTH * HASH_HEIGHT)
        for (y in 0 until HASH_HEIGHT) {
            for (x in 0 until HASH_WIDTH) {
                val pixel = scaled.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                // Luminância perceptual (mesma ponderação usada em BT.601)
                luminance[y * HASH_WIDTH + x] = (r * 299 + g * 587 + b * 114) / 1000
            }
        }
        if (scaled !== source) {
            scaled.recycle()
        }
        return hashFromLuminance(luminance)
    }

    /** Parte do dHash que não depende do Android: recebe a imagem 9x8 já em escala de cinza. */
    internal fun hashFromLuminance(luminance: IntArray): Long {
        require(luminance.size == HASH_WIDTH * HASH_HEIGHT) {
            "Esperado ${HASH_WIDTH * HASH_HEIGHT} pixels, recebido ${luminance.size}"
        }
        var hash = 0L
        var bitIndex = 0
        for (y in 0 until HASH_HEIGHT) {
            for (x in 0 until HASH_WIDTH - 1) {
                val left = luminance[y * HASH_WIDTH + x]
                val right = luminance[y * HASH_WIDTH + x + 1]
                if (left > right) {
                    hash = hash or (1L shl bitIndex)
                }
                bitIndex++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    /**
     * Converte a sensibilidade escolhida pelo usuário (0-100%, onde mais alto = mais sensível)
     * no limiar de distância de Hamming usado para disparar um alerta. Sensibilidade alta
     * resulta em um limiar baixo (qualquer pequena mudança dispara o alerta).
     */
    fun thresholdFromSensitivity(sensitivityPercent: Int): Int {
        val clamped = sensitivityPercent.coerceIn(0, 100)
        val threshold = ((100 - clamped) * MAX_DISTANCE) / 100
        return threshold.coerceIn(1, MAX_DISTANCE)
    }
}
