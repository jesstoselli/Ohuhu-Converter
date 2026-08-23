package com.jesstoselli.ohuhuconverter.search

import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem

enum class MatchKind(val rank: Int) {
    ExactCode(0),
    NamePrefix(1),
    NameSubstring(2),
}

enum class SearchQueryState {
    Empty,
    Results,
    NoResults,
}

data class SearchHit(
    val marker: MarkerIdentity,
    val matchKind: MatchKind,
)

data class SearchGroup(
    val system: MarkerSystem,
    val hits: List<SearchHit>,
)

data class SearchResponse(
    val query: String,
    val state: SearchQueryState,
    val groups: List<SearchGroup>,
)
