package com.drdisagree.teledrive.presentation.downloads

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.files.FileConflictChoice
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadPromptTest {
    companion object {
        @JvmStatic
        @BeforeClass
        fun setupDispatcher() = Dispatchers.setMain(Dispatchers.Unconfined)

        @JvmStatic
        @AfterClass
        fun resetDispatcher() = Dispatchers.resetMain()
    }

    @get:Rule
    val rule = createComposeRule()

    private val localPaths = mutableMapOf<String, String>()
    private val deletedOutside = mutableSetOf<String>()
    private val notBackedUp = mutableSetOf<String>()
    private val downloads = mutableListOf<String>()
    private val replacements = mutableListOf<String>()
    private val reported = mutableListOf<List<AppResult<String>>>()

    private val files = object : FileRepository by unused() {
        override suspend fun reconcileLocalCopies(ids: List<String>) {
            localPaths -= deletedOutside
        }

        override suspend fun filesByIds(ids: List<String>) = ids.map(::file)
    }

    private val transfers = object : TransferRepository by unused() {
        override suspend fun enqueueDownload(fileId: String, priority: Int): AppResult<String> {
            downloads += fileId
            return if (fileId in notBackedUp) {
                AppResult.Failure(AppError.NoRemoteCopy)
            } else {
                AppResult.Success(fileId)
            }
        }

        override suspend fun enqueueReplacement(fileId: String): AppResult<String> {
            replacements += fileId
            return AppResult.Success(fileId)
        }
    }

    private val prompt = DownloadPrompt(CoroutineScope(Dispatchers.Unconfined), files, transfers)

    @Test
    fun `files not on the device are queued without asking`() {
        request("a", "b")

        assertNull(prompt.conflict.value)
        assertEquals(listOf("a", "b"), downloads)
        assertEquals(2, reported.single().size)
    }

    @Test
    fun `nothing is queued until the choice is made`() {
        localPaths["a"] = "/downloads/a.jpg"

        request("a", "b")

        assertEquals(listOf("a.jpg"), prompt.conflict.value?.existing?.map { it.name })
        assertTrue(downloads.isEmpty() && replacements.isEmpty() && reported.isEmpty())
    }

    @Test
    fun `replacing leaves files missing on the device as plain downloads`() {
        localPaths["a"] = "/downloads/a.jpg"
        request("a", "b")
        prompt.replace()

        assertEquals(listOf("a"), replacements)
        assertEquals(listOf("b"), downloads)
        assertNull(prompt.conflict.value)
        assertEquals(2, reported.single().size)
    }

    @Test
    fun `answering twice queues once`() {
        localPaths["a"] = "/downloads/a.jpg"
        request("a")
        prompt.replace()
        prompt.replace()
        prompt.keepBoth()

        assertEquals(listOf("a"), replacements)
        assertTrue(downloads.isEmpty())
    }

    @Test
    fun `cancelling or skipping everything queues nothing`() {
        localPaths["a"] = "/downloads/a.jpg"
        request("a")
        prompt.cancel()
        prompt.replace()

        request("a")
        prompt.resolve(listOf(FileConflictChoice.SKIP))

        assertNull(prompt.conflict.value)
        assertTrue(downloads.isEmpty() && replacements.isEmpty() && reported.isEmpty())
    }

    @Test
    fun `a copy deleted outside the app does not ask`() {
        localPaths["a"] = "/downloads/a.jpg"
        deletedOutside += "a"

        request("a")

        assertNull(prompt.conflict.value)
        assertEquals(listOf("a"), downloads)
    }

    @Test
    fun `a file that was never backed up does not ask`() {
        localPaths["a"] = "/storage/a.jpg"
        notBackedUp += "a"

        request("a")

        assertNull(prompt.conflict.value)
        assertTrue(reported.single().single() is AppResult.Failure)
    }

    @Test
    fun `the dialog names a single file and closes on a choice`() {
        localPaths["a"] = "/downloads/a.jpg"
        rule.setContent { DownloadConflictDialog(prompt) }
        request("a")

        rule.onNodeWithText("“a.jpg” already exists").assertExists()
        rule.onNodeWithText("Keep both").performClick()

        rule.onNodeWithText("Keep both").assertDoesNotExist()
        assertEquals(listOf("a"), downloads)
        assertTrue(replacements.isEmpty())
    }

    @Test
    fun `several files each get their own choice`() {
        localPaths += listOf("a", "b", "c").associateWith { "/downloads/$it.jpg" }
        rule.setContent { DownloadConflictDialog(prompt) }
        request("a", "b", "c", "d")

        rule.onNodeWithText("These files already exist").assertExists()
        rule.onAllNodesWithText("Replace")[1].performClick()
        rule.onAllNodesWithText("Skip")[2].performClick()
        rule.onNodeWithText("Download").performClick()

        assertEquals(listOf("a"), replacements)
        assertEquals(listOf("c", "d"), downloads)
        assertEquals(listOf("a", "c", "d"), reported.single().map { (it as AppResult.Success).value })
    }

    private fun request(vararg ids: String) = runBlocking {
        prompt.request(ids.toList()) { reported += it }
    }

    private fun file(id: String) = DriveFile(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = 1,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = localPaths[id],
        contentHash = null,
        chatId = 1,
        messageId = 1L.takeIf { id !in notBackedUp },
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        isEncrypted = false,
        width = null,
        height = null,
        durationMs = null,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )
}
