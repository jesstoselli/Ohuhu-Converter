package com.jesstoselli.ohuhuconverter.platform

interface FavoritePaletteStorage {
    fun read(): String?
    fun write(value: String): Boolean
}
