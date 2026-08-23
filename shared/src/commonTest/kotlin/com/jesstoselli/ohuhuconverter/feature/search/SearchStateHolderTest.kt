package com.jesstoselli.ohuhuconverter.feature.search

import com.jesstoselli.ohuhuconverter.search.SearchIndex
import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SearchStateHolderTest {
    @Test
    fun startsWithExamplesThenShowsGroupedResults() {
        val holder = SearchStateHolder(SearchIndex(searchFixtureCatalog()))
        assertIs<SearchContent.Landing>(holder.state.content)

        holder.updateQuery("120")

        val results = assertIs<SearchContent.Results>(holder.state.content)
        assertEquals(3, results.groups.size)
    }

    @Test
    fun unmatchedQueryShowsActionableEmptyState() {
        val holder = SearchStateHolder(SearchIndex(searchFixtureCatalog()))

        holder.updateQuery("not-a-marker")

        assertIs<SearchContent.NoResults>(holder.state.content)
    }
}
