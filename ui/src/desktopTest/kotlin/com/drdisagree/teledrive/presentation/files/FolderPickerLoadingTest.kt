package com.drdisagree.teledrive.presentation.files

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.drdisagree.teledrive.domain.model.DriveFolder
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class FolderPickerLoadingTest {

    @get:Rule
    val rule = createComposeRule()

    private val opened = CompletableDeferred<List<DriveFolder>>()

    @Test
    fun `the previous folders stay until the opened folder has loaded`() {
        rule.setContent {
            FolderPickerHost(
                title = "Move to",
                confirmLabel = "Move here",
                loadChildren = { parentId -> if (parentId == null) listOf(folder("photos")) else opened.await() },
                searchFolders = { emptyList() },
                createFolder = { _, _ -> true },
                onConfirm = {},
                onDismiss = {}
            )
        }

        waitFor("photos")
        rule.onNodeWithText("photos").performClick()
        rule.onAllNodesWithText("photos").assertCountEquals(2)
        rule.onNodeWithText(EMPTY).assertDoesNotExist()

        opened.complete(emptyList())
        waitFor(EMPTY)
    }

    private fun waitFor(text: String) =
        rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)

    private fun folder(id: String) = DriveFolder(
        id = id,
        parentId = null,
        name = id,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )

    private companion object {
        const val EMPTY = "No subfolders here"
        const val TIMEOUT_MS = 5000L
    }
}
