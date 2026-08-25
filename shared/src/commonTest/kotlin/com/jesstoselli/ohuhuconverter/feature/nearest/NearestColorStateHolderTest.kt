package com.jesstoselli.ohuhuconverter.feature.nearest

import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class NearestColorStateHolderTest {
    @Test
    fun editingClearsPreviousResultAndSearchingUsesCurrentHex() {
        val holder = NearestColorStateHolder(NearestColorFinder(searchFixtureCatalog()))
        holder.updateQuery("8fd3d8")
        holder.search()
        assertIs<NearestColorResult.Success>(holder.state.result)

        holder.updateQuery("#000000")

        assertEquals("#000000", holder.state.query)
        assertNull(holder.state.result)
    }

    @Test
    fun invalidInputIsExposedToTheUi() {
        val holder = NearestColorStateHolder(NearestColorFinder(searchFixtureCatalog()))
        holder.updateQuery("blue")

        holder.search()

        assertIs<NearestColorResult.InvalidHex>(holder.state.result)
    }
}
