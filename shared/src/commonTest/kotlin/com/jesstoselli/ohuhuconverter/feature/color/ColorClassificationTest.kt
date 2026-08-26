package com.jesstoselli.ohuhuconverter.feature.color

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorClassificationTest {
    @Test
    fun lowChromaIsNeutral() {
        assertEquals(
            ColorGroup.Neutral,
            ColorMetrics(lightness = 0.5, chroma = 0.024, hue = 200.0, saturation = 0.1).colorGroup(),
        )
    }

    @Test
    fun colorfulHuesMapToExpectedGroups() {
        fun group(hue: Double) = ColorMetrics(0.5, 0.1, hue, 0.5).colorGroup()

        assertEquals(ColorGroup.RedPink, group(350.0))
        assertEquals(ColorGroup.OrangeYellow, group(60.0))
        assertEquals(ColorGroup.Green, group(140.0))
        assertEquals(ColorGroup.BlueCyan, group(220.0))
        assertEquals(ColorGroup.Purple, group(290.0))
    }
}
