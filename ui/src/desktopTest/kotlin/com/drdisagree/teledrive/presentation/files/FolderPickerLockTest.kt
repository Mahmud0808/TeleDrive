package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.applock.HiddenLock
import com.drdisagree.teledrive.presentation.applock.LocalHiddenLock
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class FolderPickerLockTest {

    @get:Rule
    val rule = createComposeRule()

    private var locked by mutableStateOf(false)
    private val folders = listOf(
        folder("photos", null),
        folder("secret", null).copy(isHidden = true),
        folder("inside", "secret")
    )

    @Test
    fun `locking hidden closes an open hidden folder and removes it from the list`() {
        rule.setContent {
            CompositionLocalProvider(LocalHiddenLock provides HiddenLock(locked, {}, {})) {
                FolderPickerHost(
                    title = "Move to",
                    confirmLabel = "Move here",
                    loadChildren = { parentId -> folders.filter { it.parentId == parentId } },
                    searchFolders = { emptyList() },
                    createFolder = { _, _ -> true },
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }

        waitFor("secret")
        rule.onNodeWithText("secret").performClick()
        waitFor("inside")

        locked = true
        waitFor("photos")

        rule.onNodeWithText("inside").assertDoesNotExist()
        rule.onNodeWithText("secret").assertDoesNotExist()
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)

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
