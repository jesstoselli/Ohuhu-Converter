package com.jesstoselli.ohuhuconverter.feature.collection

import com.jesstoselli.ohuhuconverter.feature.palette.PaletteGenerator
import com.jesstoselli.ohuhuconverter.paletteFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionSortingTest {
    private val entries = PaletteGenerator(paletteFixtureCatalog(12)).resolveEntries(
        listOf("ohuhu_current:c10", "ohuhu_current:c2", "ohuhu_current:c1"),
    )

    @Test
    fun sortsCurrentCodesNaturallyInBothDirections() {
        assertEquals(
            listOf("C1", "C2", "C10"),
            CollectionSorter.sort(entries, CollectionSort.CodeAscending).map { it.marker.code },
        )
        assertEquals(
            listOf("C10", "C2", "C1"),
            CollectionSorter.sort(entries, CollectionSort.CodeDescending).map { it.marker.code },
        )
    }

    @Test
    fun colorGroupSortIsStable() {
        val sorted = CollectionSorter.sort(entries, CollectionSort.ColorGroup)

        assertEquals(sorted, CollectionSorter.sort(sorted.reversed(), CollectionSort.ColorGroup))
    }
}
