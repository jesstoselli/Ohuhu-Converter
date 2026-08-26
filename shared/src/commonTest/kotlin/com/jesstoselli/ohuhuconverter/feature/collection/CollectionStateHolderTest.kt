package com.jesstoselli.ohuhuconverter.feature.collection

import com.jesstoselli.ohuhuconverter.platform.AppLocalStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionStateHolderTest {
    @Test
    fun partialSetBecomesCompleteThenEmpty() {
        val holder = holderWith("a")
        val setIds = listOf("a", "b")

        assertEquals(SetOwnership.Partial, holder.setState(setIds))
        holder.toggleSet(setIds)
        assertEquals(SetOwnership.Complete, holder.setState(setIds))
        holder.toggleSet(setIds)
        assertEquals(SetOwnership.Empty, holder.setState(setIds))
    }

    @Test
    fun togglesIndividualMarker() {
        val holder = holderWith()

        holder.toggleMarker("a")

        assertTrue(holder.contains("a"))
    }

    private fun holderWith(vararg ids: String): CollectionStateHolder {
        val storage = object : AppLocalStorage {
            override fun read(key: String): String? = null
            override fun write(key: String, value: String): Boolean = true
        }
        return CollectionStateHolder(CollectionRepository(storage)).also { holder ->
            ids.forEach(holder::toggleMarker)
        }
    }
}
