package com.jesstoselli.ohuhuconverter.feature.nearest

import com.jesstoselli.ohuhuconverter.domain.Cmyk
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import com.jesstoselli.ohuhuconverter.domain.ReviewStatus
import com.jesstoselli.ohuhuconverter.domain.Rgb
import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NearestColorFinderTest {
    @Test
    fun exactHexReturnsCurrentCodeAndKnownReferences() {
        val finder = NearestColorFinder(searchFixtureCatalog())

        val result = assertIs<NearestColorResult.Success>(finder.find("8fd3d8"))
        val match = result.matches.single()

        assertEquals("#8FD3D8", result.normalizedHex)
        assertEquals("B03", match.currentMarker.code)
        assertEquals("B030", match.formerMarker?.code)
        assertEquals(listOf("B00"), match.copicReferences.map { it.code })
        assertEquals(0.0, match.deltaE, absoluteTolerance = 0.000001)
    }

    @Test
    fun invalidHexDoesNotProduceMatches() {
        assertIs<NearestColorResult.InvalidHex>(NearestColorFinder(searchFixtureCatalog()).find("#12GG00"))
    }

    @Test
    fun resultsAreOrderedByPerceptualDistanceAndRespectLimit() {
        val catalog = searchFixtureCatalog()
        val blackMarker = marker("ohuhu_current:black", "BK")
        val blackFormer = marker("ohuhu_former:black", "BK0", MarkerSystem.OhuhuFormer)
        val whiteMarker = marker("ohuhu_current:white", "WH")
        val whiteFormer = marker("ohuhu_former:white", "WH0", MarkerSystem.OhuhuFormer)
        val expanded = catalog.copy(
            markers = catalog.markers + listOf(blackMarker, blackFormer, whiteMarker, whiteFormer),
            ohuhuColors = catalog.ohuhuColors + listOf(
                color("black", blackMarker.id, blackFormer.id, "#000000", Rgb(0, 0, 0)),
                color("white", whiteMarker.id, whiteFormer.id, "#FFFFFF", Rgb(255, 255, 255)),
            ),
        )

        val result = assertIs<NearestColorResult.Success>(NearestColorFinder(expanded).find("#010101", limit = 2))

        assertEquals(listOf("BK", "B03"), result.matches.map { it.currentMarker.code })
    }

    private fun marker(id: String, code: String, system: MarkerSystem = MarkerSystem.OhuhuCurrent) =
        MarkerIdentity(id, system, code, code, ReviewStatus.Verified, sourceOnly = false)

    private fun color(id: String, currentId: String, formerId: String, hex: String, rgb: Rgb) = OhuhuColor(
        id = id,
        currentMarkerId = currentId,
        formerMarkerId = formerId,
        hex = hex,
        rgb = rgb,
        cmyk = Cmyk(0, 0, 0, 0),
        brightness = 0.0,
        reviewStatus = ReviewStatus.Verified,
    )
}
