package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.CoreFoundation.CFAbsoluteTimeGetCurrent
import platform.CoreFoundation.kCFAbsoluteTimeIntervalSince1970
import platform.Foundation.NSUserDefaults

private class IosFavoritePaletteStorage : FavoritePaletteStorage {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun read(): String? = defaults.stringForKey(FAVORITES_KEY)

    override fun write(value: String): Boolean = runCatching {
        defaults.setObject(value, forKey = FAVORITES_KEY)
        true
    }.getOrDefault(false)
}

@Composable
actual fun rememberFavoritePaletteStorage(): FavoritePaletteStorage = remember {
    IosFavoritePaletteStorage()
}

actual fun currentEpochMillis(): Long =
    ((CFAbsoluteTimeGetCurrent() + kCFAbsoluteTimeIntervalSince1970) * 1_000.0).toLong()

private const val FAVORITES_KEY = "favorite_palettes_json"
