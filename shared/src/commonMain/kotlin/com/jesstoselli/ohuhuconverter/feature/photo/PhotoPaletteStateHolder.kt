package com.jesstoselli.ohuhuconverter.feature.photo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PhotoPaletteMessage { PermissionDenied, CameraUnavailable, InvalidImage }

data class PhotoPaletteUiState(
    val encodedPreview: ByteArray? = null,
    val isAnalyzing: Boolean = false,
    val matches: List<PhotoPaletteMatch> = emptyList(),
    val message: PhotoPaletteMessage? = null,
)

class PhotoPaletteStateHolder(
    private val analyzer: PhotoPaletteAnalyzer,
    private val analysisDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    var state by mutableStateOf(PhotoPaletteUiState())
        private set

    suspend fun accept(result: PhotoSourceResult) {
        when (result) {
            is PhotoSourceResult.Selected -> analyze(result.image)
            PhotoSourceResult.Cancelled -> Unit
            PhotoSourceResult.PermissionDenied -> setMessage(PhotoPaletteMessage.PermissionDenied)
            PhotoSourceResult.Unavailable -> setMessage(PhotoPaletteMessage.CameraUnavailable)
            PhotoSourceResult.Failed -> setMessage(PhotoPaletteMessage.InvalidImage)
        }
    }

    fun removePhoto() {
        state = PhotoPaletteUiState()
    }

    fun clearMessage() {
        state = state.copy(message = null)
    }

    private suspend fun analyze(image: PhotoImage) {
        state = PhotoPaletteUiState(
            encodedPreview = image.encodedPreview,
            isAnalyzing = true,
        )
        val result = runCatching {
            withContext(analysisDispatcher) { analyzer.analyze(image.argbPixels) }
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            PhotoPaletteAnalysisResult.NoUsablePixels
        }
        state = when (result) {
            is PhotoPaletteAnalysisResult.Success -> state.copy(
                isAnalyzing = false,
                matches = result.matches,
            )
            PhotoPaletteAnalysisResult.NoUsablePixels -> state.copy(
                isAnalyzing = false,
                message = PhotoPaletteMessage.InvalidImage,
            )
        }
    }

    private fun setMessage(message: PhotoPaletteMessage) {
        state = state.copy(message = message, isAnalyzing = false)
    }
}
