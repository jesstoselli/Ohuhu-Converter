package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PaletteDraftSlot(val markerId: String, val locked: Boolean)

@Serializable
data class PaletteDraftEnvelope(
    val schemaVersion: Int = 1,
    val size: Int = 5,
    val style: PaletteStyle = PaletteStyle.All,
    val setId: String? = null,
    val collectionOnly: Boolean = false,
    val harmony: PaletteHarmony = PaletteHarmony.None,
    val slots: List<PaletteDraftSlot> = emptyList(),
)

class PaletteDraftRepository(private val storage: AppLocalStorage) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    var draft: PaletteDraftEnvelope = loadDraft()
        private set

    fun replace(draft: PaletteDraftEnvelope): Boolean {
        this.draft = draft
        return runCatching { storage.write(STORAGE_KEY, json.encodeToString(draft)) }.getOrDefault(false)
    }

    private fun loadDraft(): PaletteDraftEnvelope = runCatching {
        val raw = storage.read(STORAGE_KEY)?.takeIf(String::isNotBlank)
            ?: return@runCatching PaletteDraftEnvelope()
        json.decodeFromString<PaletteDraftEnvelope>(raw).takeIf { it.schemaVersion == SCHEMA_VERSION }
            ?: PaletteDraftEnvelope()
    }.getOrDefault(PaletteDraftEnvelope())

    private companion object {
        const val SCHEMA_VERSION = 1
        const val STORAGE_KEY = "palette_draft_json"
    }
}
