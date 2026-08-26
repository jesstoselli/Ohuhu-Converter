package com.jesstoselli.ohuhuconverter.platform

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private class AndroidAppLocalStorage(context: Context) : AppLocalStorage {
    private val preferences = context.getSharedPreferences("ohuhu_app", Context.MODE_PRIVATE)

    override fun read(key: String): String? = preferences.getString(key, null)

    override fun write(key: String, value: String): Boolean =
        preferences.edit().putString(key, value).commit()
}

@Composable
actual fun rememberAppLocalStorage(): AppLocalStorage {
    val context = LocalContext.current
    return remember(context) { AndroidAppLocalStorage(context) }
}
