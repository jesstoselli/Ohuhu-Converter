package com.jesstoselli.ohuhuconverter.feature.export

import com.jesstoselli.ohuhuconverter.platform.PaletteImageDestination

class PaletteExportCoordinator(
    private val renderer: PaletteBitmapRenderer,
    private val destination: PaletteImageDestination,
) {
    suspend fun save(content: PaletteExportContent): PaletteExportResult =
        execute(content, destination::save)

    suspend fun share(content: PaletteExportContent): PaletteExportResult =
        execute(content, destination::share)

    private suspend fun execute(
        content: PaletteExportContent,
        operation: suspend (String, PaletteRenderedImage) -> PaletteExportResult,
    ): PaletteExportResult {
        val image = try {
            renderer.render(content)
        } catch (_: Throwable) {
            return PaletteExportResult.RenderFailed
        }

        return try {
            operation(paletteExportFilename(content.title), image)
        } catch (_: Throwable) {
            PaletteExportResult.PlatformFailed
        }
    }
}
