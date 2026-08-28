package com.jesstoselli.ohuhuconverter.feature.photo

import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.CatalogMetadata
import com.jesstoselli.ohuhuconverter.domain.Cmyk
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import com.jesstoselli.ohuhuconverter.domain.ReviewStatus
import com.jesstoselli.ohuhuconverter.domain.Rgb
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorFinder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PhotoPaletteAnalyzerTest {
    @Test
    fun keepsDominanceOrderAndDropsDuplicateMarkersWithoutSubstitution() {
        val colors = listOf(
            DominantColor(250, 20, 20, 60),
            DominantColor(245, 25, 25, 30),
            DominantColor(20, 40, 240, 10),
        )
        val analyzer = PhotoPaletteAnalyzer(
            finder = NearestColorFinder(photoCatalog()),
            extractor = { _, _ -> colors },
        )

        val result = assertIs<PhotoPaletteAnalysisResult.Success>(
            analyzer.analyze(intArrayOf(0xFFFFFFFF.toInt())),
        )
        val matches = result.matches

        assertEquals(listOf("#FA1414", "#1428F0"), matches.map { it.sourceColor.hex })
        assertEquals(matches.size, matches.distinctBy { it.marker.currentMarker.id }.size)
    }

    @Test
    fun returnsNoUsablePixelsWhenExtractionIsEmpty() {
        val analyzer = PhotoPaletteAnalyzer(
            finder = NearestColorFinder(photoCatalog()),
            extractor = { _, _ -> emptyList() },
        )

        assertEquals(
            PhotoPaletteAnalysisResult.NoUsablePixels,
            analyzer.analyze(intArrayOf(0x00000000)),
        )
    }
}

internal fun photoCatalog(): Catalog {
    val red = MarkerIdentity(
        id = "ohuhu_current:r1",
        system = MarkerSystem.OhuhuCurrent,
        code = "R1",
        name = "Red",
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    val blue = MarkerIdentity(
        id = "ohuhu_current:b1",
        system = MarkerSystem.OhuhuCurrent,
        code = "B1",
        name = "Blue",
        reviewStatus = ReviewStatus.Verified,
        sourceOnly = false,
    )
    fun color(id: String, marker: MarkerIdentity, hex: String, rgb: Rgb) = OhuhuColor(
        id = id,
        currentMarkerId = marker.id,
        formerMarkerId = "",
        hex = hex,
        rgb = rgb,
        cmyk = Cmyk(0, 0, 0, 0),
        brightness = 0.0,
        reviewStatus = ReviewStatus.Verified,
    )

    return Catalog(
        metadata = CatalogMetadata(1, "photo-test", "test", emptyList()),
        markers = listOf(red, blue),
        ohuhuColors = listOf(
            color("red", red, "#F0141E", Rgb(240, 20, 30)),
            color("blue", blue, "#1428E6", Rgb(20, 40, 230)),
        ),
        matches = emptyList(),
        markerSets = emptyList(),
        setMemberships = emptyList(),
    )
}
