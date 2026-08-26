package com.jesstoselli.ohuhuconverter.feature.export

import com.jesstoselli.ohuhuconverter.platform.PaletteImageDestination
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class PaletteExportCoordinatorTest {
    @Test
    fun savePassesRenderedImageAndFilenameToPlatform() = runBlocking {
        val image = FakeRenderedImage
        val destination = RecordingDestination(saveResult = PaletteExportResult.Saved)
        val coordinator = PaletteExportCoordinator(PaletteBitmapRenderer { image }, destination)

        val result = coordinator.save(content("Palette 1"))

        assertEquals(PaletteExportResult.Saved, result)
        assertEquals("ohuhu-palette-palette-1.png", destination.savedFilename)
        assertEquals(image, destination.savedImage)
    }

    @Test
    fun mapsRendererExceptionWithoutCallingPlatform() = runBlocking {
        val destination = RecordingDestination()
        val coordinator = PaletteExportCoordinator(
            renderer = PaletteBitmapRenderer { error("render failed") },
            destination = destination,
        )

        assertEquals(PaletteExportResult.RenderFailed, coordinator.share(content("Palette 1")))
        assertEquals(0, destination.calls)
    }

    @Test
    fun mapsUnexpectedPlatformException() = runBlocking {
        val destination = RecordingDestination(throwOnShare = true)
        val coordinator = PaletteExportCoordinator(PaletteBitmapRenderer { FakeRenderedImage }, destination)

        assertEquals(PaletteExportResult.PlatformFailed, coordinator.share(content("Palette 1")))
    }

    private fun content(title: String) = PaletteExportContent(
        title = title,
        disclaimer = "Digital colors may vary on paper.",
        colors = listOf(PaletteExportColor("B05", "Robin Egg Blue", "#42C5D8")),
    )

    private data object FakeRenderedImage : PaletteRenderedImage {
        override val width = 1080
        override val height = 1350
    }

    private class RecordingDestination(
        private val saveResult: PaletteExportResult = PaletteExportResult.Saved,
        private val throwOnShare: Boolean = false,
    ) : PaletteImageDestination {
        var calls = 0
        var savedFilename: String? = null
        var savedImage: PaletteRenderedImage? = null

        override suspend fun save(filename: String, image: PaletteRenderedImage): PaletteExportResult {
            calls++
            savedFilename = filename
            savedImage = image
            return saveResult
        }

        override suspend fun share(filename: String, image: PaletteRenderedImage): PaletteExportResult {
            calls++
            if (throwOnShare) error("share failed")
            return PaletteExportResult.SharePresented
        }
    }
}
