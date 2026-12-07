package com.smokingtracker.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateTest {

    private fun createNavigator(
        startRoute: AppRoute.TopLevel = AppRoute.Home,
    ): Navigator {
        val topLevelState = mutableStateOf<NavKey>(startRoute)
        val backStacks = TopLevelRoutes.associateWith { route ->
            mutableListOf<NavKey>(route)
        }
        val state = NavigationState(
            startRoute = startRoute,
            topLevelRouteState = topLevelState,
            backStacks = backStacks,
        )
        return Navigator(state)
    }

    @Test
    fun initialState_startsAtHomeWithSingleRootEntry() {
        val navigator = createNavigator()

        assertEquals(AppRoute.Home, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Home, navigator.state.currentRoute)
        assertEquals(listOf(AppRoute.Home), navigator.state.topLevelRoutesInUse())
        assertFalse(navigator.state.canGoBack)
    }

    @Test
    fun switchingTabs_preservesStacksAndExitsThroughHome() {
        val navigator = createNavigator()

        navigator.navigate(AppRoute.Personal)
        assertEquals(AppRoute.Personal, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Personal, navigator.state.currentRoute)
        assertEquals(listOf(AppRoute.Home, AppRoute.Personal), navigator.state.topLevelRoutesInUse())
        assertTrue(navigator.state.canGoBack)

        navigator.navigate(AppRoute.Graph)
        assertEquals(AppRoute.Graph, navigator.state.topLevelRoute)
        assertEquals(listOf(AppRoute.Home, AppRoute.Graph), navigator.state.topLevelRoutesInUse())

        // Pressing back on a non-start tab returns to Home rather than cycling through prior tabs.
        navigator.goBack()
        assertEquals(AppRoute.Home, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Home, navigator.state.currentRoute)
        assertFalse(navigator.state.canGoBack)
    }

    @Test
    fun sharedDetailRoute_pushesOnCurrentTabAndPopsBackToSameTab() {
        val navigator = createNavigator()

        navigator.navigate(AppRoute.Personal)
        navigator.navigate(AppRoute.Achievements)

        assertEquals(AppRoute.Personal, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Achievements, navigator.state.currentRoute)
        assertEquals(
            listOf<NavKey>(AppRoute.Personal, AppRoute.Achievements),
            navigator.state.backStacks[AppRoute.Personal],
        )

        navigator.goBack()
        assertEquals(AppRoute.Personal, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Personal, navigator.state.currentRoute)
    }

    @Test
    fun duplicateConsecutiveDetailPush_isIgnored() {
        val navigator = createNavigator()

        navigator.navigate(AppRoute.Achievements)
        navigator.navigate(AppRoute.Achievements)

        assertEquals(
            listOf<NavKey>(AppRoute.Home, AppRoute.Achievements),
            navigator.state.backStacks[AppRoute.Home],
        )
    }

    @Test
    fun reselectingActiveTopLevelTab_popsNestedDetailsToRoot() {
        val navigator = createNavigator()

        navigator.navigate(AppRoute.Personal)
        navigator.navigate(AppRoute.AppearanceSettings)
        navigator.navigate(AppRoute.Personal)

        assertEquals(AppRoute.Personal, navigator.state.currentRoute)
        assertEquals(
            listOf<NavKey>(AppRoute.Personal),
            navigator.state.backStacks[AppRoute.Personal],
        )
    }

    @Test
    fun goBackAtHomeRoot_isNoOp() {
        val navigator = createNavigator()

        navigator.goBack()

        assertEquals(AppRoute.Home, navigator.state.topLevelRoute)
        assertEquals(AppRoute.Home, navigator.state.currentRoute)
        assertFalse(navigator.state.canGoBack)
    }
}
