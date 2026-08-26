package com.jesstoselli.ohuhuconverter.feature.favorites

import com.jesstoselli.ohuhuconverter.feature.palette.PaletteGenerator
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteSettings
import com.jesstoselli.ohuhuconverter.feature.palette.PaletteStateHolder
import com.jesstoselli.ohuhuconverter.platform.FavoritePaletteStorage
import com.jesstoselli.ohuhuconverter.paletteFixtureCatalog
import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FavoritesStateHolderTest {
    @Test
    fun savesCurrentPaletteAndReportsDuplicate() {
        val storage = StateMemoryStorage()
        val repository = FavoritePaletteRepository(storage, now = { 100L })
        val generator = PaletteGenerator(paletteFixtureCatalog(3))
        val palette = PaletteStateHolder(generator, Random(1)).apply { generate() }
        val holder = FavoritesStateHolder(repository, generator)

        holder.save(palette.state, "My blue")
        assertEquals("My blue", holder.state.favorites.single().customName)
        assertEquals(FavoritesMessage.Saved, holder.state.message)

        holder.save(palette.state, "Again")
        assertEquals(FavoritesMessage.Duplicate, holder.state.message)
        assertEquals(1, holder.state.favorites.size)
    }

    @Test
    fun failedRemovalKeepsFavoriteAndShowsError() {
        val storage = StateMemoryStorage()
        val repository = FavoritePaletteRepository(storage, now = { 100L })
        val generator = PaletteGenerator(paletteFixtureCatalog(3))
        val palette = PaletteStateHolder(generator, Random(1)).apply { generate() }
        val holder = FavoritesStateHolder(repository, generator)
        holder.save(palette.state, null)
        storage.canWrite = false

        assertEquals(false, holder.remove(holder.state.favorites.single().id))
        assertEquals(1, holder.state.favorites.size)
        assertEquals(FavoritesMessage.StorageError, holder.state.message)
    }

    @Test
    fun hidesFavoriteWhenNoMarkerStillExistsInCatalog() {
        val repository = FavoritePaletteRepository(StateMemoryStorage(), now = { 100L })
        repository.save(
            FavoritePaletteDraft(
                customName = null,
                markerIds = listOf("missing"),
                settings = PaletteSettings(size = 1),
            ),
        )

        val holder = FavoritesStateHolder(repository, PaletteGenerator(searchFixtureCatalog()))

        assertTrue(holder.state.favorites.isEmpty())
    }

    @Test
    fun requiresAtLeastThreeColorsToSave() {
        val repository = FavoritePaletteRepository(StateMemoryStorage(), now = { 100L })
        val generator = PaletteGenerator(searchFixtureCatalog())
        val palette = PaletteStateHolder(generator, Random(1)).apply {
            updateSize(1)
            generate()
        }
        val holder = FavoritesStateHolder(repository, generator)

        holder.save(palette.state, null)

        assertEquals(FavoritesMessage.TooFewColors, holder.state.message)
        assertTrue(holder.state.favorites.isEmpty())
    }
}

private class StateMemoryStorage(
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
