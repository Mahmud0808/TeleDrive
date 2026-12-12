package com.drdisagree.teledrive.presentation.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.security.HiddenPinManager
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_hidden_pin_unlock
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import org.junit.Test

class HiddenPinGateTest {
    @get:Rule
    val rule = createComposeRule()

    private val settings = object : SettingsRepository by unused() {
        override val preferences = MutableStateFlow(UserPreferences())
        override suspend fun update(transform: (UserPreferences) -> UserPreferences) {
            preferences.value = transform(preferences.value)
        }
    }

    private val manager = HiddenPinManager(settings, PassphraseKdf(), object : DispatcherProvider {
        override val main = Dispatchers.Main
        override val default = Dispatchers.Default
        override val io = Dispatchers.IO
    })

    @Test
    fun `changing the PIN hides content until unlocked and removal opens it immediately`() {
        val unlock = runBlocking { getString(Res.string.settings_hidden_pin_unlock) }
        rule.setContent { HiddenPinGate(manager, {}) { Text("private fixture") } }
        fun visible() = rule.onNodeWithText("private fixture").assertExists()
        fun locked() {
            rule.onNodeWithText("private fixture").assertDoesNotExist()
            rule.onNode(hasSetTextAction()).assertExists()
        }
        fun enter(pin: String) {
            rule.onNode(hasSetTextAction()).performTextInput(pin)
            rule.onNodeWithText(unlock).performClick()
            rule.waitUntil(5000) { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
            visible()
        }

        visible()
        runBlocking { manager.setPin(null, "1234".toCharArray()) }
        locked()
        enter("1234")
        runBlocking { manager.setPin("1234".toCharArray(), "5678".toCharArray()) }
        locked()
        enter("5678")
        manager.lockNow()
        locked()
        runBlocking { manager.removePin("5678".toCharArray()) }
        visible()
    }
}
