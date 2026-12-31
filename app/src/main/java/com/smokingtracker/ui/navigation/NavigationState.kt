package com.smokingtracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * Creates a Navigation 3 state holder preserving each top-level tab's back stack and selection
 * across configuration changes and process death.
 */
@Composable
fun rememberNavigationState(
    startRoute: AppRoute.TopLevel = AppRoute.Home,
    topLevelRoutes: List<AppRoute.TopLevel> = TopLevelRoutes,
): NavigationState {
    val topLevelRouteState = rememberSerializable(
        startRoute,
        topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer()),
    ) {
        mutableStateOf<NavKey>(startRoute)
    }

    val backStacks = topLevelRoutes.associateWith { route ->
        rememberNavBackStack(route)
    }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRouteState = topLevelRouteState,
            backStacks = backStacks,
        )
    }
}

/**
 * Holds multi-stack Navigation 3 state following the "exit through Home" pattern.
 */
class NavigationState(
    val startRoute: AppRoute.TopLevel,
    topLevelRouteState: MutableState<NavKey>,
    val backStacks: Map<AppRoute.TopLevel, MutableList<NavKey>>,
) {
    private var rawTopLevelRoute: NavKey by topLevelRouteState

    var topLevelRoute: AppRoute.TopLevel
        get() = (rawTopLevelRoute as? AppRoute.TopLevel) ?: startRoute
        set(value) {
            rawTopLevelRoute = value
        }

    val currentRoute: AppRoute
        get() = (backStacks[topLevelRoute]?.lastOrNull() as? AppRoute) ?: topLevelRoute

    val canGoBack: Boolean
        get() {
            val currentStack = backStacks[topLevelRoute] ?: return false
            return currentStack.size > 1 || topLevelRoute != startRoute
        }

    @Composable
    fun toDecoratedEntries(
        entryProvider: (NavKey) -> NavEntry<NavKey>,
    ): List<NavEntry<NavKey>> {
        val decoratedEntries = backStacks.mapValues { (_, stack) ->
            val decorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                rememberViewModelStoreNavEntryDecorator<NavKey>(),
            )
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = decorators,
                entryProvider = entryProvider,
            )
        }

        return topLevelRoutesInUse().flatMap { decoratedEntries[it].orEmpty() }
    }

    fun topLevelRoutesInUse(): List<AppRoute.TopLevel> =
        if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }
}

class Navigator(val state: NavigationState) {

    fun navigateToRoot(route: AppRoute.TopLevel) {
        if (route !in state.backStacks) return
        state.topLevelRoute = route
        val stack = state.backStacks[route] ?: return
        while (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }

    fun navigate(route: AppRoute) {
        if (route is AppRoute.TopLevel && route in state.backStacks) {
            if (state.topLevelRoute == route) {
                val stack = state.backStacks[route] ?: return
                while (stack.size > 1) {
                    stack.removeAt(stack.lastIndex)
                }
            } else {
                state.topLevelRoute = route
            }
            return
        }

        val currentStack = state.backStacks[state.topLevelRoute] ?: return
        // Ignore duplicate consecutive pushes from rapid double-taps or repeated banner clicks.
        if (currentStack.lastOrNull() != route) {
            currentStack.add(route)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute] ?: return
        val current = currentStack.lastOrNull()
        if (current == null || current == state.topLevelRoute) {
            if (state.topLevelRoute != state.startRoute) {
                state.topLevelRoute = state.startRoute
            }
        } else {
            currentStack.removeAt(currentStack.lastIndex)
        }
    }
}
