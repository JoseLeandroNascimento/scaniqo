package com.joseleandro.scaniqo.core.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.serialization.saved
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer

class NavigationViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    init {
        savedStateHandle.remove<Any>("navigation_back_stack_v3")
    }

    private val navigationStack by savedStateHandle.saved(
        key = "navigation_back_stack_v4",
        serializer = NavBackStackSerializer(AppRoute.serializer()),
    ) {
        NavBackStack<AppRoute>(AppRoute.Documents)
    }

    init {
        val restored = navigationStack.toList().migrateLegacyDestinations()
        if (restored != navigationStack) {
            navigationStack.clear()
            navigationStack.addAll(restored)
        }
    }

    val backStack: List<AppRoute>
        get() = navigationStack.toList()

    fun navigateTo(route: AppRoute) {
        val destination = route.currentDestination()
        if (navigationStack.last() != destination) {
            navigationStack.add(destination)
        }
    }

    fun navigateToTopLevel(route: AppRoute) {
        val destination = route.currentDestination()
        if (navigationStack.last() == destination) return
        while (navigationStack.size > 1) {
            navigationStack.removeAt(navigationStack.lastIndex)
        }
        if (destination != AppRoute.Documents) navigationStack.add(destination)
    }

    fun goBack() {
        if (navigationStack.size > 1) {
            navigationStack.removeAt(navigationStack.lastIndex)
        }
    }
}
