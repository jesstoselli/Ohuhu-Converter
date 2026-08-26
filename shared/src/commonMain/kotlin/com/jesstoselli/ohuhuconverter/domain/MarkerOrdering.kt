package com.jesstoselli.ohuhuconverter.domain

fun compareMarkerCodes(left: String, right: String): Int {
    val leftChunks = codeChunks(left)
    val rightChunks = codeChunks(right)

    for (index in 0 until minOf(leftChunks.size, rightChunks.size)) {
        val leftChunk = leftChunks[index]
        val rightChunk = rightChunks[index]
        val comparison = if (leftChunk.first().isDigit() && rightChunk.first().isDigit()) {
            compareNumericChunks(leftChunk, rightChunk)
        } else {
            leftChunk.uppercase().compareTo(rightChunk.uppercase())
        }
        if (comparison != 0) return comparison
    }

    return leftChunks.size.compareTo(rightChunks.size).takeIf { it != 0 }
        ?: left.compareTo(right)
}

private fun codeChunks(code: String): List<String> {
    if (code.isEmpty()) return listOf("")
    val chunks = mutableListOf<String>()
    var start = 0
    for (index in 1 until code.length) {
        if (code[index].isDigit() != code[index - 1].isDigit()) {
            chunks += code.substring(start, index)
            start = index
        }
    }
    chunks += code.substring(start)
    return chunks
}

private fun compareNumericChunks(left: String, right: String): Int {
    val normalizedLeft = left.trimStart('0').ifEmpty { "0" }
    val normalizedRight = right.trimStart('0').ifEmpty { "0" }
    return normalizedLeft.length.compareTo(normalizedRight.length).takeIf { it != 0 }
        ?: normalizedLeft.compareTo(normalizedRight).takeIf { it != 0 }
        ?: left.length.compareTo(right.length)
}
