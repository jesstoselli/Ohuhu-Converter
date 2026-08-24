package com.jesstoselli.ohuhuconverter.feature.palette

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jesstoselli.ohuhuconverter.domain.Catalog
import com.jesstoselli.ohuhuconverter.domain.MarkerIdentity
import com.jesstoselli.ohuhuconverter.domain.MarkerSystem
import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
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
            PaletteEntry(marker, color, ColorMetrics.from(color))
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

data class ColorMetrics(
    val lightness: Double,
    val chroma: Double,
    val hue: Double,
    val saturation: Double,
) {
    companion object {
        fun from(color: OhuhuColor): ColorMetrics {
            val red = color.rgb.red / 255.0
            val green = color.rgb.green / 255.0
            val blue = color.rgb.blue / 255.0
            val linearRed = red.toLinearRgb()
            val linearGreen = green.toLinearRgb()
            val linearBlue = blue.toLinearRgb()

            val lRoot = (0.4122214708 * linearRed + 0.5363325363 * linearGreen + 0.0514459929 * linearBlue).cubeRoot()
            val mRoot = (0.2119034982 * linearRed + 0.6806995451 * linearGreen + 0.1073969566 * linearBlue).cubeRoot()
            val sRoot = (0.0883024619 * linearRed + 0.2817188376 * linearGreen + 0.6299787005 * linearBlue).cubeRoot()
            val okLightness = 0.2104542553 * lRoot + 0.7936177850 * mRoot - 0.0040720468 * sRoot
            val a = 1.9779984951 * lRoot - 2.4285922050 * mRoot + 0.4505937099 * sRoot
            val b = 0.0259040371 * lRoot + 0.7827717662 * mRoot - 0.8086757660 * sRoot
            val hue = ((kotlin.math.atan2(b, a) * 180.0 / kotlin.math.PI) + 360.0) % 360.0
            val maximum = max(red, max(green, blue))
            val minimum = min(red, min(green, blue))

            return ColorMetrics(
                lightness = okLightness,
                chroma = sqrt(a * a + b * b),
                hue = hue,
                saturation = if (maximum == 0.0) 0.0 else (maximum - minimum) / maximum,
            )
        }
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

private fun Double.toLinearRgb(): Double =
    if (this <= 0.04045) this / 12.92 else ((this + 0.055) / 1.055).pow(2.4)

private fun Double.cubeRoot(): Double = pow(1.0 / 3.0)
