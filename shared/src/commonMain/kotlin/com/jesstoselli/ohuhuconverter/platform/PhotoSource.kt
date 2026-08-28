package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceKind
import com.jesstoselli.ohuhuconverter.feature.photo.PhotoSourceResult

interface PhotoSource {
    fun launch(kind: PhotoSourceKind)
}

@Composable
expect fun rememberPhotoSource(
    onResult: (PhotoSourceResult) -> Unit,
): PhotoSource
