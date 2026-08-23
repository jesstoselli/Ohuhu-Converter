package com.jesstoselli.ohuhuconverter.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

@Composable
fun ChiselColorBand(
    hex: String,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val markerColor = parseHexColor(hex) ?: MaterialTheme.colorScheme.outline
    val needsOutline = contrastRatio(markerColor, surface) < 1.5f
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

    Canvas(modifier = modifier.width(14.dp).height(72.dp)) {
        val notch = min(size.width * 0.65f, size.height * 0.12f)
        val band = Path().apply {
            moveTo(notch, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            lineTo(0f, notch)
            close()
        }
        drawPath(path = band, color = markerColor)
        if (needsOutline) {
            drawPath(path = band, color = outline, style = Stroke(width = 1.5.dp.toPx()))
        }
        drawLine(
            color = Color.White.copy(alpha = 0.2f),
            start = Offset(size.width - 1.dp.toPx(), notch / 2f),
            end = Offset(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

internal fun parseHexColor(hex: String): Color? {
    val value = hex.removePrefix("#")
    if (value.length != 6 || value.any { it.digitToIntOrNull(16) == null }) return null
    return Color(0xFF000000L or value.toLong(16))
}

private fun contrastRatio(first: Color, second: Color): Float {
    val lighter = max(first.luminance(), second.luminance())
    val darker = min(first.luminance(), second.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}
