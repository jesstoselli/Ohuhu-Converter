package com.jesstoselli.ohuhuconverter.feature.export

import kotlin.test.Test
import kotlin.test.assertEquals

class PaletteExportModelsTest {
    @Test
    fun sanitizesFilename() {
        assertEquals(
            "ohuhu-palette-summer-breeze.png",
            paletteExportFilename(" Summer  Breeze! "),
        )
    }

    @Test
    fun fallsBackForBlankFilename() {
        assertEquals("ohuhu-palette.png", paletteExportFilename(" ❤❤ "))
    }

    @Test
    fun preservesOrderedColors() {
        val colors = listOf(
            PaletteExportColor("B05", "Robin Egg Blue", "#42C5D8"),
            PaletteExportColor("YR05", "Cotton Pearl", "#F6E3D3"),
        )

        assertEquals(
            colors,
            PaletteExportContent("Palette 1", "Digital colors may vary on paper.", colors).colors,
        )
    }
}
