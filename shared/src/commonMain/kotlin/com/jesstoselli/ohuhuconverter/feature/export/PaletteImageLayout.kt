package com.jesstoselli.ohuhuconverter.feature.export

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

internal object PaletteImageLayout {
    const val width = 1080
    const val height = 1350
    const val stripLeft = 72f
    const val stripRight = 1008f
    const val stripTop = 280f
    const val stripBottom = 530f

    fun stripBounds(colorCount: Int, index: Int): Rect {
        require(colorCount in 1..8)
        require(index in 0 until colorCount)
        val colorWidth = (stripRight - stripLeft) / colorCount
        val left = stripLeft + colorWidth * index
        val right = if (index == colorCount - 1) stripRight else left + colorWidth
        return Rect(left, stripTop, right, stripBottom)
    }

    fun markerTopLeft(index: Int): Offset {
        require(index in 0..7)
        return Offset(
            x = 72f + (index % 2) * 486f,
            y = 604f + (index / 2) * 148f,
        )
    }
}
