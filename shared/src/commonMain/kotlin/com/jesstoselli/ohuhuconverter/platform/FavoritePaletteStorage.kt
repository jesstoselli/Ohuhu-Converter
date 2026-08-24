package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable

interface FavoritePaletteStorage {
    fun read(): String?
    fun write(value: String): Boolean
}

@Composable
expect fun rememberFavoritePaletteStorage(): FavoritePaletteStorage

expect fun currentEpochMillis(): Long
