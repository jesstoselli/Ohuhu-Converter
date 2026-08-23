package com.jesstoselli.ohuhuconverter.search

internal fun normalizeCode(value: String): String = value.trim().uppercase()

internal fun normalizeName(value: String): String =
    value
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), " ")
