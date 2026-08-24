package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.searchFixtureCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaletteGeneratorTest {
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
    fun changingAFilterClearsPaletteAndLocks() {
        val holder = PaletteStateHolder(PaletteGenerator(searchFixtureCatalog()), Random(1))
        holder.updateSize(2)
        holder.generate()
        holder.toggleLock(0)
        assertTrue(holder.state.slots.first().locked)

        holder.updateStyle(PaletteStyle.Cold)

        assertTrue(holder.state.slots.isEmpty())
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

        assertEquals(settings, holder.state.settings)
        assertEquals(listOf("ohuhu_current:b03"), holder.state.slots.map { it.entry.marker.id })
        assertTrue(holder.state.slots.all { it.locked })
    }
}
