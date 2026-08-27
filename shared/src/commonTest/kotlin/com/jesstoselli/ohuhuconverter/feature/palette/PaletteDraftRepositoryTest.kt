package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PaletteDraftRepositoryTest {
    @Test
    fun oldDraftWithoutHarmonyDefaultsToRandom() {
        val oldJson = """{"schemaVersion":1,"size":5,"style":"All","setId":null,"collectionOnly":false,"slots":[]}"""
        val repository = PaletteDraftRepository(DraftMemoryStorage(initialValue = oldJson))

        assertEquals(PaletteHarmony.None, repository.draft.harmony)
    }

    @Test
    fun persistsSelectedHarmony() {
        val storage = DraftMemoryStorage()

        PaletteDraftRepository(storage).replace(PaletteDraftEnvelope(harmony = PaletteHarmony.Analogous))

        assertEquals(PaletteHarmony.Analogous, PaletteDraftRepository(storage).draft.harmony)
    }

    @Test
    fun persistsAndRestoresDraft() {
        val storage = DraftMemoryStorage()
        val draft = PaletteDraftEnvelope(
            size = 3,
            slots = listOf(PaletteDraftSlot("marker-a", locked = true)),
        )

        PaletteDraftRepository(storage).replace(draft)

        assertEquals(draft, PaletteDraftRepository(storage).draft)
    }

    @Test
    fun failedWriteKeepsDraftInMemory() {
        val repository = PaletteDraftRepository(DraftMemoryStorage(writeSucceeds = false))
        val draft = PaletteDraftEnvelope(size = 4)

        assertFalse(repository.replace(draft))
        assertEquals(draft, repository.draft)
    }
}

private class DraftMemoryStorage(
    private val writeSucceeds: Boolean = true,
    initialValue: String? = null,
) : AppLocalStorage {
    private val values = mutableMapOf<String, String>().apply {
        if (initialValue != null) put("palette_draft_json", initialValue)
    }
    override fun read(key: String): String? = values[key]
    override fun write(key: String, value: String): Boolean {
        if (!writeSucceeds) return false
        values[key] = value
        return true
    }
}
