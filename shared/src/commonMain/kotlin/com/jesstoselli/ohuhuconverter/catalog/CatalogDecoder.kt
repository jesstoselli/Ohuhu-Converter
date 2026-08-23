package com.jesstoselli.ohuhuconverter.catalog

import com.jesstoselli.ohuhuconverter.domain.Catalog
import kotlinx.serialization.json.Json

class UnsupportedCatalogSchema(val actualVersion: Int) :
    IllegalArgumentException("Unsupported catalog schema version: $actualVersion")

class CatalogDecoder {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    fun decode(text: String): Catalog {
        val catalog = json.decodeFromString<Catalog>(text)
        if (catalog.metadata.schemaVersion != SupportedSchemaVersion) {
            throw UnsupportedCatalogSchema(catalog.metadata.schemaVersion)
        }
        return catalog
    }

    private companion object {
        const val SupportedSchemaVersion = 1
    }
}
