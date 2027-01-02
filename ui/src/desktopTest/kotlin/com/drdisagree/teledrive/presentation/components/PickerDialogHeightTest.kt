package com.drdisagree.teledrive.presentation.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runDesktopComposeUiTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class PickerDialogHeightTest {

    @Test
    fun `the whole dialog leaves room around it on a tall screen`() = showOn(PHONE_SHORT, PHONE_LONG) { dialog ->
        val content = contentHeight(dialog)

        assertTrue("content is $content tall", content < PHONE_LONG * MAX_SHARE)
        dialog("folder $ROWS_ON_TALL").assertIsDisplayed()
        dialog("Use System SAF Picker").assertIsDisplayed()
    }

    @Test
    fun `folders stay visible on a short screen`() = showOn(PHONE_LONG, PHONE_SHORT) { dialog ->
        dialog("folder 1").assertIsDisplayed()
        dialog("Select this folder").assertIsDisplayed()
        dialog("Use System SAF Picker").assertDoesNotExist()
    }

    @Test
    fun `the dialog shrinks with its folders but not below a minimum`() {
        val heights = listOf(FOLDER_COUNT, 2, 1).map { count ->
            var height = 0f
            showOn(PHONE_SHORT, PHONE_LONG, count) { dialog -> height = contentHeight(dialog) }
            height
        }

        assertTrue("heights are $heights", heights[0] > heights[1])
        assertEquals(heights[1], heights[2])
    }

    private fun contentHeight(dialog: (String) -> SemanticsNodeInteraction) =
        dialog("Select this folder").bottom() - dialog("Select Folder").top()

    private fun showOn(
        width: Int,
        height: Int,
        folderCount: Int = FOLDER_COUNT,
        check: ((String) -> SemanticsNodeInteraction) -> Unit
    ) {
        val folders = List(folderCount) { LocalFolderItem(name = "folder $it", path = "/root/folder $it") }

        runDesktopComposeUiTest(width, height) {
            setContent {
                FileSystemFolderPickerDialog(
                    rootPath = "/root",
                    listSubfolders = { FolderListResult.Success(folders) },
                    onUseSaf = {},
                    onConfirm = {},
                    onDismiss = {}
                )
            }

            waitUntil(timeoutMillis = TIMEOUT_MS) {
                onAllNodes(hasText("folder 0")).fetchSemanticsNodes().isNotEmpty()
            }

            check { text -> onNodeWithText(text) }
        }
    }

    private fun SemanticsNodeInteraction.top() = fetchSemanticsNode().boundsInRoot.top

    private fun SemanticsNodeInteraction.bottom() = fetchSemanticsNode().boundsInRoot.bottom

    private companion object {
        const val PHONE_SHORT = 393
        const val PHONE_LONG = 873
        const val MAX_SHARE = 0.8f
        const val FOLDER_COUNT = 30
        const val ROWS_ON_TALL = 6
        const val TIMEOUT_MS = 5000L
    }
}
