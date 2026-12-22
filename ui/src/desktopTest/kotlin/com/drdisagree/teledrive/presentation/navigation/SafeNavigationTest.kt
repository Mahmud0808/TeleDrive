package com.drdisagree.teledrive.presentation.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SafeNavigationTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `navigation works while the window is not focused`() {
        val host = object : LifecycleOwner {
            val registry = LifecycleRegistry.createUnsafe(this)
            override val lifecycle: Lifecycle get() = registry
        }
        host.registry.currentState = Lifecycle.State.STARTED

        val store = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

        lateinit var navController: NavHostController
        rule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides host,
                LocalViewModelStoreOwner provides store
            ) {
                navController = rememberNavController()
                NavHost(navController, startDestination = Route.Home) {
                    composable<Route.Home> { Text("home") }
                    composable<Route.Trash> { Text("trash") }
                }
            }
        }
        rule.waitForIdle()

        assertTrue(navController.isReadyForNavigation)
        rule.runOnIdle { navController.navigateOnce(Route.Trash) }
        rule.waitForIdle()

        assertTrue(navController.currentDestination?.route.orEmpty().endsWith("Trash"))
        assertTrue(navController.isReadyForNavigation)
        rule.runOnIdle { navController.popBackStackOnce() }
        rule.waitForIdle()

        assertEquals(1, navController.currentBackStack.value.count { it.destination.route?.endsWith("Home") == true })
    }
}
