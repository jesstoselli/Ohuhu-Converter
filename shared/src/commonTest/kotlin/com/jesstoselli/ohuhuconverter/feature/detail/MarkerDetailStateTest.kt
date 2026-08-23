package com.jesstoselli.ohuhuconverter.feature.detail

import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarkerDetailStateTest {
    @Test
    fun doesNotDisplayUnstoredReverseEdge() {
        val state = MarkerDetailStateFactory(searchFixtureCatalog()).create("ohuhu_former:b030")

        assertTrue(state.outgoingMatches.isEmpty())
        assertEquals(listOf("copic:b00"), state.incomingMatches.map { it.marker.id })
    }

    @Test
    fun copicDetailHasNoFabricatedSwatch() {
        val state = MarkerDetailStateFactory(searchFixtureCatalog()).create("copic:b00")

        assertNull(state.colorMetadata)
    }

    @Test
    fun linkedOhuhuIdentityShowsBothCodes() {
        val state = MarkerDetailStateFactory(searchFixtureCatalog()).create("ohuhu_former:b030")

        assertEquals("B03", state.currentIdentity?.code)
        assertEquals("B030", state.formerIdentity?.code)
    }

    @Test
    fun derivesSetCountAndNamesFromCurrentMarkerMemberships() {
        val state = MarkerDetailStateFactory(searchFixtureCatalog()).create("ohuhu_former:b030")

        assertEquals(2, state.markerSets.size)
        assertEquals(
            listOf("48 Pastel Sweetness", "320 Colors"),
            state.markerSets.map { it.name },
        )
    }
}
