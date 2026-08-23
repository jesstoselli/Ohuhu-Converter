package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable

fun interface ClipboardWriter {
    fun write(label: String, value: String)
}

@Composable
expect fun rememberClipboardWriter(): ClipboardWriter
