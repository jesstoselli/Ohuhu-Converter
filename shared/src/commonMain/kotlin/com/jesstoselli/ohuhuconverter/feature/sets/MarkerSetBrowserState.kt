package com.jesstoselli.ohuhuconverter.feature.sets

import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSet
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.compareMarkerCodes

data class MarkerSetListing(
    val set: MarkerSet,
    val markers: List<MarkerIdentity>,
)

data class MarkerSetBrowserState(
    val listings: List<MarkerSetListing>,
) {
    val initialSetId: String? = listings.firstOrNull()?.set?.id

    fun listing(setId: String): MarkerSetListing? = listings.firstOrNull { it.set.id == setId }
}

class MarkerSetBrowserFactory(
    catalog: Catalog,
) {
    private val markersById = catalog.markers.associateBy { it.id }
    private val membershipsBySetId = catalog.setMemberships.groupBy { it.setId }
    private val markerSets = catalog.markerSets

    fun create(): MarkerSetBrowserState =
        MarkerSetBrowserState(
            listings =
                markerSets.map { markerSet ->
                    MarkerSetListing(
                        set = markerSet,
                        markers =
                            membershipsBySetId[markerSet.id]
                                .orEmpty()
                                .mapNotNull { membership -> markersById[membership.markerId] }
                                .filter { marker -> marker.system == MarkerSystem.OhuhuCurrent }
                                .distinctBy { marker -> marker.id }
                                .sortedWith(compareByNaturalCode()),
                    )
                },
        )
}

private fun compareByNaturalCode(): Comparator<MarkerIdentity> =
    Comparator { left, right -> compareMarkerCodes(left.code, right.code) }
