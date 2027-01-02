package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.drdisagree.teledrive.presentation.theme.TeleDriveTheme
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_clear
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ToolbarSearchFieldTest {

    @Test
    fun `clear button shows with text and empties the field`() = runDesktopComposeUiTest {
        var query by mutableStateOf("")
        val clearLabel = runBlocking { getString(Res.string.common_clear) }

        setContent {
            TeleDriveTheme(darkTheme = false) {
                ToolbarSearchField(query, { query = it }, PLACEHOLDER)
            }
        }

        onNodeWithText(PLACEHOLDER, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription(clearLabel).assertDoesNotExist()

        onNode(hasSetTextAction()).performTextInput("report")
        assertEquals("report", query)
        onNodeWithText(PLACEHOLDER, useUnmergedTree = true).assertDoesNotExist()

        onNodeWithContentDescription(clearLabel).performClick()
        assertEquals("", query)
        onNodeWithContentDescription(clearLabel).assertDoesNotExist()
    }

    @Test
    fun `tapping the search icon focuses the field`() = runDesktopComposeUiTest {
        setContent {
            TeleDriveTheme(darkTheme = false) {
                ToolbarSearchField("", {}, PLACEHOLDER)
            }
        }

        onNode(hasSetTextAction()).performTouchInput { click(centerLeft + Offset(ICON_X, 0f)) }
        onNode(hasSetTextAction()).assertIsFocused()
    }

    private companion object {
        const val PLACEHOLDER = "Search files"
        const val ICON_X = 16f
    }
}
