package com.drdisagree.teledrive.presentation.files

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.LocalCleanup
import com.drdisagree.teledrive.core.files.MergedFolders
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.platform.LocalFolderPicker
import com.drdisagree.teledrive.presentation.platform.LocalMultiFilePicker
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.files_delete_local
import com.drdisagree.teledrive.testing.unused
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FolderFreeUpSpaceTest {
    companion object {
        private const val TIMEOUT_MS = 5000L

        @JvmStatic
        @BeforeClass
        fun setupDispatcher() = Dispatchers.setMain(Dispatchers.Unconfined)

        @JvmStatic
        @AfterClass
        fun resetDispatcher() = Dispatchers.resetMain()
    }

    @get:Rule
    val rule = createComposeRule()

    private val folder = DriveFolder(
        id = "folder",
        parentId = null,
        name = "Holiday",
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )

    private val nested = DriveFile(
        id = "nested",
        folderId = "subfolder",
        name = "nested.jpg",
        sizeBytes = 12,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = File.createTempFile("nested", ".jpg").apply { deleteOnExit() }.absolutePath,
        contentHash = null,
        chatId = 1,
        messageId = 1,
        remoteFileId = "remote",
        remoteUniqueId = null,
        backupState = BackupState.BACKED_UP,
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

    private val loose = nested.copy(id = "loose", folderId = null, name = "loose.jpg")

    private val removals = mutableListOf<List<String>>()
    private val reconciled = mutableListOf<String>()
    private var removalThread: Thread? = null

    @Volatile
    private var folderChecked = false

    @Test
    fun `a folder with backed up files on the device can be freed after confirming`() {
        show(nested)
        openStorageMenu(folder.name)
        click(Res.string.common_free_space)

        assertTrue(removals.isEmpty())

        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { removals.isNotEmpty() }

        assertEquals(listOf(listOf(nested.id)), removals)
        assertTrue(removalThread!!.name.startsWith("DefaultDispatcher"))
    }

    @Test
    fun `files and folders selected together are freed in one go`() {
        show(nested)
        openStorageMenu(folder.name, loose.name)
        click(Res.string.common_free_space)
        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { removals.isNotEmpty() }

        assertEquals(listOf(listOf(loose.id, nested.id)), removals)
    }

    @Test
    fun `a folder whose files are only in the cloud has nothing to free`() {
        show(nested.copy(localPath = null))
        openStorageMenu(folder.name)

        assertNothingToFree()
    }

    @Test
    fun `selecting a folder leaves the paths of files it cannot find alone`() {
        show(nested.copy(localPath = "/missing/nested.jpg"))
        openStorageMenu(folder.name)

        assertNothingToFree()
        assertTrue(reconciled.isEmpty())
    }

    @Test
    fun `a folder whose files are not backed up has nothing to free`() {
        show(nested.copy(messageId = null, remoteFileId = null, backupState = BackupState.NONE))
        openStorageMenu(folder.name)

        assertNothingToFree()
    }

    private fun show(inFolder: DriveFile) {
        val stored = listOf(loose, inFolder)
        val files = object : FileRepository by unused() {
            override fun observeFolders(
                parentId: String?,
                showHidden: Boolean,
                showArchived: Boolean,
                sortField: FileSortField,
                sortDirection: SortDirection
            ) = flowOf(listOf(folder))
            override fun pagedFiles(spec: FileQuerySpec) = flowOf(PagingData.from(listOf(loose)))
            override fun observeFilesByIds(ids: List<String>) = flowOf(stored.filter { it.id in ids })
            override suspend fun getFiles(ids: List<String>): List<DriveFile> {
                folderChecked = true
                return stored.filter { it.id in ids }
            }
            override suspend fun fileIdsInTree(folderId: String) = listOf(inFolder.id)
            override suspend fun reconcileLocalCopies(ids: List<String>) {
                reconciled += ids
            }
            override suspend fun deleteLocalCopy(ids: List<String>): AppResult<LocalCleanup> {
                removalThread = Thread.currentThread()
                removals += ids

                return AppResult.Success(LocalCleanup(ids.size))
            }
        }

        val model = FilesViewModel(
            savedStateHandle = SavedStateHandle(),
            fileRepository = files,
            trashRepository = unused(),
            transferRepository = unused(),
            settingsRepository = object : SettingsRepository by unused() {
                override val preferences = flowOf(UserPreferences(viewMode = ViewMode.LIST))
            },
            channelRepository = object : ChannelRepository by unused() {
                override fun observeActiveSort() = flowOf(DriveSort())
            },
            syncRepository = unused(),
            fileImporter = unused(),
            pendingShare = object : PendingShare by unused() {
                override val uris = MutableStateFlow(emptyList<String>())
            },
            makeAvailableOffline = MakeAvailableOfflineUseCase(files, unused()),
            clipboard = FileClipboard(),
            notices = UserNotices(),
            mergedFolders = MergedFolders()
        )

        rule.setContent {
            CompositionLocalProvider(
                LocalPlatformCapabilities provides FakeCapabilities,
                LocalMultiFilePicker provides unused(),
                LocalFolderPicker provides unused(),
                LocalFileSharer provides unused(),
                LocalDeleteConsentLauncher provides unused()
            ) {
                FilesScreen(
                    onOpenFolder = {},
                    onOpenCrumb = {},
                    onOpenFile = { _, _ -> },
                    onOpenSearch = {},
                    onNewNote = {},
                    onEditNote = { _, _ -> },
                    onBack = null,
                    onReplaceFolder = {},
                    viewModel = model
                )
            }
        }
    }

    private fun assertNothingToFree() {
        waitFor(label(Res.string.common_download))
        rule.waitUntil(TIMEOUT_MS) { folderChecked }
        rule.waitForIdle()
        rule.onNodeWithText(label(Res.string.common_free_space)).assertDoesNotExist()
    }

    private fun openStorageMenu(vararg selected: String) {
        selected.forEach { name ->
            waitFor(name)
            rule.onNodeWithText(name).performSemanticsAction(SemanticsActions.OnLongClick)
        }

        rule.onNodeWithContentDescription(label(Res.string.common_actions)).performClick()
        click(Res.string.common_storage_actions)
    }

    private fun click(resource: StringResource) {
        val text = label(resource)
        waitFor(text)
        rule.onNodeWithText(text).performClick()
    }

    private fun waitFor(text: String) =
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun label(resource: StringResource) = runBlocking { getString(resource) }

    private object FakeCapabilities : PlatformCapabilities {
        override val supportsAutoBackup = false
        override val supportsBackupConditions = false
        override val supportsNotificationSettings = false
        override val detectsMeteredNetworks = false
        override val supportsBackgroundPlayback = false
        override val supportsStartWithComputer = false
        override val requiresPermissions = false
        override val supportsPullToRefresh = false
        override val supportsAppLock = false
        override val usesRemoteControl = false
        override val supportsScreenCaptureBlocking = false
        override val supportsDynamicColor = false
        override val usesPointerSelection = false
    }
}
