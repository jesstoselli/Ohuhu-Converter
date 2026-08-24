package com.jesstoselli.ohuhuconverter.feature.sets

import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSet
import com.jesstoselli.ohuhuconverter.domain.MarkerSetMembership
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.ReviewStatus
import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkerSetBrowserFactoryTest {
    @Test
    fun keepsCatalogSetOrderAndUsesTheFirstSetInitially() {
        val state = MarkerSetBrowserFactory(searchFixtureCatalog()).create()

        assertEquals(
            listOf("set:48-pastel-sweetness", "set:320-colors"),
            state.listings.map { it.set.id },
        )
        assertEquals("set:48-pastel-sweetness", state.initialSetId)
    }

    @Test
    fun listsOnlyCurrentOhuhuIdentities() {
        val catalog =
            searchFixtureCatalog().copy(
                setMemberships =
                    searchFixtureCatalog().setMemberships +
                        MarkerSetMembership(
                            markerId = "ohuhu_former:b030",
                            setId = "set:48-pastel-sweetness",
                        ),
            )

        val listing = MarkerSetBrowserFactory(catalog).create().listing("set:48-pastel-sweetness")

        assertEquals(listOf("ohuhu_current:b03"), listing?.markers?.map { it.id })
    }

    @Test
    fun sortsCurrentCodesNaturallyWithinEachSet() {
        val set = MarkerSet(id = "set:test", name = "Test Set", expectedSize = 4)
        val markers = listOf(currentMarker("B10"), currentMarker("B2"), currentMarker("B015"), currentMarker("B05"))
        val catalog =
            searchFixtureCatalog().copy(
                markers = searchFixtureCatalog().markers + markers,
                markerSets = listOf(set),
                setMemberships = markers.map { MarkerSetMembership(markerId = it.id, setId = set.id) },
            )

        val listing = MarkerSetBrowserFactory(catalog).create().listing(set.id)

        assertEquals(listOf("B2", "B05", "B10", "B015"), listing?.markers?.map { it.code })
    }

    private fun currentMarker(code: String) =
        MarkerIdentity(
            id = "ohuhu_current:${code.lowercase()}",
            system = MarkerSystem.OhuhuCurrent,
            code = code,
            name = "Color $code",
            reviewStatus = ReviewStatus.Verified,
            sourceOnly = false,
        )
}
