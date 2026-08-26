package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

private class IosAppLocalStorage : AppLocalStorage {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun read(key: String): String? = defaults.stringForKey(key)

    override fun write(key: String, value: String): Boolean = runCatching {
        defaults.setObject(value, forKey = key)
        true
    }.getOrDefault(false)
}

@Composable
actual fun rememberAppLocalStorage(): AppLocalStorage = remember { IosAppLocalStorage() }
