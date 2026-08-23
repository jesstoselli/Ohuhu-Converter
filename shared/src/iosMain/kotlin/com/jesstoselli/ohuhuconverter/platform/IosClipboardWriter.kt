package com.jesstoselli.ohuhuconverter.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIPasteboard

@Composable
actual fun rememberClipboardWriter(): ClipboardWriter = remember {
    ClipboardWriter { _, value -> UIPasteboard.generalPasteboard.string = value }
}
