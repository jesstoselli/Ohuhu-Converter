package com.jesstoselli.ohuhuconverter.feature.photo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DominantColorExtractorTest {
    @Test
    fun ordersQuantizedColorsByPopulation() {
        val pixels = IntArray(6) { argb(255, 240, 20, 30) } +
            IntArray(3) { argb(255, 20, 40, 230) } +
            intArrayOf(argb(255, 120, 120, 120))

        val result = extractDominantColors(pixels, limit = 3)

        assertEquals(listOf(6, 3, 1), result.map(DominantColor::pixelCount))
        assertEquals(listOf("#F0141E", "#1428E6", "#787878"), result.map(DominantColor::hex))
    }

    @Test
    fun ignoresPixelsBelowTheAlphaThreshold() {
        val result = extractDominantColors(
            intArrayOf(argb(127, 255, 0, 0), argb(255, 0, 255, 0)),
            limit = 8,
        )

        assertEquals(listOf("#00FF00"), result.map(DominantColor::hex))
    }

    @Test
    fun returnsNoColorsForAnAllTransparentImage() {
        assertTrue(extractDominantColors(intArrayOf(0x00000000, 0x7FFFFFFF.toInt())).isEmpty())
    }

    @Test
    fun returnsOneRepresentativeForAUniformImage() {
        val result = extractDominantColors(IntArray(20) { argb(255, 10, 20, 30) })

        assertEquals(listOf(DominantColor(10, 20, 30, 20)), result)
    }

    @Test
    fun mergesNearbyShadesWhenTheLimitForcesACluster() {
        val pixels = IntArray(4) { argb(255, 20, 40, 230) } +
            IntArray(2) { argb(255, 200, 20, 20) } +
            IntArray(2) { argb(255, 210, 20, 20) }

        val result = extractDominantColors(pixels, limit = 2)

        assertEquals(listOf("#1428E6", "#CD1414"), result.map(DominantColor::hex))
    }
}

private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
    (alpha shl 24) or (red shl 16) or (green shl 8) or blue
