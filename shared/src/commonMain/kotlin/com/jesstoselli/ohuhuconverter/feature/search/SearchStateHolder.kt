package com.jesstoselli.ohuhuconverter.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jesstoselli.ohuhuconverter.search.SearchIndex
import com.jesstoselli.ohuhuconverter.search.SearchQueryState

class SearchStateHolder(private val index: SearchIndex) {
    var state by mutableStateOf(SearchUiState())
        private set

    fun updateQuery(query: String) {
        val response = index.search(query)
        val content = when (response.state) {
            SearchQueryState.Empty -> SearchContent.Landing
            SearchQueryState.Results -> SearchContent.Results(response.groups)
            SearchQueryState.NoResults -> SearchContent.NoResults
        }
        state = SearchUiState(query = query, content = content)
    }
}
