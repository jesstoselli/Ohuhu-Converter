package com.jesstoselli.ohuhuconverter.feature.favorites

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteGenerator
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteUiState

enum class FavoritesMessage {
    Saved,
    Duplicate,
    StorageError,
    TooFewColors,
}

data class FavoritesUiState(
    val favorites: List<FavoritePalette> = emptyList(),
    val message: FavoritesMessage? = null,
)

class FavoritesStateHolder(
    private val repository: FavoritePaletteRepository,
    private val generator: PaletteGenerator,
) {
    var state by mutableStateOf(FavoritesUiState(favorites = visibleFavorites()))
        private set

    val nextAutomaticIndex: Int
        get() = state.favorites.asSequence()
            .filter { it.customName == null }
            .maxOfOrNull { it.automaticIndex }
            ?.plus(1) ?: 1

    fun save(palette: PaletteUiState, customName: String?) {
        if (palette.slots.size < 3) {
            state = state.copy(message = FavoritesMessage.TooFewColors)
            return
        }
        val result = repository.save(
            FavoritePaletteDraft(
                customName = customName,
                markerIds = palette.slots.map { it.entry.marker.id },
                settings = palette.settings,
            ),
        )
        state = when (result) {
            is SaveFavoriteResult.Saved -> FavoritesUiState(visibleFavorites(), FavoritesMessage.Saved)
            SaveFavoriteResult.Duplicate -> state.copy(message = FavoritesMessage.Duplicate)
            SaveFavoriteResult.StorageError -> state.copy(message = FavoritesMessage.StorageError)
        }
    }

    fun remove(id: String): Boolean {
        if (!repository.remove(id)) {
            state = state.copy(message = FavoritesMessage.StorageError)
            return false
        }
        state = FavoritesUiState(favorites = visibleFavorites())
        return true
    }

    fun rename(id: String, customName: String?): Boolean {
        if (!repository.rename(id, customName)) {
            state = state.copy(message = FavoritesMessage.StorageError)
            return false
        }
        state = FavoritesUiState(favorites = visibleFavorites())
        return true
    }

    fun clearMessage() {
        state = state.copy(message = null)
    }

    fun entriesFor(favorite: FavoritePalette): List<PaletteEntry> = generator.resolveEntries(favorite.markerIds)

    private fun visibleFavorites(): List<FavoritePalette> = repository.favorites.filter {
        generator.resolveEntries(it.markerIds).isNotEmpty()
    }
}
