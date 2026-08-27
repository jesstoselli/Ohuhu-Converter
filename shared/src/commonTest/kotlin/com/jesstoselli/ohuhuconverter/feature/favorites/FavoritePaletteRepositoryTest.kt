package com.jesstoselli.ohuhuconverter.feature.favorites

import com.jesstoselli.ohuhuconverter.feature.palette.PaletteSettings
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteHarmony
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteStyle
import com.jesstoselli.ohuhuconverter.platform.FavoritePaletteStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FavoritePaletteRepositoryTest {
    @Test
    fun persistsAndReloadsNewestFirst() {
        val storage = MemoryStorage()
        var now = 100L
        val repository = FavoritePaletteRepository(storage, now = { now++ })

        repository.save(draft("First", listOf("a", "b")))
        repository.save(draft("Second", listOf("c", "d")))

        val reloaded = FavoritePaletteRepository(storage, now = { 999L })
        assertEquals(listOf("Second", "First"), reloaded.favorites.map { it.customName })
        assertEquals(PaletteStyle.Summer, reloaded.favorites.first().style)
        assertEquals("set-24", reloaded.favorites.first().setId)
        assertEquals(PaletteHarmony.Complementary, reloaded.favorites.first().harmony)
    }

    @Test
    fun oldFavoriteWithoutHarmonyDefaultsToRandom() {
        val raw = """{"schemaVersion":1,"nextSequence":2,"favorites":[{"id":"favorite-1","customName":null,"automaticIndex":1,"markerIds":["a","b","c"],"size":3,"style":"All","setId":null,"collectionOnly":false,"createdAtEpochMillis":100}]}"""

        val favorite = FavoritePaletteRepository(MemoryStorage(raw), now = { 200L }).favorites.single()

        assertEquals(PaletteHarmony.None, favorite.harmony)
    }

    @Test
    fun blankNamesReceiveCollisionFreeAutomaticIndexes() {
        val repository = FavoritePaletteRepository(MemoryStorage(), now = { 100L })

        val first = assertIs<SaveFavoriteResult.Saved>(repository.save(draft("  ", listOf("a")))).favorite
        repository.save(draft("Custom", listOf("b")))
        val second = assertIs<SaveFavoriteResult.Saved>(repository.save(draft(null, listOf("c")))).favorite

        assertEquals(1, first.automaticIndex)
        assertEquals(2, second.automaticIndex)
        assertEquals(0, repository.favorites.first { it.customName == "Custom" }.automaticIndex)
    }

    @Test
    fun duplicateMarkerSetIsRejectedRegardlessOfOrderOrName() {
        val repository = FavoritePaletteRepository(MemoryStorage(), now = { 100L })
        assertIs<SaveFavoriteResult.Saved>(repository.save(draft("One", listOf("a", "b"))))

        assertEquals(SaveFavoriteResult.Duplicate, repository.save(draft("Two", listOf("b", "a"))))
        assertEquals(1, repository.favorites.size)
    }

    @Test
    fun repeatedCustomNamesAreAllowedForDifferentPalettes() {
        val repository = FavoritePaletteRepository(MemoryStorage(), now = { 100L })

        assertIs<SaveFavoriteResult.Saved>(repository.save(draft("Trip", listOf("a"))))
        assertIs<SaveFavoriteResult.Saved>(repository.save(draft("Trip", listOf("b"))))

        assertEquals(2, repository.favorites.size)
    }

    @Test
    fun removesFavoriteAndPersistsRemoval() {
        val storage = MemoryStorage()
        val repository = FavoritePaletteRepository(storage, now = { 100L })
        val saved = assertIs<SaveFavoriteResult.Saved>(repository.save(draft(null, listOf("a")))).favorite

        assertTrue(repository.remove(saved.id))
        assertTrue(FavoritePaletteRepository(storage, now = { 200L }).favorites.isEmpty())
    }

    @Test
    fun renamesFavoriteAndRestoresAutomaticNameWhenBlank() {
        val storage = MemoryStorage()
        val repository = FavoritePaletteRepository(storage, now = { 100L })
        val saved = assertIs<SaveFavoriteResult.Saved>(repository.save(draft(null, listOf("a")))).favorite

        assertTrue(repository.rename(saved.id, "  Ocean breeze  "))
        assertEquals("Ocean breeze", repository.favorites.single().customName)
        assertEquals("Ocean breeze", FavoritePaletteRepository(storage, now = { 200L }).favorites.single().customName)

        assertTrue(repository.rename(saved.id, "   "))
        assertEquals(null, repository.favorites.single().customName)
        assertEquals(saved.automaticIndex, repository.favorites.single().automaticIndex)
    }

    @Test
    fun failedWritesDoNotChangeMemory() {
        val storage = MemoryStorage(canWrite = false)
        val repository = FavoritePaletteRepository(storage, now = { 100L })

        assertEquals(SaveFavoriteResult.StorageError, repository.save(draft(null, listOf("a"))))
        assertTrue(repository.favorites.isEmpty())
    }

    @Test
    fun failedRemovalDoesNotChangeMemory() {
        val storage = MemoryStorage()
        val repository = FavoritePaletteRepository(storage, now = { 100L })
        val saved = assertIs<SaveFavoriteResult.Saved>(repository.save(draft(null, listOf("a")))).favorite
        storage.canWrite = false

        assertEquals(false, repository.remove(saved.id))
        assertEquals(listOf(saved), repository.favorites)
    }

    @Test
    fun invalidOrUnsupportedJsonLoadsAsEmpty() {
        assertTrue(FavoritePaletteRepository(MemoryStorage("not-json"), now = { 1L }).favorites.isEmpty())
        assertTrue(
            FavoritePaletteRepository(
                MemoryStorage("""{"schemaVersion":99,"nextSequence":1,"favorites":[]}"""),
                now = { 1L },
            ).favorites.isEmpty(),
        )
    }

    private fun draft(name: String?, markerIds: List<String>) = FavoritePaletteDraft(
        customName = name,
        markerIds = markerIds,
        settings = PaletteSettings(
            size = markerIds.size,
            style = PaletteStyle.Summer,
            setId = "set-24",
            harmony = PaletteHarmony.Complementary,
        ),
    )
}

private class MemoryStorage(
    var value: String? = null,
    var canWrite: Boolean = true,
) : FavoritePaletteStorage {
    override fun read(): String? = value

    override fun write(value: String): Boolean {
        if (!canWrite) return false
        this.value = value
        return true
    }
}
