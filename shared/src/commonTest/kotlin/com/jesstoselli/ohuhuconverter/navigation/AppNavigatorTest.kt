package com.jesstoselli.ohuhuconverter.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun backReturnsToThePreviousDetailBeforeSearch() {
        val navigator = AppNavigator()

        navigator.openDetail("ohuhu_current:b05")
        navigator.openDetail("copic:b05")

        assertEquals(Destination.Detail("copic:b05"), navigator.current)
        assertTrue(navigator.goBack())
        assertEquals(Destination.Detail("ohuhu_current:b05"), navigator.current)
        assertTrue(navigator.goBack())
        assertEquals(Destination.Search, navigator.current)
    }

    @Test
    fun backAtSearchDoesNothing() {
        val navigator = AppNavigator()

        assertFalse(navigator.goBack())
        assertEquals(Destination.Search, navigator.current)
    }

    @Test
    fun aboutReturnsToTheScreenThatOpenedIt() {
        val navigator = AppNavigator()
        navigator.openDetail("ohuhu_current:b05")

        navigator.openAbout()

        assertEquals(Destination.About, navigator.current)
        assertTrue(navigator.goBack())
        assertEquals(Destination.Detail("ohuhu_current:b05"), navigator.current)
    }

    @Test
    fun favoriteDetailReturnsToRoot() {
        val navigator = AppNavigator()

        navigator.openFavoriteDetail("favorite-1")

        assertEquals(Destination.FavoriteDetail("favorite-1"), navigator.current)
        assertTrue(navigator.goBack())
        assertEquals(Destination.Search, navigator.current)
    }

    @Test
    fun returnToSearchClearsTheEntireDetailStack() {
        val navigator = AppNavigator()
        navigator.openDetail("ohuhu_current:b05")
        navigator.openDetail("copic:b05")

        navigator.returnToSearch()

        assertEquals(Destination.Search, navigator.current)
        assertFalse(navigator.canGoBack)
    }
}
