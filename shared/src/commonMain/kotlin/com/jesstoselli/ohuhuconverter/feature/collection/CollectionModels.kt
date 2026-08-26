package com.jesstoselli.ohuhuconverter.feature.collection

import kotlinx.serialization.Serializable

enum class SetOwnership { Empty, Partial, Complete }

enum class CollectionMessage { StorageError }

data class CollectionUiState(
    val markerIds: Set<String> = emptySet(),
    val message: CollectionMessage? = null,
)

@Serializable
internal data class CollectionEnvelope(
    val schemaVersion: Int = 1,
    val markerIds: Set<String> = emptySet(),
)
