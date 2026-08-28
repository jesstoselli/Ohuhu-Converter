package com.jesstoselli.ohuhuconverter.feature.photo

enum class PhotoSourceKind { Gallery, Camera }

data class PhotoImage(
    val encodedPreview: ByteArray,
    val width: Int,
    val height: Int,
    val argbPixels: IntArray,
)

sealed interface PhotoSourceResult {
    data class Selected(val image: PhotoImage) : PhotoSourceResult
    data object Cancelled : PhotoSourceResult
    data object PermissionDenied : PhotoSourceResult
    data object Unavailable : PhotoSourceResult
    data object Failed : PhotoSourceResult
}
