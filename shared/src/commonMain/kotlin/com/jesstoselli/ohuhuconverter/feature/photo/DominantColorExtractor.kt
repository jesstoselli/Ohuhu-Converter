package com.jesstoselli.ohuhuconverter.feature.photo

import kotlin.math.abs

data class DominantColor(
    val red: Int,
    val green: Int,
    val blue: Int,
    val pixelCount: Int,
) {
    val hex: String
        get() = "#" + listOf(red, green, blue).joinToString("") {
            it.toString(16).uppercase().padStart(2, '0')
        }
}

fun extractDominantColors(
    argbPixels: IntArray,
    limit: Int = 8,
    alphaThreshold: Int = 128,
): List<DominantColor> {
    val targetCount = limit.coerceIn(0, 8)
    if (targetCount == 0) return emptyList()

    val histogram = mutableMapOf<Int, Int>()
    argbPixels.forEach { pixel ->
        val alpha = pixel ushr 24 and 0xFF
        if (alpha >= alphaThreshold) {
            val rgb = pixel and 0xFFFFFF
            histogram[rgb] = histogram.getOrElse(rgb) { 0 } + 1
        }
    }
    if (histogram.isEmpty()) return emptyList()

    val colors = histogram.map { (rgb, count) ->
        WeightedRgb(
            red = rgb ushr 16 and 0xFF,
            green = rgb ushr 8 and 0xFF,
            blue = rgb and 0xFF,
            count = count,
        )
    }
    val boxes = mutableListOf(ColorBox(colors))
    while (boxes.size < targetCount) {
        val candidate = boxes
            .withIndex()
            .filter { it.value.canSplit }
            .maxWithOrNull(compareBy<IndexedValue<ColorBox>>({ it.value.splitScore }, { -it.index }))
            ?: break
        val (left, right) = candidate.value.split()
        boxes.removeAt(candidate.index)
        boxes += left
        boxes += right
    }

    return boxes
        .map(ColorBox::representative)
        .sortedWith(compareByDescending<DominantColor> { it.pixelCount }.thenBy { it.hex })
}

private data class WeightedRgb(
    val red: Int,
    val green: Int,
    val blue: Int,
    val count: Int,
)

private enum class Channel { Red, Green, Blue }

private class ColorBox(private val colors: List<WeightedRgb>) {
    private val redRange = colors.maxOf(WeightedRgb::red) - colors.minOf(WeightedRgb::red)
    private val greenRange = colors.maxOf(WeightedRgb::green) - colors.minOf(WeightedRgb::green)
    private val blueRange = colors.maxOf(WeightedRgb::blue) - colors.minOf(WeightedRgb::blue)
    private val channel = when (maxOf(redRange, greenRange, blueRange)) {
        redRange -> Channel.Red
        greenRange -> Channel.Green
        else -> Channel.Blue
    }

    val population: Int = colors.sumOf(WeightedRgb::count)
    private val maxRange = maxOf(redRange, greenRange, blueRange)
    val splitScore: Long = population.toLong() * maxRange
    val canSplit: Boolean = colors.size > 1 && maxRange > 0

    fun split(): Pair<ColorBox, ColorBox> {
        val sorted = colors.sortedWith(
            compareBy<WeightedRgb>({ it.channelValue(channel) }, { it.red }, { it.green }, { it.blue }),
        )
        var cumulative = 0
        var bestBoundary = 1
        var bestDistance = Long.MAX_VALUE
        for (boundary in 1 until sorted.size) {
            cumulative += sorted[boundary - 1].count
            val distance = abs(2L * cumulative - population)
            if (distance < bestDistance) {
                bestDistance = distance
                bestBoundary = boundary
            }
        }
        return ColorBox(sorted.subList(0, bestBoundary)) to
            ColorBox(sorted.subList(bestBoundary, sorted.size))
    }

    fun representative(): DominantColor = DominantColor(
        red = weightedAverage(WeightedRgb::red),
        green = weightedAverage(WeightedRgb::green),
        blue = weightedAverage(WeightedRgb::blue),
        pixelCount = population,
    )

    private fun weightedAverage(selector: (WeightedRgb) -> Int): Int {
        val weightedSum = colors.sumOf { selector(it).toLong() * it.count }
        return ((weightedSum + population / 2) / population).toInt()
    }
}

private fun WeightedRgb.channelValue(channel: Channel): Int = when (channel) {
    Channel.Red -> red
    Channel.Green -> green
    Channel.Blue -> blue
}
