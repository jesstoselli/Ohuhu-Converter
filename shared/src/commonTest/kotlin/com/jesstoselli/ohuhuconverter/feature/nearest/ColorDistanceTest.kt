package com.jesstoselli.ohuhuconverter.feature.nearest

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorDistanceTest {
    @Test
    fun ciede2000MatchesPublishedReferencePair() {
        val first = LabColor(lightness = 50.0, a = 2.6772, b = -79.7751)
        val second = LabColor(lightness = 50.0, a = 0.0, b = -82.7485)

        assertEquals(2.0425, deltaE2000(first, second), absoluteTolerance = 0.0001)
    }

    @Test
    fun identicalHexColorsHaveZeroDistance() {
        val color = requireNotNull(hexToLab("#8FD3D8"))

        assertEquals(0.0, deltaE2000(color, color), absoluteTolerance = 0.000001)
    }
}
