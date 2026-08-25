package com.jesstoselli.ohuhuconverter.feature.nearest

import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor

data class NearestColorMatch(
    val currentMarker: MarkerIdentity,
    val formerMarker: MarkerIdentity?,
    val copicReferences: List<MarkerIdentity>,
    val color: OhuhuColor,
    val deltaE: Double,
)

sealed interface NearestColorResult {
    data object InvalidHex : NearestColorResult
    data class Success(
        val normalizedHex: String,
        val matches: List<NearestColorMatch>,
    ) : NearestColorResult
}

class NearestColorFinder(catalog: Catalog) {
    private val markersById = catalog.markers.associateBy(MarkerIdentity::id)
    private val matches = catalog.matches
    private val colors = catalog.ohuhuColors.mapNotNull { color ->
        val marker = markersById[color.currentMarkerId] ?: return@mapNotNull null
        val lab = hexToLab(color.hex) ?: return@mapNotNull null
        IndexedColor(marker, color, lab)
    }

    fun find(hex: String, limit: Int = 5): NearestColorResult {
        val target = hexToLab(hex) ?: return NearestColorResult.InvalidHex
        val normalizedHex = "#${hex.trim().removePrefix("#").uppercase()}"
        val nearest = colors.asSequence()
            .map { indexed -> indexed to deltaE2000(target, indexed.lab) }
            .sortedWith(compareBy({ it.second }, { it.first.marker.code }))
            .take(limit.coerceAtLeast(0))
            .map { (indexed, distance) -> indexed.toMatch(distance) }
            .toList()
        return NearestColorResult.Success(normalizedHex, nearest)
    }

    private fun IndexedColor.toMatch(distance: Double): NearestColorMatch {
        val relatedIds = setOf(color.currentMarkerId, color.formerMarkerId)
        val copic = matches.asSequence()
            .filter { it.sourceMarkerId in relatedIds || it.targetMarkerId in relatedIds }
            .mapNotNull { match ->
                val otherId = if (match.sourceMarkerId in relatedIds) match.targetMarkerId else match.sourceMarkerId
                markersById[otherId]?.takeIf { it.system == MarkerSystem.Copic }
            }
            .distinctBy { it.id }
            .sortedBy { it.code }
            .toList()
        return NearestColorMatch(
            currentMarker = marker,
            formerMarker = markersById[color.formerMarkerId],
            copicReferences = copic,
            color = color,
            deltaE = distance,
        )
    }

    private data class IndexedColor(
        val marker: MarkerIdentity,
        val color: OhuhuColor,
        val lab: LabColor,
    )
}
