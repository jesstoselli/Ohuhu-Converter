package com.jesstoselli.ohuhuconverter.feature.photo

import com.jesstoselli.ohuhuconverter.feature.nearest.NearestColorFinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PhotoPaletteStateHolderTest {
    @Test
    fun cancellationPreservesTheCurrentPhotoAndMatches() = runBlocking {
        val holder = photoHolder()
        holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))
        val before = holder.state

        holder.accept(PhotoSourceResult.Cancelled)

        assertContentEquals(before.encodedPreview, holder.state.encodedPreview)
        assertEquals(before.matches, holder.state.matches)
    }

    @Test
    fun removingPhotoRestoresTheDefaultPhotoState() = runBlocking {
        val holder = photoHolder()
        holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))

        holder.removePhoto()

        assertEquals(PhotoPaletteUiState(), holder.state)
    }

    @Test
    fun sourceFailuresPreserveResultsAndExposeFeedback() = runBlocking {
        val holder = photoHolder()
        holder.accept(PhotoSourceResult.Selected(photoImage(redPixels)))
        val matches = holder.state.matches

        holder.accept(PhotoSourceResult.PermissionDenied)

        assertEquals(matches, holder.state.matches)
        assertEquals(PhotoPaletteMessage.PermissionDenied, holder.state.message)
    }
}

private val redPixels = IntArray(4) { 0xFFF0141E.toInt() }

private fun photoImage(pixels: IntArray) = PhotoImage(
    encodedPreview = byteArrayOf(1, 2, 3),
    width = 2,
    height = 2,
    argbPixels = pixels,
)

private fun photoHolder() = PhotoPaletteStateHolder(
    analyzer = PhotoPaletteAnalyzer(NearestColorFinder(photoCatalog())),
    analysisDispatcher = Dispatchers.Unconfined,
)
