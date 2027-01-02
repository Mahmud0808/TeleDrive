package com.drdisagree.teledrive.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.files.cachePath
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.app_nothing_matches_search
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_one_level
import com.drdisagree.teledrive.resources.files_new_folder
import com.drdisagree.teledrive.resources.files_search
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class FolderPickerDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private fun str(resource: StringResource): String = runBlocking { getString(resource) }

    private fun folder(id: String, name: String, parentId: String?) = DriveFolder(
        id = id,
        parentId = parentId,
        name = name,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 0L,
        modifiedAt = 0L
    )

    @Test
    fun `search mode focuses field and disables confirm and new folder until closed`() {
        var searching by mutableStateOf(false)
        var query by mutableStateOf("")
        var dismissed = false
        var confirmed: String? = "unset"

        rule.setContent {
            MaterialTheme {
                FolderPickerDialog(
                    title = "Save shared files to",
                    confirmLabel = "Save here",
                    childrenOf = { emptyList() },
                    nameOf = { it },
                    parentOf = { null },
                    onCreateFolder = { _, _ -> },
                    onConfirm = { confirmed = it },
                    onDismiss = { dismissed = true },
                    searchQuery = query,
                    searching = searching,
                    onSearchQueryChange = { query = it },
                    onSearchingChange = { active ->
                        searching = active
                        if (!active) query = ""
                    }
                )
            }
        }

        rule.onNodeWithText("Save here").assertIsEnabled()
        rule.onNodeWithContentDescription(str(Res.string.files_new_folder)).assertIsEnabled()

        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNode(hasSetTextAction()).assertIsFocused()
        rule.onNodeWithText("Save here").assertIsNotEnabled()
        rule.onNodeWithContentDescription(str(Res.string.files_new_folder)).assertIsNotEnabled()

        rule.onNodeWithContentDescription(str(Res.string.common_back)).performClick()
        rule.waitForIdle()

        assertEquals(false, dismissed)
        rule.onNodeWithText("Save here").assertIsEnabled()
        rule.onNodeWithContentDescription(str(Res.string.files_new_folder)).assertIsEnabled()

        rule.onNodeWithText("Save here").performClick()
        assertNull(confirmed)
    }

    @Test
    fun `empty results state is shown when search finishes with no hits`() {
        var searching by mutableStateOf(false)
        var query by mutableStateOf("missing")

        rule.setContent {
            MaterialTheme {
                FolderPickerDialog(
                    title = "Move to",
                    confirmLabel = "Move here",
                    childrenOf = { emptyList() },
                    nameOf = { it },
                    parentOf = { null },
                    onConfirm = {},
                    onDismiss = {},
                    searchQuery = query,
                    searching = searching,
                    onSearchQueryChange = { query = it },
                    onSearchingChange = { searching = it },
                    searchResults = emptyList(),
                    searchLoading = false
                )
            }
        }

        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNodeWithText(str(Res.string.app_no_results)).assertExists()
        rule.onNodeWithText(str(Res.string.app_nothing_matches_search)).assertExists()
    }

    @Test
    fun `opening a search hit navigates into it and seeds back navigation`() {
        val work = folder("work", "Work", parentId = null)
        val personal = folder("personal", "Personal", parentId = null)
        val workDocs = folder("wDocs", "Docs", parentId = "work")
        val personalDocs = folder("pDocs", "Docs", parentId = "personal")
        val names = mutableMapOf<String, String>()
        val parents = mutableMapOf<String, String?>()
        var searching by mutableStateOf(false)
        var query by mutableStateOf("Docs")
        var confirmed: String? = null

        val hits = listOf(
            FolderSearchHit(workDocs, listOf(work, workDocs)),
            FolderSearchHit(personalDocs, listOf(personal, personalDocs))
        )

        rule.setContent {
            MaterialTheme {
                FolderPickerDialog(
                    title = "Save shared files to",
                    confirmLabel = "Save here",
                    childrenOf = { emptyList() },
                    nameOf = { names[it].orEmpty() },
                    parentOf = { parents[it] },
                    onConfirm = { confirmed = it },
                    onDismiss = {},
                    searchQuery = query,
                    searching = searching,
                    onSearchQueryChange = { query = it },
                    onSearchingChange = { active ->
                        searching = active
                        if (!active) query = ""
                    },
                    searchResults = hits,
                    onSelectSearchHit = { hit ->
                        cachePath(hit, names, parents)
                        searching = false
                        query = ""
                    }
                )
            }
        }

        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Work").assertExists()
        rule.onNodeWithText("Personal").assertExists()
        rule.onNodeWithText("Personal").performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Docs").assertExists()
        rule.onNodeWithText("Save here").assertIsEnabled()

        rule.onNodeWithContentDescription(str(Res.string.common_one_level)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Personal").assertExists()

        rule.onNodeWithText("Save here").performClick()
        assertEquals("personal", confirmed)
    }

    @Test
    fun `backspace while searching edits text and escape leaves search`() {
        val rootFolder = folder("work", "Work", parentId = null)
        var searching by mutableStateOf(false)
        var query by mutableStateOf("")
        var editedQuery = ""
        var dismissed = false

        rule.setContent {
            MaterialTheme {
                FolderPickerDialog(
                    title = "Move to",
                    confirmLabel = "Move here",
                    childrenOf = { parentId -> if (parentId == null) listOf(rootFolder) else emptyList() },
                    nameOf = { if (it == "work") "Work" else "" },
                    parentOf = { null },
                    onConfirm = {},
                    onDismiss = { dismissed = true },
                    searchQuery = query,
                    searching = searching,
                    onSearchQueryChange = {
                        query = it
                        editedQuery = it
                    },
                    onSearchingChange = { active ->
                        searching = active
                        if (!active) query = ""
                    }
                )
            }
        }

        rule.onNodeWithText("Work").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNode(hasSetTextAction()).performTextInput("ab")
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performKeyInput {
            pressKey(Key.Backspace)
            pressKey(Key.Escape)
        }
        rule.waitForIdle()

        assertEquals("a", editedQuery)
        assertEquals(false, searching)
        assertEquals(false, dismissed)
        rule.onNodeWithContentDescription(str(Res.string.common_one_level)).assertExists()
        rule.onNodeWithText("Work").assertExists()
    }

    @Test
    fun `clear button empties query and returns focus to search field`() {
        var searching by mutableStateOf(false)
        var query by mutableStateOf("Work")

        rule.setContent {
            MaterialTheme {
                FolderPickerDialog(
                    title = "Move to",
                    confirmLabel = "Move here",
                    childrenOf = { emptyList() },
                    nameOf = { it },
                    parentOf = { null },
                    onConfirm = {},
                    onDismiss = {},
                    searchQuery = query,
                    searching = searching,
                    onSearchQueryChange = { query = it },
                    onSearchingChange = { active ->
                        searching = active
                        if (!active) query = ""
                    }
                )
            }
        }

        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription(str(Res.string.common_clear)).performClick()
        rule.waitForIdle()

        assertEquals("", query)
        rule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `dpad down moves focus from search field into results and backspace leaves search`() {
        val hitFolder = folder("work", "Work", parentId = null)
        val hit = FolderSearchHit(hitFolder, listOf(hitFolder))
        var searching by mutableStateOf(false)
        var query by mutableStateOf("Wor")

        rule.setContent {
            CompositionLocalProvider(LocalFocusRing provides true) {
                MaterialTheme {
                    FolderPickerDialog(
                        title = "Move to",
                        confirmLabel = "Move here",
                        childrenOf = { emptyList() },
                        nameOf = { it },
                        parentOf = { null },
                        onConfirm = {},
                        onDismiss = {},
                        searchQuery = query,
                        searching = searching,
                        onSearchQueryChange = { query = it },
                        onSearchingChange = { active ->
                            searching = active
                            if (!active) query = ""
                        },
                        searchResults = listOf(hit)
                    )
                }
            }
        }

        rule.onNodeWithContentDescription(str(Res.string.files_search)).performClick()
        rule.waitForIdle()

        rule.onNode(hasSetTextAction()).assertIsFocused()
        rule.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()

        rule.onNodeWithText("Work").assertIsFocused()

        rule.onNodeWithText("Work").performKeyInput { pressKey(Key.Backspace) }
        rule.waitForIdle()

        assertEquals(false, searching)
    }
}
