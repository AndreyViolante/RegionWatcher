package com.example.regionwatcher.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DHashTest {

    /** Monta uma imagem 9x8 em escala de cinza a partir de uma função (x, y) -> luminância. */
    private fun image(pixel: (x: Int, y: Int) -> Int) = IntArray(9 * 8) { pixel(it % 9, it / 9) }

    private val darkToLight = image { x, _ -> x * 20 }
    private val lightToDark = image { x, _ -> 200 - x * 20 }

    // --- Imagens iguais ---

    @Test
    fun `imagens iguais tem o mesmo hash e distancia zero`() {
        val a = DHash.hashFromLuminance(lightToDark)
        val b = DHash.hashFromLuminance(lightToDark.copyOf())
        assertEquals(a, b)
        assertEquals(0, DHash.hammingDistance(a, b))
    }

    @Test
    fun `mudar o brilho da imagem inteira nao muda o hash`() {
        val brighter = IntArray(lightToDark.size) { lightToDark[it] + 30 }
        assertEquals(DHash.hashFromLuminance(lightToDark), DHash.hashFromLuminance(brighter))
    }

    // --- Imagens diferentes ---

    @Test
    fun `degrades opostos tem a distancia maxima`() {
        val distance = DHash.hammingDistance(
            DHash.hashFromLuminance(darkToLight),
            DHash.hashFromLuminance(lightToDark),
        )
        assertEquals(DHash.MAX_DISTANCE, distance)
    }

    @Test
    fun `mudanca em um pixel gera distancia pequena`() {
        val changed = darkToLight.copyOf().also { it[4] = 255 }
        val distance = DHash.hammingDistance(
            DHash.hashFromLuminance(darkToLight),
            DHash.hashFromLuminance(changed),
        )
        assertEquals(1, distance)
    }

    @Test
    fun `cada comparacao ocupa o seu bit`() {
        // So o primeiro pixel da segunda linha e mais claro que o vizinho: bit 8.
        val hash = DHash.hashFromLuminance(image { x, y -> if (x == 0 && y == 1) 255 else 0 })
        assertEquals(1L shl 8, hash)
    }

    @Test
    fun `imagem de uma cor so tem hash zero`() {
        assertEquals(0L, DHash.hashFromLuminance(image { _, _ -> 128 }))
    }

    @Test
    fun `tamanho errado e recusado`() {
        assertThrows(IllegalArgumentException::class.java) {
            DHash.hashFromLuminance(IntArray(10))
        }
    }

    // --- Distância de Hamming ---

    @Test
    fun `hamming conta os bits diferentes`() {
        assertEquals(0, DHash.hammingDistance(0b1010L, 0b1010L))
        assertEquals(2, DHash.hammingDistance(0b1010L, 0b0110L))
        assertEquals(1, DHash.hammingDistance(0L, Long.MIN_VALUE))
        assertEquals(64, DHash.hammingDistance(0L, -1L))
    }

    @Test
    fun `hamming e simetrica`() {
        assertEquals(DHash.hammingDistance(5L, 99L), DHash.hammingDistance(99L, 5L))
    }

    // --- Sensibilidade ---

    @Test
    fun `sensibilidade maior resulta em limiar menor`() {
        assertEquals(64, DHash.thresholdFromSensitivity(0))
        assertEquals(32, DHash.thresholdFromSensitivity(50))
        assertEquals(1, DHash.thresholdFromSensitivity(100))
        assertTrue(DHash.thresholdFromSensitivity(80) < DHash.thresholdFromSensitivity(20))
    }

    @Test
    fun `sensibilidade fora da faixa e limitada`() {
        assertEquals(64, DHash.thresholdFromSensitivity(-10))
        assertEquals(1, DHash.thresholdFromSensitivity(150))
    }
}
