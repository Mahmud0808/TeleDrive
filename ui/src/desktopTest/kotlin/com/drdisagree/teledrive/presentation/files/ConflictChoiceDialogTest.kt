package com.drdisagree.teledrive.presentation.files

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConflictChoiceDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private val confirmed = mutableListOf<FileConflictChoice>()

    private fun show(vararg names: String) = rule.setContent {
        ConflictChoiceDialog(
            title = "Title",
            message = "Message",
            names = names.toList(),
            options = listOf(
                FileConflictChoice.REPLACE to "Replace",
                FileConflictChoice.KEEP_BOTH to "Keep both",
                FileConflictChoice.SKIP to "Skip"
            ),
            initial = FileConflictChoice.KEEP_BOTH,
            confirmLabel = "Confirm",
            onConfirm = { confirmed += it },
            onDismiss = {}
        )
    }

    private fun confirm() = rule.onNodeWithText("Confirm").performClick()

    @Test
    fun `apply to all sets every file at once`() {
        show(*FILES)

        rule.onAllNodesWithText("Skip")[0].performClick()
        confirm()

        assertEquals(List(FILES.size) { FileConflictChoice.SKIP }, confirmed)
    }

    @Test
    fun `one file can still differ after apply to all`() {
        show("a.jpg", "b.jpg")

        rule.onAllNodesWithText("Skip")[0].performClick()
        rule.onAllNodesWithText("Replace")[2].performClick()
        confirm()

        assertEquals(listOf(FileConflictChoice.SKIP, FileConflictChoice.REPLACE), confirmed)
    }

    @Test
    fun `a single item has no apply to all`() {
        show("a.jpg")

        rule.onNodeWithText("Apply to all").assertDoesNotExist()
    }

    private companion object {
        val FILES = arrayOf("a.jpg", "b.jpg", "c.jpg")
    }
}
