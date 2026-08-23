package com.jesstoselli.ohuhuconverter.search

import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem

class SearchIndex(catalog: Catalog) {
    private val entries = catalog.markers.map(::IndexedMarker)

    fun search(query: String): SearchResponse {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            return SearchResponse(query = query, state = SearchQueryState.Empty, groups = emptyList())
        }

        val normalizedCodeQuery = normalizeCode(query)
        val normalizedNameQuery = normalizeName(query)
        val hits = entries.mapNotNull { entry ->
            val matchKind = when {
                entry.normalizedCode == normalizedCodeQuery -> MatchKind.ExactCode
                entry.normalizedName?.startsWith(normalizedNameQuery) == true -> MatchKind.NamePrefix
                entry.normalizedName?.contains(normalizedNameQuery) == true -> MatchKind.NameSubstring
                else -> null
            }
            matchKind?.let { SearchHit(marker = entry.marker, matchKind = it) }
        }

        if (hits.isEmpty()) {
            return SearchResponse(query = query, state = SearchQueryState.NoResults, groups = emptyList())
        }

        val sortedHits = hits.sortedWith(
            compareBy<SearchHit>(
                { it.matchKind.rank },
                { systemRank.getValue(it.marker.system) },
                { normalizeCode(it.marker.code) },
                { it.marker.id },
            )
        )
        val groups = systemOrder.mapNotNull { system ->
            sortedHits
                .filter { it.marker.system == system }
                .takeIf(List<SearchHit>::isNotEmpty)
                ?.let { SearchGroup(system = system, hits = it) }
        }

        return SearchResponse(query = query, state = SearchQueryState.Results, groups = groups)
    }

    private data class IndexedMarker(
        val marker: MarkerIdentity,
        val normalizedCode: String = normalizeCode(marker.code),
        val normalizedName: String? = marker.name?.let(::normalizeName),
    )

    private companion object {
        val systemOrder = listOf(
            MarkerSystem.OhuhuCurrent,
            MarkerSystem.OhuhuFormer,
            MarkerSystem.Copic,
        )
        val systemRank = systemOrder.withIndex().associate { (index, system) -> system to index }
    }
}
