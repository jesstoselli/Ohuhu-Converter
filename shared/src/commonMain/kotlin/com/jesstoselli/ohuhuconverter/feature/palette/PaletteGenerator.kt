package com.jesstoselli.ohuhuconverter.feature.palette

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import com.jesstoselli.ohuhuconverter.feature.color.ColorMetrics
import com.jesstoselli.ohuhuconverter.feature.color.colorMetrics
import kotlin.random.Random

enum class PaletteStyle {
    All,
    Pastel,
    Cold,
    Warm,
    Summer,
    Spring,
    Winter,
    Fall,
    Vintage,
    Neon,
    Blue,
    RedPink,
    YellowOrange,
    Green,
    Purple,
}

data class PaletteSettings(
    val size: Int = 5,
    val style: PaletteStyle = PaletteStyle.All,
    val setId: String? = null,
    val collectionOnly: Boolean = false,
    val harmony: PaletteHarmony = PaletteHarmony.None,
)

val PaletteSettings.maximumColors: Int
    get() = if (harmony == PaletteHarmony.None) 8 else 6

data class PaletteEntry(
    val marker: MarkerIdentity,
    val color: OhuhuColor,
    val metrics: ColorMetrics,
)

data class PaletteSlot(
    val entry: PaletteEntry,
    val locked: Boolean = false,
)

data class PaletteUiState(
    val settings: PaletteSettings = PaletteSettings(),
    val slots: List<PaletteSlot> = emptyList(),
    val notEnoughColors: Boolean = false,
    val message: PaletteMessage? = null,
)

enum class AddToPaletteResult { Added, Duplicate, Full, Missing, StorageError }

enum class PaletteMessage { Duplicate, Full, Missing, StorageError, NotEnoughColors, TooManyLockedForHarmony }

