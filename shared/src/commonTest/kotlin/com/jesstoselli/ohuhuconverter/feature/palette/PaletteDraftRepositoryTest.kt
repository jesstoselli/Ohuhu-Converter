package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PaletteDraftRepositoryTest {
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
) : AppLocalStorage {
    private val values = mutableMapOf<String, String>()
    override fun read(key: String): String? = values[key]
    override fun write(key: String, value: String): Boolean {
        if (!writeSucceeds) return false
        values[key] = value
        return true
    }
}
