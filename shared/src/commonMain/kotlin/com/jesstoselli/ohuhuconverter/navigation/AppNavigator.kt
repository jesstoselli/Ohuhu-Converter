package com.jesstoselli.ohuhuconverter.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class AppNavigator {
    private var backStack by mutableStateOf(listOf<Destination>(Destination.Search))

    val current: Destination
        get() = backStack.last()

    val canGoBack: Boolean
        get() = backStack.size > 1

    fun openDetail(markerId: String) {
        backStack += Destination.Detail(markerId)
    }

    fun openAbout() {
        backStack += Destination.About
    }

    fun openFavoriteDetail(favoriteId: String) {
        backStack += Destination.FavoriteDetail(favoriteId)
    }

    fun returnToSearch() {
        backStack = listOf(Destination.Search)
    }

    fun goBack(): Boolean {
        if (!canGoBack) return false
        backStack = backStack.dropLast(1)
        return true
    }
}

internal sealed interface Destination {
    data object Search : Destination
    data object About : Destination
    data class Detail(val markerId: String) : Destination
    data class FavoriteDetail(val favoriteId: String) : Destination
}