class PaletteStateHolder(
    private val generator: PaletteGenerator,
    private val random: Random = Random.Default,
    private val repository: PaletteDraftRepository? = null,
) {
    private var ownedMarkerIds: Set<String> = emptySet()

    var state by mutableStateOf(loadState())
        private set

    fun updateSize(size: Int) {
        val minimum = state.slots.count { it.locked }.coerceAtLeast(MINIMUM_COLORS)
        val target = size.coerceIn(minimum, state.settings.maximumColors)
        persist(state.copy(settings = state.settings.copy(size = target), slots = state.slots.trimTo(target)))
    }

    fun updateStyle(style: PaletteStyle) = updateFilter(state.settings.copy(style = style))

    fun updateSet(setId: String?) = updateFilter(state.settings.copy(setId = setId))

    fun updateCollectionOnly(enabled: Boolean) = updateFilter(state.settings.copy(collectionOnly = enabled))

    fun updateHarmony(harmony: PaletteHarmony) {
        if (harmony != PaletteHarmony.None && state.slots.count(PaletteSlot::locked) > HARMONY_MAXIMUM_COLORS) {
            state = state.copy(message = PaletteMessage.TooManyLockedForHarmony)
            return
        }
        val settings = state.settings.copy(
            harmony = harmony,
            size = state.settings.size.coerceIn(
                MINIMUM_COLORS,
                if (harmony == PaletteHarmony.None) MAXIMUM_COLORS else HARMONY_MAXIMUM_COLORS,
            ),
        )
        updateFilter(settings)
    }

    fun updateOwnedMarkerIds(markerIds: Set<String>) {
        ownedMarkerIds = markerIds
        if (state.settings.collectionOnly) updateFilter(state.settings)
    }

    fun generate() {
        val result = generator.generate(state.settings, state.slots, random, ownedMarkerIds)
        val notEnough = result.slots.size < state.settings.size
        persist(state.copy(
            slots = result.slots,
            notEnoughColors = notEnough,
            message = if (notEnough) PaletteMessage.NotEnoughColors else null,
        ))
    }

    fun toggleLock(index: Int) {
        persist(state.copy(
            slots = state.slots.mapIndexed { slotIndex, slot ->
                if (slotIndex == index) slot.copy(locked = !slot.locked) else slot
            },
        ))
    }

    fun addLocked(markerId: String): AddToPaletteResult {
        val entry = generator.resolveEntry(markerId)
            ?: return reject(AddToPaletteResult.Missing, PaletteMessage.Missing)
        if (state.slots.any { it.entry.marker.id == markerId }) {
            return reject(AddToPaletteResult.Duplicate, PaletteMessage.Duplicate)
        }
        if (state.slots.size >= state.settings.maximumColors) return reject(AddToPaletteResult.Full, PaletteMessage.Full)
        val slots = state.slots + PaletteSlot(entry, locked = true)
        val updated = state.copy(
            settings = state.settings.copy(size = maxOf(state.settings.size, slots.size)),
            slots = slots,
            notEnoughColors = false,
            message = null,
        )
        return if (persist(updated)) AddToPaletteResult.Added else AddToPaletteResult.StorageError
    }

    fun remove(index: Int) {
        if (index !in state.slots.indices) return
        persist(state.copy(slots = state.slots.filterIndexed { slotIndex, _ -> slotIndex != index }))
    }

    fun clear() = persist(state.copy(slots = emptyList(), notEnoughColors = false, message = null))

    fun clearMessage() {
        state = state.copy(message = null)
    }

    fun restore(settings: PaletteSettings, entries: List<PaletteEntry>) {
        val restoredEntries = entries.take(settings.maximumColors)
        persist(PaletteUiState(
            settings = settings.copy(
                size = maxOf(MINIMUM_COLORS, settings.size, restoredEntries.size).coerceAtMost(settings.maximumColors),
            ),
            slots = restoredEntries.map { PaletteSlot(entry = it, locked = true) },
        ))
    }

    private fun updateFilter(settings: PaletteSettings) {
        persist(state.copy(
            settings = settings,
            slots = state.slots.filter { it.locked },
            notEnoughColors = false,
            message = null,
        ))
    }

    private fun loadState(): PaletteUiState {
        val draft = repository?.draft ?: return PaletteUiState()
        val maximumColors = if (draft.harmony == PaletteHarmony.None) MAXIMUM_COLORS else HARMONY_MAXIMUM_COLORS
        val slots = draft.slots.take(maximumColors).mapNotNull { saved ->
            generator.resolveEntry(saved.markerId)?.let { PaletteSlot(it, saved.locked) }
        }
        val minimumSize = maxOf(MINIMUM_COLORS, slots.size, slots.count { it.locked })
        return PaletteUiState(
            settings = PaletteSettings(
                size = draft.size.coerceIn(minimumSize, maximumColors),
                style = draft.style,
                setId = draft.setId,
                collectionOnly = draft.collectionOnly,
                harmony = draft.harmony,
            ),
            slots = slots,
        )
    }

    private fun persist(updated: PaletteUiState): Boolean {
        state = updated
        val stored = repository?.replace(updated.toDraft()) ?: true
        if (!stored) state = state.copy(message = PaletteMessage.StorageError)
        return stored
    }

    private fun reject(result: AddToPaletteResult, message: PaletteMessage): AddToPaletteResult {
        state = state.copy(message = message)
        return result
    }

    private fun PaletteUiState.toDraft() = PaletteDraftEnvelope(
        size = settings.size,
        style = settings.style,
        setId = settings.setId,
        collectionOnly = settings.collectionOnly,
        harmony = settings.harmony,
        slots = slots.map { PaletteDraftSlot(it.entry.marker.id, it.locked) },
    )

    private fun List<PaletteSlot>.trimTo(size: Int): List<PaletteSlot> {
        val result = toMutableList()
        while (result.size > size) {
            val removable = result.indexOfLast { !it.locked }
            if (removable == -1) break
            result.removeAt(removable)
        }
        return result
    }

    private companion object {
        const val MINIMUM_COLORS = 3
        const val HARMONY_MAXIMUM_COLORS = 6
        const val MAXIMUM_COLORS = 8
    }
}

data class PaletteGenerationResult(
    val slots: List<PaletteSlot>,
)

class PaletteGenerator(catalog: Catalog) {
    val sets = catalog.markerSets

