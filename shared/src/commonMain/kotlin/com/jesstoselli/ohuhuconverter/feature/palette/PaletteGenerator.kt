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
)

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
)

class PaletteStateHolder(
    private val generator: PaletteGenerator,
    private val random: Random = Random.Default,
) {
    var state by mutableStateOf(PaletteUiState())
        private set

    fun updateSize(size: Int) = reset(state.settings.copy(size = size))

    fun updateStyle(style: PaletteStyle) = reset(state.settings.copy(style = style))

    fun updateSet(setId: String?) = reset(state.settings.copy(setId = setId))

    fun generate() {
        val result = generator.generate(state.settings, state.slots, random)
        state = state.copy(
            slots = result.slots,
            notEnoughColors = result.slots.size < state.settings.size,
        )
    }

    fun toggleLock(index: Int) {
        state = state.copy(
            slots = state.slots.mapIndexed { slotIndex, slot ->
                if (slotIndex == index) slot.copy(locked = !slot.locked) else slot
            },
        )
    }

    fun restore(settings: PaletteSettings, entries: List<PaletteEntry>) {
        state = PaletteUiState(
            settings = settings,
            slots = entries.map { PaletteSlot(entry = it, locked = true) },
        )
    }

    private fun reset(settings: PaletteSettings) {
        state = PaletteUiState(settings = settings)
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

    fun generate(
        settings: PaletteSettings,
        previous: List<PaletteSlot>,
        random: Random,
    ): PaletteGenerationResult {
        val lockedByIndex = previous.mapIndexedNotNull { index, slot ->
            if (slot.locked && index < settings.size) index to slot else null
        }.toMap()
        val lockedIds = lockedByIndex.values.mapTo(mutableSetOf()) { it.entry.marker.id }
        val allowedIds = settings.setId?.let { setMarkerIds[it].orEmpty() }
        val candidates = entries
            .asSequence()
            .filter { allowedIds == null || it.marker.id in allowedIds }
            .filter { it.matches(settings.style) }
            .filterNot { it.marker.id in lockedIds }
            .shuffled(random)
            .iterator()

        val slots = buildList {
            repeat(settings.size) { index ->
                val locked = lockedByIndex[index]
                if (locked != null) add(locked) else if (candidates.hasNext()) add(PaletteSlot(candidates.next()))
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
