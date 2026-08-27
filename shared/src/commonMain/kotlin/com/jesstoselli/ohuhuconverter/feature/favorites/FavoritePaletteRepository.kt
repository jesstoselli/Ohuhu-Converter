package com.jesstoselli.ohuhuconverter.feature.favorites

import com.jesstoselli.ohuhuconverter.platform.FavoritePaletteStorage
import kotlinx.serialization.json.Json

class FavoritePaletteRepository(
    private val storage: FavoritePaletteStorage,
    private val now: () -> Long,
) {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private var envelope = loadEnvelope()

    val favorites: List<FavoritePalette>
        get() = envelope.favorites.sortedByDescending { it.createdAtEpochMillis }

    fun save(draft: FavoritePaletteDraft): SaveFavoriteResult {
        val markerIds = draft.markerIds.distinct()
        if (markerIds.isEmpty()) return SaveFavoriteResult.StorageError
        val markerSet = markerIds.toSet()
        if (envelope.favorites.any { it.markerIds.size == markerIds.size && it.markerIds.toSet() == markerSet }) {
            return SaveFavoriteResult.Duplicate
        }

        val customName = draft.customName?.trim()?.takeIf(String::isNotEmpty)
        val automaticIndex = if (customName == null) {
            envelope.favorites.asSequence()
                .filter { it.customName == null }
                .maxOfOrNull { it.automaticIndex }
                ?.plus(1) ?: 1
        } else {
            0
        }
        val createdAt = now()
        val favorite = FavoritePalette(
            id = "favorite-${envelope.nextSequence}-$createdAt",
            customName = customName,
            automaticIndex = automaticIndex,
            markerIds = markerIds,
            size = draft.settings.size,
            style = draft.settings.style,
            setId = draft.settings.setId,
            collectionOnly = draft.settings.collectionOnly,
            harmony = draft.settings.harmony,
            createdAtEpochMillis = createdAt,
        )
        val updated = envelope.copy(
            nextSequence = envelope.nextSequence + 1,
            favorites = envelope.favorites + favorite,
        )
        if (!persist(updated)) return SaveFavoriteResult.StorageError
        envelope = updated
        return SaveFavoriteResult.Saved(favorite)
    }

    fun remove(id: String): Boolean {
        val remaining = envelope.favorites.filterNot { it.id == id }
        if (remaining.size == envelope.favorites.size) return false
        val updated = envelope.copy(favorites = remaining)
        if (!persist(updated)) return false
        envelope = updated
        return true
    }

    fun rename(id: String, customName: String?): Boolean {
        val index = envelope.favorites.indexOfFirst { it.id == id }
        if (index == -1) return false
        val favorite = envelope.favorites[index].copy(
            customName = customName?.trim()?.takeIf(String::isNotEmpty),
        )
        val updated = envelope.copy(
            favorites = envelope.favorites.toMutableList().apply { set(index, favorite) },
        )
        if (!persist(updated)) return false
        envelope = updated
        return true
    }

    private fun loadEnvelope(): FavoritePaletteEnvelope = runCatching {
        val raw = storage.read()?.takeIf(String::isNotBlank) ?: return@runCatching FavoritePaletteEnvelope()
        json.decodeFromString<FavoritePaletteEnvelope>(raw).takeIf { it.schemaVersion == SCHEMA_VERSION }
            ?: FavoritePaletteEnvelope()
    }.getOrDefault(FavoritePaletteEnvelope())

    private fun persist(value: FavoritePaletteEnvelope): Boolean = runCatching {
        storage.write(json.encodeToString(value))
    }.getOrDefault(false)

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