    private val setMarkerIds = catalog.setMemberships.groupBy { it.setId }
        .mapValues { (_, memberships) -> memberships.mapTo(mutableSetOf()) { it.markerId } }
    private val currentMarkers = catalog.markers
        .filter { it.system == MarkerSystem.OhuhuCurrent }
        .associateBy { it.id }
    private val entries = catalog.ohuhuColors.mapNotNull { color ->
        currentMarkers[color.currentMarkerId]?.let { marker ->
            PaletteEntry(marker, color, color.colorMetrics())
        }
    }
    private val entriesByMarkerId = entries.associateBy { it.marker.id }

    fun resolveEntries(markerIds: List<String>): List<PaletteEntry> = markerIds.mapNotNull(entriesByMarkerId::get)

    fun resolveEntry(markerId: String): PaletteEntry? = entriesByMarkerId[markerId]

    fun generate(
        settings: PaletteSettings,
        previous: List<PaletteSlot>,
        random: Random,
        ownedMarkerIds: Set<String> = emptySet(),
    ): PaletteGenerationResult {
        val allowedIds = settings.setId?.let { setMarkerIds[it].orEmpty() }
        val candidates = entries
            .asSequence()
            .filter { allowedIds == null || it.marker.id in allowedIds }
            .filter { !settings.collectionOnly || it.marker.id in ownedMarkerIds }
            .filter { it.matches(settings.style) }
            .toList()

        if (settings.harmony != PaletteHarmony.None) {
            return PaletteGenerationResult(generateHarmonySlots(
                harmony = settings.harmony,
                size = settings.size,
                previous = previous,
                candidates = candidates,
                random = random,
            ))
        }

        val lockedByIndex = previous.mapIndexedNotNull { index, slot ->
            if (slot.locked && index < settings.size) index to slot else null
        }.toMap()
        val lockedIds = lockedByIndex.values.mapTo(mutableSetOf()) { it.entry.marker.id }
        val shuffledCandidates = candidates
            .asSequence()
            .filterNot { it.marker.id in lockedIds }
            .shuffled(random)
            .iterator()

        val slots = buildList {
            repeat(settings.size) { index ->
                val locked = lockedByIndex[index]
                if (locked != null) add(locked)
                else if (shuffledCandidates.hasNext()) add(PaletteSlot(shuffledCandidates.next()))
            }
        }
        return PaletteGenerationResult(slots)
    }
}

private fun PaletteEntry.matches(style: PaletteStyle): Boolean {
    val l = metrics.lightness
    val c = metrics.chroma
    val h = metrics.hue
    val colorful = c >= 0.025
    val cold = h in 150.0..315.0
    val warm = h <= 145.0 || h >= 330.0

    return when (style) {
        PaletteStyle.All -> true
        PaletteStyle.Pastel -> l >= 0.72 && c in 0.025..0.16
        PaletteStyle.Cold -> (colorful && cold) || (!colorful && color.rgb.blue >= color.rgb.red)
        PaletteStyle.Warm -> (colorful && warm) || (!colorful && color.rgb.red > color.rgb.blue)
        PaletteStyle.Summer -> l >= 0.68 && c >= 0.055
        PaletteStyle.Spring -> l >= 0.70 && c in 0.03..0.18 && (h in 35.0..195.0 || h >= 335.0)
        PaletteStyle.Winter -> (cold || !colorful || h <= 20.0 || h >= 330.0) && (l <= 0.58 || l >= 0.78 || c >= 0.14)
        PaletteStyle.Fall -> l in 0.30..0.75 && c in 0.025..0.18 && warm
        PaletteStyle.Vintage -> l in 0.38..0.82 && c in 0.025..0.11
        PaletteStyle.Neon -> l >= 0.55 && c >= 0.16 && metrics.saturation >= 0.68
        PaletteStyle.Blue -> colorful && h in 190.0..260.0
        PaletteStyle.RedPink -> colorful && (h >= 330.0 || h <= 25.0)
        PaletteStyle.YellowOrange -> colorful && h in 25.0..100.0
        PaletteStyle.Green -> colorful && h in 100.0..190.0
        PaletteStyle.Purple -> colorful && h in 260.0..330.0
    }
}
