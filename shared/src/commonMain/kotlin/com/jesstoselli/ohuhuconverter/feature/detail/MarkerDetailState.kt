package com.jesstoselli.ohuhuconverter.feature.detail

import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.ColorMatch
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSet
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor

data class ResolvedMatch(
    val marker: MarkerIdentity,
    val match: ColorMatch,
)

data class MarkerDetailState(
    val selectedMarker: MarkerIdentity,
    val currentIdentity: MarkerIdentity?,
    val formerIdentity: MarkerIdentity?,
    val colorMetadata: OhuhuColor?,
    val outgoingMatches: List<ResolvedMatch>,
    val incomingMatches: List<ResolvedMatch>,
    val markerSets: List<MarkerSet>,
)

class MarkerDetailStateFactory(private val catalog: Catalog) {
    private val markersById = catalog.markers.associateBy(MarkerIdentity::id)
    private val colorsByMarkerId = buildMap {
        catalog.ohuhuColors.forEach { color ->
            put(color.currentMarkerId, color)
            put(color.formerMarkerId, color)
        }
    }
    private val setsById = catalog.markerSets.associateBy(MarkerSet::id)
    private val setOrder = catalog.markerSets.mapIndexed { index, set -> set.id to index }.toMap()
    private val setIdsByMarkerId = catalog.setMemberships.groupBy(
        keySelector = { it.markerId },
        valueTransform = { it.setId },
    )

    fun create(markerId: String): MarkerDetailState {
        val selected = requireNotNull(markersById[markerId]) { "Unknown marker: $markerId" }
        val color = colorsByMarkerId[markerId]
        val current = color?.currentMarkerId?.let(markersById::get)
            ?: selected.takeIf { it.system == MarkerSystem.OhuhuCurrent }
        val former = color?.formerMarkerId?.let(markersById::get)
            ?: selected.takeIf { it.system == MarkerSystem.OhuhuFormer }
        val relatedIds = buildSet {
            add(selected.id)
            current?.id?.let(::add)
            former?.id?.let(::add)
        }

        val outgoing = catalog.matches
            .asSequence()
            .filter { it.sourceMarkerId in relatedIds }
            .mapNotNull { match -> markersById[match.targetMarkerId]?.let { ResolvedMatch(it, match) } }
            .sortedWith(compareBy({ it.marker.system.ordinal }, { it.marker.code }, { it.match.id }))
            .toList()
        val incoming = catalog.matches
            .asSequence()
            .filter { it.targetMarkerId in relatedIds }
            .mapNotNull { match -> markersById[match.sourceMarkerId]?.let { ResolvedMatch(it, match) } }
            .sortedWith(compareBy({ it.marker.system.ordinal }, { it.marker.code }, { it.match.id }))
            .toList()
        val sets = current?.id
            ?.let(setIdsByMarkerId::get)
            .orEmpty()
            .mapNotNull(setsById::get)
            .distinctBy(MarkerSet::id)
            .sortedBy { setOrder[it.id] }

        return MarkerDetailState(
            selectedMarker = selected,
            currentIdentity = current,
            formerIdentity = former,
            colorMetadata = color,
            outgoingMatches = outgoing,
            incomingMatches = incoming,
            markerSets = sets,
        )
    }
}
