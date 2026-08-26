package com.jesstoselli.ohuhuconverter.feature.export

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaletteImageLayoutTest {
    @Test
    fun usesExactExportDimensions() {
        assertEquals(1080, PaletteImageLayout.width)
        assertEquals(1350, PaletteImageLayout.height)
    }

    @Test
    fun stripBoundsPreserveOrderAndFillAvailableWidth() {
        val bounds = List(3) { PaletteImageLayout.stripBounds(3, it) }

        assertEquals(PaletteImageLayout.stripLeft, bounds.first().left)
        assertEquals(PaletteImageLayout.stripRight, bounds.last().right)
        assertTrue(bounds[0].center.x < bounds[1].center.x)
        assertTrue(bounds[1].center.x < bounds[2].center.x)
    }

    @Test
    fun markerGridUsesTwoColumnsAndFourRows() {
        assertEquals(Offset(72f, 604f), PaletteImageLayout.markerTopLeft(0))
        assertEquals(Offset(558f, 604f), PaletteImageLayout.markerTopLeft(1))
        assertEquals(Offset(558f, 1048f), PaletteImageLayout.markerTopLeft(7))
    }
}
