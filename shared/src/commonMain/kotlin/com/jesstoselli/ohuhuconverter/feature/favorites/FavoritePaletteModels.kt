package com.jesstoselli.ohuhuconverter.feature.favorites

import com.jesstoselli.ohuhuconverter.feature.palette.PaletteSettings
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteHarmony
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteStyle
import kotlinx.serialization.Serializable

@Serializable
data class FavoritePalette(
    val id: String,
    val customName: String? = null,
    val automaticIndex: Int,
    val markerIds: List<String>,
    val size: Int,
    val style: PaletteStyle,
    val setId: String? = null,
    val collectionOnly: Boolean = false,
    val harmony: PaletteHarmony = PaletteHarmony.None,
    val createdAtEpochMillis: Long,
)

data class FavoritePaletteDraft(
    val customName: String?,
    val markerIds: List<String>,
    val settings: PaletteSettings,
)

sealed interface SaveFavoriteResult {
    data class Saved(val favorite: FavoritePalette) : SaveFavoriteResult
    data object Duplicate : SaveFavoriteResult
    data object StorageError : SaveFavoriteResult
}

@Serializable
internal data class FavoritePaletteEnvelope(
    val schemaVersion: Int = 1,
    val nextSequence: Long = 1,
    val favorites: List<FavoritePalette> = emptyList(),
)
