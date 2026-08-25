package com.jesstoselli.ohuhuconverter.feature.nearest

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class NearestColorUiState(
    val query: String = "",
    val result: NearestColorResult? = null,
)

class NearestColorStateHolder(
    private val finder: NearestColorFinder,
) {
    var state by mutableStateOf(NearestColorUiState())
        private set

    fun updateQuery(query: String) {
        state = NearestColorUiState(query = query)
    }

    fun search() {
        state = state.copy(result = finder.find(state.query))
    }
}
