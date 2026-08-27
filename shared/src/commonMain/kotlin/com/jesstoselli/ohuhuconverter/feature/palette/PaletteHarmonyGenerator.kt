package com.jesstoselli.ohuhuconverter.feature.palette

import com.jesstoselli.ohuhuconverter.feature.color.ColorMetrics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

enum class PaletteHarmony { None, Analogous, Complementary, Monochromatic }

internal data class HarmonyTarget(
    val hue: Double,
    val lightness: Double,
    val chroma: Double,
)

internal fun circularHueDistance(left: Double, right: Double): Double {
    val difference = abs(left - right) % 360.0
    return min(difference, 360.0 - difference)
}

internal fun harmonyTargets(
    harmony: PaletteHarmony,
    base: ColorMetrics,
    size: Int,
): List<HarmonyTarget> {
    require(harmony != PaletteHarmony.None)
    require(size in 3..6)
    val hueOffsets = when (harmony) {
        PaletteHarmony.Analogous -> listOf(0.0, -20.0, 20.0, -40.0, 40.0, -60.0)
        PaletteHarmony.Complementary -> listOf(0.0, 180.0, -15.0, 165.0, 15.0, 195.0)
        PaletteHarmony.Monochromatic -> List(6) { 0.0 }
        PaletteHarmony.None -> error("Random palettes do not use harmonic targets")
    }
    val lightnessOffsets = listOf(0.0, .10, -.10, .18, -.18, .05)
    val monoLevels = listOf(.18, .32, .46, .60, .74, .88)
        .sortedByDescending { abs(it - base.lightness) }
    return List(size) { index ->
        HarmonyTarget(
            hue = (base.hue + hueOffsets[index] + 360.0) % 360.0,
            lightness = if (harmony == PaletteHarmony.Monochromatic && index > 0) {
                monoLevels[index - 1]
            } else {
                (base.lightness + lightnessOffsets[index]).coerceIn(0.0, 1.0)
            },
            chroma = base.chroma,
        )
    }
}

internal fun generateHarmonySlots(
    harmony: PaletteHarmony,
    size: Int,
    previous: List<PaletteSlot>,
    candidates: List<PaletteEntry>,
    random: Random,
): List<PaletteSlot> {
    require(harmony != PaletteHarmony.None)
    require(size in 3..6)
    val lockedByIndex = previous.mapIndexedNotNull { index, slot ->
        if (slot.locked && index < size) index to slot else null
    }.toMap()
    val selectedIds = lockedByIndex.values.mapTo(mutableSetOf()) { it.entry.marker.id }
    val selectedEntries = lockedByIndex.values.mapTo(mutableListOf()) { it.entry }
    val lockedBase = lockedByIndex.entries.minByOrNull { it.key }?.value?.entry
    val availableBaseCandidates = candidates.filterNot { it.marker.id in selectedIds }
    val preferredBaseCandidates = if (harmony != PaletteHarmony.Monochromatic) {
        availableBaseCandidates.filter { it.metrics.chroma >= CHROMATIC_THRESHOLD }
            .ifEmpty { availableBaseCandidates }
    } else {
        availableBaseCandidates
    }
    val base = lockedBase ?: preferredBaseCandidates.randomOrNull(random) ?: return lockedByIndex.values.toList()
    val neutralFallback = base.metrics.chroma < CHROMATIC_THRESHOLD
    val effectiveHarmony = if (neutralFallback) PaletteHarmony.Monochromatic else harmony
    val targetBase = if (neutralFallback) base.metrics.copy(chroma = 0.0) else base.metrics
    val targets = harmonyTargets(effectiveHarmony, targetBase, size)
    val result = MutableList<PaletteSlot?>(size) { null }
    lockedByIndex.forEach { (index, slot) -> result[index] = slot }

    if (lockedBase == null) {
        val firstOpenIndex = result.indexOfFirst { it == null }
        result[firstOpenIndex] = PaletteSlot(base)
        selectedIds += base.marker.id
        selectedEntries += base
    }

    result.indices.forEach { index ->
        if (result[index] != null) return@forEach
        val remaining = candidates.filterNot { it.marker.id in selectedIds }
        if (remaining.isEmpty()) return@forEach
        val diverse = remaining.filter { candidate ->
            selectedEntries.all { selected -> polarDistance(candidate.metrics, selected.metrics) >= MINIMUM_DISTANCE }
        }
        val pool = diverse.ifEmpty { remaining }
        val target = targets[index]
        val ranked = pool.sortedBy { candidate -> candidate.metrics.scoreFor(target, effectiveHarmony, neutralFallback) }
        val window = ranked.take(min(5, ranked.size))
        val chosen = window[random.nextInt(window.size)]
        result[index] = PaletteSlot(chosen)
        selectedIds += chosen.marker.id
        selectedEntries += chosen
    }
    return result.mapNotNull { it }
}

private fun ColorMetrics.scoreFor(
    target: HarmonyTarget,
    harmony: PaletteHarmony,
    neutralFallback: Boolean,
): Double {
    val hueWeight = when {
        neutralFallback -> 0.0
        harmony == PaletteHarmony.Monochromatic -> 4.5
        else -> 3.0
    }
    val lightnessWeight = if (neutralFallback || harmony == PaletteHarmony.Monochromatic) 1.8 else 1.2
    return hueWeight * (circularHueDistance(hue, target.hue) / 180.0) +
        lightnessWeight * abs(lightness - target.lightness) +
        0.8 * abs(chroma - target.chroma)
}

private fun polarDistance(left: ColorMetrics, right: ColorMetrics): Double {
    val hueRadians = circularHueDistance(left.hue, right.hue) * PI / 180.0
    val chromaDistanceSquared = left.chroma * left.chroma + right.chroma * right.chroma -
        2.0 * left.chroma * right.chroma * cos(hueRadians)
    return sqrt((left.lightness - right.lightness) * (left.lightness - right.lightness) + chromaDistanceSquared)
}

private const val CHROMATIC_THRESHOLD = .025
private const val MINIMUM_DISTANCE = .035
