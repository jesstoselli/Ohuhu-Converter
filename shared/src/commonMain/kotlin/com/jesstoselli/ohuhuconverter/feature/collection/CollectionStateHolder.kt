package com.jesstoselli.ohuhuconverter.feature.collection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class CollectionStateHolder(
    private val repository: CollectionRepository,
) {
    var state by mutableStateOf(CollectionUiState(markerIds = repository.markerIds))
        private set

    fun contains(markerId: String): Boolean = markerId in state.markerIds

    fun setState(markerIds: Collection<String>): SetOwnership {
        if (markerIds.isEmpty()) return SetOwnership.Empty
        val owned = markerIds.count(::contains)
        return when (owned) {
            0 -> SetOwnership.Empty
            markerIds.size -> SetOwnership.Complete
            else -> SetOwnership.Partial
        }
    }

    fun toggleMarker(markerId: String) {
        val updated = state.markerIds.toMutableSet().apply {
            if (!add(markerId)) remove(markerId)
        }
        persist(updated)
    }

    fun toggleSet(markerIds: Collection<String>) {
        val updated = state.markerIds.toMutableSet()
        if (setState(markerIds) == SetOwnership.Complete) {
            updated.removeAll(markerIds.toSet())
        } else {
            updated.addAll(markerIds)
        }
        persist(updated)
    }

    fun clearMessage() {
        state = state.copy(message = null)
    }

    private fun persist(markerIds: Set<String>) {
        val persisted = repository.replace(markerIds)
        state = CollectionUiState(
            markerIds = repository.markerIds,
            message = if (persisted) null else CollectionMessage.StorageError,
        )
    }
}
