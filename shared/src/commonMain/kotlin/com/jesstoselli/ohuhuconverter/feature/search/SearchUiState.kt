package com.jesstoselli.ohuhuconverter.feature.search

import com.jesstoselli.ohuhuconverter.search.SearchGroup

data class SearchUiState(
    val query: String = "",
    val content: SearchContent = SearchContent.Landing,
)

sealed interface SearchContent {
    data object Landing : SearchContent
    data class Results(val groups: List<SearchGroup>) : SearchContent
    data object NoResults : SearchContent
}
