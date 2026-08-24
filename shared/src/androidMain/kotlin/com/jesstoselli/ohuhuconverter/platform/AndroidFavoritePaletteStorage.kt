package com.jesstoselli.ohuhuconverter.platform

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private class AndroidFavoritePaletteStorage(context: Context) : FavoritePaletteStorage {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = preferences.getString(FAVORITES_KEY, null)

    override fun write(value: String): Boolean = preferences.edit()
        .putString(FAVORITES_KEY, value)
        .commit()
}

@Composable
actual fun rememberFavoritePaletteStorage(): FavoritePaletteStorage {
    val context = LocalContext.current
    return remember(context) { AndroidFavoritePaletteStorage(context) }
}

actual fun currentEpochMillis(): Long = System.currentTimeMillis()

private const val PREFERENCES_NAME = "ohuhu_favorites"
private const val FAVORITES_KEY = "favorite_palettes_json"
