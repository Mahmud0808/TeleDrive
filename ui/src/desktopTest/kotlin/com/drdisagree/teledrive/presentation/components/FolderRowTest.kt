package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.drdisagree.teledrive.domain.model.DriveFolder
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FolderRowTest {

    @get:Rule
    val rule = createComposeRule()

    private val folder = DriveFolder(
        id = "folder",
        parentId = null,
        name = "A very long folder name that does not fit on a single line of the list",
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1,
        fileCount = 3,
        sizeBytes = 2_048
    )

    private fun setContent(fullNames: Boolean = false, sizeBelow: Boolean = false) = rule.setContent {
        CompositionLocalProvider(
            LocalFullNames provides fullNames,
            LocalFolderSizeBelowCount provides sizeBelow
        ) {
            MaterialTheme {
                FolderRow(folder = folder, onClick = {}, modifier = Modifier.width(240.dp))
            }
        }
    }

    private fun nameHeight(): Dp = rule.onNodeWithText(folder.name, useUnmergedTree = true)
        .getUnclippedBoundsInRoot().height

    @Test
    fun `a long name stays on one line by default`() {
        setContent()

        assertTrue(nameHeight() < ONE_LINE_LIMIT)
    }

    @Test
    fun `a long name wraps when full names are on`() {
        setContent(fullNames = true)

        assertTrue(nameHeight() > ONE_LINE_LIMIT)
    }

    @Test
    fun `the size sits beside the file count by default`() {
        setContent()

        rule.onNodeWithText("3 files · ", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the size gets its own line when chosen`() {
        setContent(sizeBelow = true)

        rule.onNodeWithText("3 files", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("KB", substring = true, useUnmergedTree = true).assertExists()
    }

    private companion object {
        val ONE_LINE_LIMIT = 30.dp
    }
}
