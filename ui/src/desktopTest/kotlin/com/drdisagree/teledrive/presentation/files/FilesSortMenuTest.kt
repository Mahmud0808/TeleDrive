package com.drdisagree.teledrive.presentation.files

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.presentation.files.components.FilesSortMenu
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_sort_name
import com.drdisagree.teledrive.resources.files_sort_type
import com.drdisagree.teledrive.resources.search_section_folders
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FilesSortMenuTest {

    @get:Rule
    val rule = createComposeRule()

    private val fileSorts = mutableListOf<Pair<FileSortField, SortDirection>>()
    private val folderSorts = mutableListOf<Pair<FileSortField, SortDirection>>()

    @Test
    fun `the menu sorts files first`() {
        show()

        rule.onNodeWithText(text(Res.string.files_sort_type)).assertExists()
        rule.onNodeWithText(text(Res.string.files_sort_name)).performClick()

        assertEquals(listOf(FileSortField.NAME to SortDirection.ASCENDING), fileSorts)
        assertEquals(emptyList<Any>(), folderSorts)
    }

    @Test
    fun `the folders side sorts only folders`() {
        show()

        rule.onNodeWithText(text(Res.string.search_section_folders)).performClick()
        rule.onNodeWithText(text(Res.string.files_sort_type)).assertDoesNotExist()
        rule.onNodeWithText(text(Res.string.files_sort_name)).performClick()

        assertEquals(listOf(FileSortField.NAME to SortDirection.DESCENDING), folderSorts)
        assertEquals(emptyList<Any>(), fileSorts)
    }

    private fun show() = rule.setContent {
        FilesSortMenu(
            expanded = true,
            sort = DriveSort(fileField = FileSortField.SIZE, folderField = FileSortField.NAME),
            onDismiss = {},
            onSortFiles = { field, direction -> fileSorts += field to direction },
            onSortFolders = { field, direction -> folderSorts += field to direction }
        )
    }

    private fun text(resource: StringResource): String = runBlocking { getString(resource) }
}
