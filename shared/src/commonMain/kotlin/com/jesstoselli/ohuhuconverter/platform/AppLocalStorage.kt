package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable

interface AppLocalStorage {
    fun read(key: String): String?
    fun write(key: String, value: String): Boolean
}

@Composable
expect fun rememberAppLocalStorage(): AppLocalStorage
