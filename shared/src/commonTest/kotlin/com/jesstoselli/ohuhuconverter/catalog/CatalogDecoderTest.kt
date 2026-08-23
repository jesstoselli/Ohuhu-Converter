package com.jesstoselli.ohuhuconverter.catalog

import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.validCatalogJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CatalogDecoderTest {
    private val decoder = CatalogDecoder()

    @Test
    fun decodesMarkerSystemsDirectionalMatchAndSets() {
        val catalog = decoder.decode(validCatalogJson)

        assertEquals(1, catalog.metadata.schemaVersion)
        assertEquals(MarkerSystem.Copic, catalog.markers.first().system)
        assertEquals("copic:b00", catalog.matches.single().sourceMarkerId)
        assertEquals("ohuhu_former:b030", catalog.matches.single().targetMarkerId)
        assertEquals(2, catalog.markerSets.size)
        assertEquals(2, catalog.setMemberships.size)
    }

    @Test
    fun rejectsUnsupportedSchemaVersion() {
        val error = assertFailsWith<UnsupportedCatalogSchema> {
            decoder.decode(validCatalogJson.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"))
        }

        assertEquals(2, error.actualVersion)
    }
}
