package com.jesstoselli.ohuhuconverter.feature.photo

import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorFinder
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorMatch
import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorResult

data class PhotoPaletteMatch(
    val sourceColor: DominantColor,
    val marker: NearestColorMatch,
)

sealed interface PhotoPaletteAnalysisResult {
    data class Success(val matches: List<PhotoPaletteMatch>) : PhotoPaletteAnalysisResult
    data object NoUsablePixels : PhotoPaletteAnalysisResult
}

class PhotoPaletteAnalyzer(
    private val finder: NearestColorFinder,
    private val extractor: (IntArray, Int) -> List<DominantColor> = { pixels, limit ->
        extractDominantColors(pixels, limit)
    },
) {
    fun analyze(argbPixels: IntArray): PhotoPaletteAnalysisResult {
        val colors = extractor(argbPixels, 8)
        if (colors.isEmpty()) return PhotoPaletteAnalysisResult.NoUsablePixels

        val matches = colors.mapNotNull { color ->
            val result = finder.find(color.hex, limit = 1) as? NearestColorResult.Success
            result?.matches?.singleOrNull()?.let { PhotoPaletteMatch(color, it) }
        }.distinctBy { it.marker.currentMarker.id }

        return if (matches.isEmpty()) {
            PhotoPaletteAnalysisResult.NoUsablePixels
        } else {
            PhotoPaletteAnalysisResult.Success(matches)
        }
    }
}
