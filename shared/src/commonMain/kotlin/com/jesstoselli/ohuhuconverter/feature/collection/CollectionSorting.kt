package com.jesstoselli.ohuhuconverter.feature.collection

import com.jesstoselli.ohuhuconverter.domain.compareMarkerCodes
import com.jesstoselli.ohuhuconverter.feature.color.colorGroup
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry

enum class CollectionSort { CodeAscending, CodeDescending, ColorGroup }

object CollectionSorter {
    fun sort(entries: List<PaletteEntry>, order: CollectionSort): List<PaletteEntry> = when (order) {
        CollectionSort.CodeAscending -> entries.sortedWith(codeComparator)
        CollectionSort.CodeDescending -> entries.sortedWith(codeComparator.reversed())
        CollectionSort.ColorGroup -> entries.sortedWith(
            compareBy<PaletteEntry> { it.metrics.colorGroup().ordinal }
                .thenBy { it.metrics.hue }
                .thenBy { it.metrics.lightness }
                .then(codeComparator),
        )
    }

    private val codeComparator = Comparator<PaletteEntry> { left, right ->
        compareMarkerCodes(left.marker.code, right.marker.code)
    }
}
