package com.jesstoselli.ohuhuconverter.platform

import com.jesstoselli.ohuhuconverter.feature.export.PaletteExportResult
import com.jesstoselli.ohuhuconverter.feature.export.PaletteRenderedImage

interface PaletteImageDestination {
    suspend fun save(filename: String, image: PaletteRenderedImage): PaletteExportResult

    suspend fun share(filename: String, image: PaletteRenderedImage): PaletteExportResult
}
