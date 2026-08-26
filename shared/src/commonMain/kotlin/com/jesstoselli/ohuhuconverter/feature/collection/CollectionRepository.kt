package com.jesstoselli.ohuhuconverter.feature.collection

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlinx.serialization.json.Json

class CollectionRepository(
    private val storage: AppLocalStorage,
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private var envelope = loadEnvelope()

    val markerIds: Set<String>
        get() = envelope.markerIds

    fun replace(markerIds: Set<String>): Boolean {
        envelope = envelope.copy(markerIds = markerIds)
        return runCatching {
            storage.write(STORAGE_KEY, json.encodeToString(envelope))
        }.getOrDefault(false)
    }

    private fun loadEnvelope(): CollectionEnvelope = runCatching {
        val raw = storage.read(STORAGE_KEY)?.takeIf(String::isNotBlank)
            ?: return@runCatching CollectionEnvelope()
        json.decodeFromString<CollectionEnvelope>(raw).takeIf { it.schemaVersion == SCHEMA_VERSION }
            ?: CollectionEnvelope()
    }.getOrDefault(CollectionEnvelope())

    private companion object {
        const val SCHEMA_VERSION = 1
        const val STORAGE_KEY = "marker_collection_json"
    }
}
