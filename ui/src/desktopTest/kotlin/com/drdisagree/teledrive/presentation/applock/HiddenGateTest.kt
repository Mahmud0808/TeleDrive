package com.drdisagree.teledrive.presentation.applock

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.navigation.isInsideHidden
import com.drdisagree.teledrive.presentation.platform.DeviceOwnerGate
import com.drdisagree.teledrive.presentation.platform.LocalDeviceOwnerGate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HiddenGateTest {

    @get:Rule
    val rule = createComposeRule()

    private var locked by mutableStateOf(true)
    private var ownerConfirms = false
    private var visibleScreens = 0
    private lateinit var navController: NavHostController

    private val owner = DeviceOwnerGate { _, _, onDenied, onConfirmed ->
        if (ownerConfirms) onConfirmed() else onDenied(null)
    }

    private fun show() = rule.setContent {
        navController = rememberNavController()
        val lock = HiddenLock(
            locked = locked,
            onUnlock = { locked = false },
            onScreenChanged = { visibleScreens += if (it) 1 else -1 }
        )

        CompositionLocalProvider(LocalDeviceOwnerGate provides owner, LocalHiddenLock provides lock) {
            NavHost(navController, startDestination = Route.Home) {
                composable<Route.Home> { Text("home") }
                composable<Route.Collection> { HiddenGate(navController::isInsideHidden) { Counter("collection") } }
                composable<Route.Files> { HiddenGate(navController::isInsideHidden) { Counter("folder") } }
            }
        }
    }

    @Composable
    private fun Counter(name: String) {
        var taps by rememberSaveable { mutableIntStateOf(0) }

        Button(onClick = { taps++ }) { Text("$name $taps") }
    }

    private fun open(route: Route) {
        rule.runOnIdle { navController.navigate(route) }
        rule.waitForIdle()
    }

    @Test
    fun `hidden stays closed until the owner confirms`() {
        show()
        open(HIDDEN)

        rule.onNodeWithText("Hidden is locked").assertExists()
        rule.onNodeWithText("collection 0").assertDoesNotExist()

        ownerConfirms = true
        rule.onNodeWithText("Unlock").performClick()

        rule.onNodeWithText("collection 0").assertExists()
    }

    @Test
    fun `a folder opened from hidden locks again and keeps its state`() {
        locked = false
        show()
        open(HIDDEN)
        open(Route.Files("folder"))
        rule.onNodeWithText("folder 0").performClick()

        locked = true
        rule.onNodeWithText("Hidden is locked").assertExists()
        rule.onNodeWithText("folder 1").assertDoesNotExist()

        ownerConfirms = true
        rule.onNodeWithText("Unlock").performClick()
        rule.onNodeWithText("folder 1").assertExists()
    }

    @Test
    fun `other collections and folders never ask`() {
        show()
        open(Route.Collection(CollectionType.ARCHIVED.name))
        rule.onNodeWithText("collection 0").assertExists()

        open(Route.Files("folder"))
        rule.onNodeWithText("folder 0").assertExists()
        assertEquals(0, visibleScreens)
    }

    @Test
    fun `leaving hidden is reported`() {
        locked = false
        show()
        open(HIDDEN)
        assertEquals(1, visibleScreens)

        rule.runOnIdle { navController.popBackStack() }
        rule.waitForIdle()

        assertEquals(0, visibleScreens)
    }

    private companion object {
        val HIDDEN = Route.Collection(CollectionType.HIDDEN.name)
    }
}
