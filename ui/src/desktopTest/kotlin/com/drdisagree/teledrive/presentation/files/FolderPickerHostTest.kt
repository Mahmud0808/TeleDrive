package com.drdisagree.teledrive.presentation.files

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.drdisagree.teledrive.domain.model.DriveFolder
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class FolderPickerHostTest {

    @get:Rule
    val rule = createComposeRule()

    private val photos = folder("photos", null)
    private val trips = folder("trips", "photos")
    private val italy = folder("italy", "trips")
    private val folders = mutableListOf(photos, trips, italy)
    private val confirmed = mutableListOf<String?>()

    private fun show(excluded: Set<String> = emptySet()) = rule.setContent {
        FolderPickerHost(
            title = "Move to",
            confirmLabel = "Move here",
            loadChildren = { parentId -> folders.filter { it.parentId == parentId } },
            searchFolders = { query -> folders.filter { query in it.name }.map(::pathOf) },
            createFolder = { _, _ -> true },
            onConfirm = { confirmed += it },
            onDismiss = {},
            excludedFolderIds = excluded
        )
    }

    private fun search(query: String) {
        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNode(hasSetTextAction()).assertIsFocused().performTextInput(query)
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)

    @Test
    fun `a nested folder can be found, opened and picked`() {
        show()
        search("ital")
        waitFor("photos / trips")

        rule.onNodeWithText("italy").performClick()
        rule.onNodeWithText("Move here").performClick()

        assertEquals(listOf<String?>("italy"), confirmed)
    }

    @Test
    fun `going up from a found folder opens its parent`() {
        show()
        search("ital")
        waitFor("photos / trips")

        rule.onNodeWithText("italy").performClick()
        rule.onNodeWithContentDescription("Up one level").performClick()
        rule.onNodeWithText("Move here").performClick()

        assertEquals(listOf<String?>("trips"), confirmed)
    }

    @Test
    fun `folders being moved and everything inside them are left out`() {
        show(excluded = setOf("trips"))
        search("i")
        waitFor("Nothing matches your search.")

        rule.onNodeWithText("italy").assertDoesNotExist()
        rule.onNodeWithText("trips").assertDoesNotExist()
    }

    @Test
    fun `nothing can be confirmed while searching`() {
        show()
        search("ital")
        rule.onNodeWithText("Move here").assertIsNotEnabled()

        rule.onNodeWithContentDescription("Close search").performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.onNodeWithText("Move here").assertIsEnabled()
    }

    @Test
    fun `backspace in the search box stays in the same folder`() {
        show()
        waitFor("photos")
        rule.onNodeWithText("photos").performClick()
        waitFor("trips")

        search("x")
        rule.onNode(hasSetTextAction()).performKeyInput {
            pressKey(Key.Backspace)
            pressKey(Key.Backspace)
        }
        rule.onNodeWithText("Move here").performClick()

        assertEquals(listOf<String?>("photos"), confirmed)
    }

    @Test
    fun `hidden and archived folders are marked in the list and in search`() {
        folders[0] = photos.copy(isArchived = true)
        folders += folder("private", null).copy(isHidden = true)
        show()

        waitFor("photos")
        rule.onNodeWithContentDescription("Archived").assertExists()
        rule.onNodeWithContentDescription("Hidden").assertExists()

        search("ital")
        waitFor("photos / trips")

        rule.onNodeWithContentDescription("Archived").assertExists()
    }

    private fun pathOf(folder: DriveFolder): List<DriveFolder> =
        generateSequence(folder) { child -> folders.find { it.id == child.parentId } }.toList().reversed()

    private fun folder(id: String, parentId: String?) = DriveFolder(
        id = id,
        parentId = parentId,
        name = id,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )

    private companion object {
        const val TIMEOUT_MS = 5000L
    }
}
