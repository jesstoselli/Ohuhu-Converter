package com.jesstoselli.ohuhuconverter.feature.color

import com.jesstoselli.ohuhuconverter.domain.OhuhuColor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

enum class ColorGroup { Neutral, RedPink, OrangeYellow, Green, BlueCyan, Purple }

data class ColorMetrics(
    val lightness: Double,
    val chroma: Double,
    val hue: Double,
    val saturation: Double,
)

fun OhuhuColor.colorMetrics(): ColorMetrics {
    val red = rgb.red / 255.0
    val green = rgb.green / 255.0
    val blue = rgb.blue / 255.0
    val linearRed = red.toLinearRgb()
    val linearGreen = green.toLinearRgb()
    val linearBlue = blue.toLinearRgb()
    val lRoot = (0.4122214708 * linearRed + 0.5363325363 * linearGreen + 0.0514459929 * linearBlue).cubeRoot()
    val mRoot = (0.2119034982 * linearRed + 0.6806995451 * linearGreen + 0.1073969566 * linearBlue).cubeRoot()
    val sRoot = (0.0883024619 * linearRed + 0.2817188376 * linearGreen + 0.6299787005 * linearBlue).cubeRoot()
    val a = 1.9779984951 * lRoot - 2.4285922050 * mRoot + 0.4505937099 * sRoot
    val b = 0.0259040371 * lRoot + 0.7827717662 * mRoot - 0.8086757660 * sRoot
    val maximum = max(red, max(green, blue))
    val minimum = min(red, min(green, blue))
    return ColorMetrics(
        lightness = 0.2104542553 * lRoot + 0.7936177850 * mRoot - 0.0040720468 * sRoot,
        chroma = sqrt(a * a + b * b),
        hue = ((kotlin.math.atan2(b, a) * 180.0 / kotlin.math.PI) + 360.0) % 360.0,
        saturation = if (maximum == 0.0) 0.0 else (maximum - minimum) / maximum,
    )
}

fun ColorMetrics.colorGroup(): ColorGroup = when {
    chroma < 0.025 -> ColorGroup.Neutral
    hue >= 330.0 || hue < 25.0 -> ColorGroup.RedPink
    hue < 100.0 -> ColorGroup.OrangeYellow
    hue < 190.0 -> ColorGroup.Green
    hue < 260.0 -> ColorGroup.BlueCyan
    else -> ColorGroup.Purple
}

private fun Double.toLinearRgb(): Double =
    if (this <= 0.04045) this / 12.92 else ((this + 0.055) / 1.055).pow(2.4)

private fun Double.cubeRoot(): Double = pow(1.0 / 3.0)
