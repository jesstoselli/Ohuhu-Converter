package com.jesstoselli.ohuhuconverter.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkerOrderingTest {
    @Test
    fun sortsCodesNaturally() {
        val result = listOf("B111", "B21", "B08", "B2")
            .sortedWith(Comparator(::compareMarkerCodes))

        assertEquals(listOf("B2", "B08", "B21", "B111"), result)
    }
}
