package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FolderPickerBackTest {

    @get:Rule
    val rule = createComposeRule()

    private val back = DirectNavigationEventInput()
    private val owner = BackOwner(back)
    private var dismissals = 0

    @Test
    fun `going back closes the search before the picker`() {
        rule.setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                FolderPickerHost(
                    title = "Move to",
                    confirmLabel = "Move here",
                    loadChildren = { emptyList() },
                    searchFolders = { emptyList() },
                    createFolder = { _, _ -> true },
                    onConfirm = {},
                    onDismiss = { dismissals++ }
                )
            }
        }

        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("trips")
        goBack()

        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        assertEquals(0, dismissals)

        goBack()
        assertEquals(1, dismissals)
    }

    private fun goBack() {
        rule.runOnIdle { back.backCompleted() }
        rule.waitForIdle()
    }

    private class BackOwner(input: DirectNavigationEventInput) : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(input) }
    }
}
