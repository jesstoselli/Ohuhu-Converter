package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import com.jesstoselli.ohuhuconverter.paletteFixtureCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaletteGeneratorTest {
    @Test
    fun generatedPaletteSizeNeverDropsBelowThree() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))

        holder.updateSize(1)

        assertEquals(3, holder.state.settings.size)
    }

    @Test
    fun harmonyCapsSizeAtSixAndClearsUnlockedColors() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))
        holder.updateSize(8)
        holder.generate()

        holder.updateHarmony(PaletteHarmony.Analogous)

        assertEquals(6, holder.state.settings.size)
        assertEquals(PaletteHarmony.Analogous, holder.state.settings.harmony)
        assertTrue(holder.state.slots.isEmpty())
    }

    @Test
    fun rejectsHarmonyWhenSevenColorsAreLocked() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(1))
        (1..7).forEach { holder.addLocked("ohuhu_current:c$it") }

        holder.updateHarmony(PaletteHarmony.Complementary)

        assertEquals(PaletteHarmony.None, holder.state.settings.harmony)
        assertEquals(PaletteMessage.TooManyLockedForHarmony, holder.state.message)
        assertEquals(7, holder.state.slots.size)
    }

    @Test
    fun harmonicGenerationKeepsFiltersAndLockedSlots() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(8)), Random(4))
        holder.updateHarmony(PaletteHarmony.Monochromatic)
        holder.updateSize(5)
        val owned = (1..5).mapTo(mutableSetOf()) { "ohuhu_current:c$it" }
        holder.updateOwnedMarkerIds(owned)
        holder.updateCollectionOnly(true)
        holder.addLocked("ohuhu_current:c1")

        holder.generate()

        assertEquals("ohuhu_current:c1", holder.state.slots.first().entry.marker.id)
        assertTrue(holder.state.slots.first().locked)
        assertEquals(5, holder.state.slots.distinctBy { it.entry.marker.id }.size)
        assertTrue(holder.state.slots.all { it.entry.marker.id in owned })
    }

    @Test
    fun preservesLockedColorsAndDoesNotRepeatMarkers() {
        val generator = PaletteGenerator(searchFixtureCatalog())
        val initial = generator.generate(PaletteSettings(size = 2), emptyList(), Random(1)).slots
        val locked = initial.mapIndexed { index, slot -> slot.copy(locked = index == 0) }

        val regenerated = generator.generate(PaletteSettings(size = 2), locked, Random(2)).slots

        assertEquals(locked.first().entry.marker.id, regenerated.first().entry.marker.id)
        assertTrue(regenerated.first().locked)
        assertEquals(regenerated.size, regenerated.distinctBy { it.entry.marker.id }.size)
    }

    @Test
    fun changingAFilterPreservesLockedColors() {
        val holder = PaletteStateHolder(PaletteGenerator(searchFixtureCatalog()), Random(1))
        holder.updateSize(2)
        holder.generate()
        holder.toggleLock(0)
        assertTrue(holder.state.slots.first().locked)

        holder.updateStyle(PaletteStyle.Cold)

        assertEquals(1, holder.state.slots.size)
        assertTrue(holder.state.slots.single().locked)
        assertFalse(holder.state.notEnoughColors)
    }

    @Test
    fun setFilterOnlyUsesMembersOfThatSet() {
        val holder = PaletteStateHolder(PaletteGenerator(searchFixtureCatalog()), Random(1))
        holder.updateSize(1)
        holder.updateSet("set:48-pastel-sweetness")

        holder.generate()

        assertEquals(listOf("ohuhu_current:b03"), holder.state.slots.map { it.entry.marker.id })
    }

    @Test
    fun classifiesTheFixtureBlueAsBlueAndCold() {
        val generator = PaletteGenerator(searchFixtureCatalog())

        val blue = generator.generate(PaletteSettings(size = 1, style = PaletteStyle.Blue), emptyList(), Random(1))
        val cold = generator.generate(PaletteSettings(size = 1, style = PaletteStyle.Cold), emptyList(), Random(1))
        val warm = generator.generate(PaletteSettings(size = 1, style = PaletteStyle.Warm), emptyList(), Random(1))

        assertEquals("ohuhu_current:b03", blue.slots.single().entry.marker.id)
        assertEquals("ohuhu_current:b03", cold.slots.single().entry.marker.id)
        assertTrue(warm.slots.isEmpty())
    }

    @Test
    fun restoresSavedFiltersInOrderAndLocksEveryColor() {
        val generator = PaletteGenerator(searchFixtureCatalog())
        val holder = PaletteStateHolder(generator, Random(1))
        val entries = generator.resolveEntries(listOf("ohuhu_current:b03"))
        val settings = PaletteSettings(
            size = 1,
            style = PaletteStyle.Summer,
            setId = "set:48-pastel-sweetness",
        )

        holder.restore(settings, entries)

        assertEquals(settings.copy(size = 3), holder.state.settings)
        assertEquals(listOf("ohuhu_current:b03"), holder.state.slots.map { it.entry.marker.id })
        assertTrue(holder.state.slots.all { it.locked })
    }

    @Test
    fun manualColorIsLockedAndGenerationFillsRemainingSlots() {
        val generator = PaletteGenerator(paletteFixtureCatalog(4))
        val holder = PaletteStateHolder(generator, Random(1))

        assertEquals(AddToPaletteResult.Added, holder.addLocked("ohuhu_current:c1"))
        holder.updateSize(3)
        holder.generate()

        assertEquals(3, holder.state.slots.size)
        assertEquals("ohuhu_current:c1", holder.state.slots.first().entry.marker.id)
        assertTrue(holder.state.slots.first().locked)
    }

    @Test
    fun rejectsDuplicateAndNinthColor() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(9)), Random(1))

        assertEquals(AddToPaletteResult.Added, holder.addLocked("ohuhu_current:c1"))
        assertEquals(AddToPaletteResult.Duplicate, holder.addLocked("ohuhu_current:c1"))
        (2..8).forEach { holder.addLocked("ohuhu_current:c$it") }

        assertEquals(AddToPaletteResult.Full, holder.addLocked("ohuhu_current:c9"))
    }

    @Test
    fun collectionOnlyGenerationUsesOwnedMarkers() {
        val holder = PaletteStateHolder(PaletteGenerator(paletteFixtureCatalog(4)), Random(1))
        holder.updateSize(2)
        holder.updateOwnedMarkerIds(setOf("ohuhu_current:c2", "ohuhu_current:c4"))
        holder.updateCollectionOnly(true)

        holder.generate()

        assertEquals(setOf("ohuhu_current:c2", "ohuhu_current:c4"), holder.state.slots.map { it.entry.marker.id }.toSet())
    }
}
