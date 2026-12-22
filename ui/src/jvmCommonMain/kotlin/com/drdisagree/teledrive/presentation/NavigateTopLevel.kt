package com.drdisagree.teledrive.presentation

import com.drdisagree.teledrive.presentation.navigation.TabSwitch
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.navigation.TopLevelDestination
import com.drdisagree.teledrive.presentation.navigation.isReadyForNavigation

internal fun navigateTopLevel(
    navController: NavHostController,
    tabSwitch: TabSwitch,
    from: Int,
    destination: TopLevelDestination
) {
    if (!navController.isReadyForNavigation) return
    tabSwitch.begin(from, destination.ordinal)

    while (navController.previousBackStackEntry?.destination?.hasRoute(Route.Home::class) == false) {
        if (!navController.popBackStack()) break
    }

    val leavingTab = TopLevelDestination.entries.any {
        navController.currentDestination?.hasRoute(it.route::class) == true
    }

    if (destination == TopLevelDestination.HOME) {
        navController.popBackStack(Route.Home, inclusive = false, saveState = leavingTab)
        return
    }

    navController.navigate(destination.route) {
        popUpTo(Route.Home) { saveState = leavingTab }
        launchSingleTop = true
        restoreState = true
    }
}
