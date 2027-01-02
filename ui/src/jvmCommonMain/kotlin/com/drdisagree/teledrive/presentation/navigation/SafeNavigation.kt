package com.drdisagree.teledrive.presentation.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import com.drdisagree.teledrive.presentation.collection.CollectionType

/**
 * Compose keeps delivering taps during exit transitions, so a double tap would stack the
 * destination twice.
 */
internal val NavHostController.isReadyForNavigation: Boolean
    get() {
        val entry = currentBackStackEntry ?: return false
        val state = entry.lifecycle.currentState
        if (state.isAtLeast(Lifecycle.State.RESUMED)) return true
        return state.isAtLeast(Lifecycle.State.STARTED) && visibleEntries.value.singleOrNull() == entry
    }

fun NavHostController.navigateOnce(route: Route) {
    if (isReadyForNavigation) navigate(route)
}

fun NavHostController.navigateOnce(route: Route, builder: NavOptionsBuilder.() -> Unit) {
    if (isReadyForNavigation) navigate(route, builder)
}

fun NavHostController.popBackStackOnce() {
    if (isReadyForNavigation) popBackStack()
}

internal fun NavHostController.hasOpenNote(): Boolean =
    runCatching { getBackStackEntry<Route.NoteEditor>() }.isSuccess

internal fun NavHostController.isInsideHidden(): Boolean =
    runCatching { getBackStackEntry(Route.Collection(CollectionType.HIDDEN.name)) }.isSuccess
