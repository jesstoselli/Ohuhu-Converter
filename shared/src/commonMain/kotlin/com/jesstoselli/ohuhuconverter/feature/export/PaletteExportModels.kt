package com.jesstoselli.ohuhuconverter.feature.export

import com.jesstoselli.ohuhuconverter.feature.palette.PaletteEntry

data class PaletteExportColor(
    val code: String,
    val name: String,
    val hex: String,
)

data class PaletteExportContent(
    val title: String,
    val disclaimer: String,
    val colors: List<PaletteExportColor>,
) {
    init {
        require(colors.size in 1..8)
    }
}

sealed interface PaletteExportResult {
    data object Saved : PaletteExportResult
    data object SharePresented : PaletteExportResult
    data object PermissionDenied : PaletteExportResult
    data object RenderFailed : PaletteExportResult
    data object PlatformFailed : PaletteExportResult
}

fun PaletteEntry.toExportColor() = PaletteExportColor(
    code = marker.code,
    name = marker.name ?: marker.code,
    hex = color.hex,
)

fun paletteExportFilename(title: String): String {
    val slug = title
        .lowercase()
        .map { if (it.isLetterOrDigit()) it else '-' }
        .joinToString("")
        .replace(Regex("-+"), "-")
        .trim('-')
        .take(64)
    return if (slug.isEmpty()) "ohuhu-palette.png" else "ohuhu-palette-$slug.png"
}
