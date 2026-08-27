package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.domain.Cmyk
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import com.jesstoselli.ohuhuconverter.domain.ReviewStatus
import com.jesstoselli.ohuhuconverter.domain.Rgb
import com.jesstoselli.ohuhuconverter.feature.color.ColorMetrics
import com.jesstoselli.ohuhuconverter.feature.color.colorMetrics
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaletteHarmonyGeneratorTest {
    @Test
    fun wrapsCircularHueDistance() {
        assertEquals(20.0, circularHueDistance(350.0, 10.0), 0.001)
    }

    @Test
    fun analogousTargetsExpandAroundBase() {
        val targets = harmonyTargets(
            harmony = PaletteHarmony.Analogous,
            base = ColorMetrics(lightness = .6, chroma = .12, hue = 10.0, saturation = .8),
            size = 6,
        )
        assertEquals(listOf(10.0, 350.0, 30.0, 330.0, 50.0, 310.0), targets.map { it.hue })
    }

    @Test
    fun complementaryTargetsCreateTwoClusters() {
        val targets = harmonyTargets(
            PaletteHarmony.Complementary,
            ColorMetrics(.6, .12, 10.0, .8),
            6,
        )
        assertEquals(listOf(10.0, 190.0, 355.0, 175.0, 25.0, 205.0), targets.map { it.hue })
    }

    @Test
    fun monochromaticTargetsVaryLightness() {
        val targets = harmonyTargets(
            PaletteHarmony.Monochromatic,
            ColorMetrics(.6, .12, 210.0, .8),
            6,
        )
        assertEquals(5, targets.drop(1).map { it.lightness }.distinct().size)
        assertTrue(targets.all { circularHueDistance(it.hue, 210.0) == 0.0 })
    }

    @Test
    fun selectionPreservesLockedIndicesAndUniqueMarkerIds() {
        val base = entry("R1", "#E53935", 229, 57, 53)
        val result = generateHarmonySlots(
            harmony = PaletteHarmony.Complementary,
            size = 4,
            previous = listOf(PaletteSlot(base, locked = true)),
            candidates = colorfulEntries,
            random = Random(7),
        )

        assertEquals(base.marker.id, result.first().entry.marker.id)
        assertTrue(result.first().locked)
        assertEquals(result.size, result.distinctBy { it.entry.marker.id }.size)
    }

    @Test
    fun neutralLockedBaseUsesTonalTargets() {
        val grey = entry("N1", "#777777", 119, 119, 119)
        val result = generateHarmonySlots(
            PaletteHarmony.Complementary,
            3,
            listOf(PaletteSlot(grey, locked = true)),
            neutralEntries,
            Random(1),
        )

        assertEquals(3, result.size)
        assertTrue(result.all { it.entry.metrics.chroma < .025 })
    }

    private val colorfulEntries = listOf(
        entry("R1", "#E53935", 229, 57, 53),
        entry("G1", "#43A047", 67, 160, 71),
        entry("B1", "#1E88E5", 30, 136, 229),
        entry("Y1", "#FDD835", 253, 216, 53),
        entry("P1", "#8E24AA", 142, 36, 170),
        entry("C1", "#00ACC1", 0, 172, 193),
    )

    private val neutralEntries = listOf(
        entry("N1", "#777777", 119, 119, 119),
        entry("N2", "#444444", 68, 68, 68),
        entry("N3", "#BBBBBB", 187, 187, 187),
    )
}

private fun entry(code: String, hex: String, red: Int, green: Int, blue: Int): PaletteEntry {
    val marker = MarkerIdentity(
        id = "ohuhu_current:${code.lowercase()}",
        system = MarkerSystem.OhuhuCurrent,
        code = code,
        name = code,
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    val color = OhuhuColor(
        id = "color:$code",
        currentMarkerId = marker.id,
        formerMarkerId = "former:$code",
        hex = hex,
        rgb = Rgb(red, green, blue),
        cmyk = Cmyk(0, 0, 0, 0),
        brightness = (red + green + blue) / 3.0,
        reviewStatus = ReviewStatus.Verified,
    )
    return PaletteEntry(marker, color, color.colorMetrics())
}
