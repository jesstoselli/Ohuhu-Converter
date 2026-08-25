package com.jesstoselli.ohuhuconverter.feature.nearest

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal data class LabColor(
    val lightness: Double,
    val a: Double,
    val b: Double,
)

internal fun hexToLab(hex: String): LabColor? {
    val value = hex.trim().removePrefix("#")
    if (value.length != 6 || value.any { it !in "0123456789abcdefABCDEF" }) return null
    val red = value.substring(0, 2).toInt(16) / 255.0
    val green = value.substring(2, 4).toInt(16) / 255.0
    val blue = value.substring(4, 6).toInt(16) / 255.0
    fun linear(channel: Double) = if (channel <= 0.04045) channel / 12.92
    else ((channel + 0.055) / 1.055).pow(2.4)

    val r = linear(red)
    val g = linear(green)
    val b = linear(blue)
    val x = (r * 0.4124564 + g * 0.3575761 + b * 0.1804375) / 0.95047
    val y = (r * 0.2126729 + g * 0.7151522 + b * 0.0721750)
    val z = (r * 0.0193339 + g * 0.1191920 + b * 0.9503041) / 1.08883
    fun labTransform(component: Double) = if (component > 216.0 / 24389.0) component.pow(1.0 / 3.0)
    else (24389.0 / 27.0 * component + 16.0) / 116.0

    val fx = labTransform(x)
    val fy = labTransform(y)
    val fz = labTransform(z)
    return LabColor(
        lightness = 116.0 * fy - 16.0,
        a = 500.0 * (fx - fy),
        b = 200.0 * (fy - fz),
    )
}

internal fun deltaE2000(first: LabColor, second: LabColor): Double {
    val c1 = sqrt(first.a * first.a + first.b * first.b)
    val c2 = sqrt(second.a * second.a + second.b * second.b)
    val meanC = (c1 + c2) / 2.0
    val meanC7 = meanC.pow(7)
    val g = 0.5 * (1.0 - sqrt(meanC7 / (meanC7 + 25.0.pow(7))))
    val a1Prime = (1.0 + g) * first.a
    val a2Prime = (1.0 + g) * second.a
    val c1Prime = sqrt(a1Prime * a1Prime + first.b * first.b)
    val c2Prime = sqrt(a2Prime * a2Prime + second.b * second.b)
    val h1Prime = hueDegrees(first.b, a1Prime)
    val h2Prime = hueDegrees(second.b, a2Prime)

    val deltaLPrime = second.lightness - first.lightness
    val deltaCPrime = c2Prime - c1Prime
    val rawHueDifference = h2Prime - h1Prime
    val deltaHuePrime = when {
        c1Prime * c2Prime == 0.0 -> 0.0
        abs(rawHueDifference) <= 180.0 -> rawHueDifference
        rawHueDifference > 180.0 -> rawHueDifference - 360.0
        else -> rawHueDifference + 360.0
    }
    val deltaHPrime = 2.0 * sqrt(c1Prime * c2Prime) * sin(degreesToRadians(deltaHuePrime / 2.0))
    val meanLPrime = (first.lightness + second.lightness) / 2.0
    val meanCPrime = (c1Prime + c2Prime) / 2.0
    val meanHuePrime = when {
        c1Prime * c2Prime == 0.0 -> h1Prime + h2Prime
        abs(h1Prime - h2Prime) <= 180.0 -> (h1Prime + h2Prime) / 2.0
        h1Prime + h2Prime < 360.0 -> (h1Prime + h2Prime + 360.0) / 2.0
        else -> (h1Prime + h2Prime - 360.0) / 2.0
    }

    val t = 1.0 - 0.17 * cos(degreesToRadians(meanHuePrime - 30.0)) +
        0.24 * cos(degreesToRadians(2.0 * meanHuePrime)) +
        0.32 * cos(degreesToRadians(3.0 * meanHuePrime + 6.0)) -
        0.20 * cos(degreesToRadians(4.0 * meanHuePrime - 63.0))
    val deltaTheta = 30.0 * exp(-((meanHuePrime - 275.0) / 25.0).pow(2))
    val meanCPrime7 = meanCPrime.pow(7)
    val rc = 2.0 * sqrt(meanCPrime7 / (meanCPrime7 + 25.0.pow(7)))
    val sl = 1.0 + 0.015 * (meanLPrime - 50.0).pow(2) /
        sqrt(20.0 + (meanLPrime - 50.0).pow(2))
    val sc = 1.0 + 0.045 * meanCPrime
    val sh = 1.0 + 0.015 * meanCPrime * t
    val rt = -sin(degreesToRadians(2.0 * deltaTheta)) * rc
    val lTerm = deltaLPrime / sl
    val cTerm = deltaCPrime / sc
    val hTerm = deltaHPrime / sh
    return sqrt(lTerm * lTerm + cTerm * cTerm + hTerm * hTerm + rt * cTerm * hTerm)
}

private fun hueDegrees(b: Double, a: Double): Double {
    val degrees = atan2(b, a) * 180.0 / PI
    return if (degrees < 0.0) degrees + 360.0 else degrees
}

private fun degreesToRadians(degrees: Double): Double = degrees * PI / 180.0
