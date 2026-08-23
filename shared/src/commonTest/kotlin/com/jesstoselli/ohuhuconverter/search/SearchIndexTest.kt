package com.jesstoselli.ohuhuconverter.search

import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchIndexTest {
    private val index = SearchIndex(searchFixtureCatalog())

    @Test
    fun exactCodeRanksBeforeNameMatches() {
        val response = index.search("B05")

        assertEquals("B05", response.groups.first().hits.first().marker.code)
        assertEquals(MatchKind.ExactCode, response.groups.first().hits.first().matchKind)
    }

    @Test
    fun sameCodeIsGroupedBySystemInsteadOfGuessed() {
        val response = index.search("120")

        assertEquals(
            listOf(MarkerSystem.OhuhuCurrent, MarkerSystem.OhuhuFormer, MarkerSystem.Copic),
            response.groups.map(SearchGroup::system),
        )
    }

    @Test
    fun namePrefixRanksBeforeSubstring() {
        val response = index.search("blue")
        val kinds = response.groups.flatMap { it.hits }.map { it.matchKind }

        assertTrue(kinds.indexOf(MatchKind.NamePrefix) < kinds.lastIndexOf(MatchKind.NameSubstring))
    }

    @Test
    fun blankQueryReturnsEmptyLandingState() {
        assertEquals(SearchQueryState.Empty, index.search("   ").state)
    }

    @Test
    fun unknownQueryReturnsNoResults() {
        assertEquals(SearchQueryState.NoResults, index.search("not-a-marker").state)
    }
}
