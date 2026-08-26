package com.jesstoselli.ohuhuconverter.feature.collection

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CollectionRepositoryTest {
    @Test
    fun persistsAndRestoresMarkerIds() {
        val storage = MemoryStorage()
        CollectionRepository(storage).replace(setOf("a", "b"))

        assertEquals(setOf("a", "b"), CollectionRepository(storage).markerIds)
    }

    @Test
    fun failedWriteKeepsNewStateInMemory() {
        val repository = CollectionRepository(MemoryStorage(writeSucceeds = false))

        assertFalse(repository.replace(setOf("a")))
        assertEquals(setOf("a"), repository.markerIds)
    }

    @Test
    fun corruptPayloadFallsBackToEmptyCollection() {
        val repository = CollectionRepository(MemoryStorage(initial = "not-json"))

        assertEquals(emptySet(), repository.markerIds)
    }
}

private class MemoryStorage(
    initial: String? = null,
    private val writeSucceeds: Boolean = true,
) : AppLocalStorage {
    private val values = mutableMapOf<String, String>().apply {
        initial?.let { put("marker_collection_json", it) }
    }

    override fun read(key: String): String? = values[key]

    override fun write(key: String, value: String): Boolean {
        if (!writeSucceeds) return false
        values[key] = value
        return true
    }
}
