package com.drdisagree.teledrive.presentation.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.rightClick
import androidx.lifecycle.SavedStateHandle
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.platform.DeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.FileSharer
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalFileSharer
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_organize
import com.drdisagree.teledrive.resources.common_share
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.preview_archived
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import com.drdisagree.teledrive.testing.unused
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTestApi::class)
class SearchFolderMenuTest {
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
        id = "trip",
        parentId = "parent",
        name = "Trip photos",
        isHidden = false,
        isArchived = true,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )

    private val loaded = LoadState.NotLoading(endOfPaginationReached = true)
    private val states = LoadStates(loaded, loaded, loaded)
    private val other = folder.copy(id = "walk", name = "Trip walks", isArchived = false)

    private val file = DriveFile(
        id = "file",
        folderId = null,
        name = "trip.jpg",
        sizeBytes = 12,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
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

    private val opened = CopyOnWriteArrayList<String>()
    private val trashed = CopyOnWriteArrayList<String>()
    private val archived = CopyOnWriteArrayList<Pair<String, Boolean>>()
    private val archivedFiles = CopyOnWriteArrayList<String>()

    @Test
    fun `holding a folder opens its menu`() {
        show(pointer = false)
        rule.onNodeWithText(folder.name).performSemanticsAction(SemanticsActions.OnLongClick)
        waitForDescription(Res.string.common_actions)
        rule.onNodeWithContentDescription(label(Res.string.common_actions)).performClick()
        click(Res.string.search_open_folder)

        assertEquals(listOf("parent"), opened)
    }

    @Test
    fun `right clicking a folder opens the same menu`() {
        show(pointer = true)
        rule.onNodeWithText(folder.name).performMouseInput { rightClick() }
        click(Res.string.common_organize)
        click(Res.string.preview_unarchive)

        assertEquals(listOf(folder.id to false), archived)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun `a folder goes to the trash only after confirming`() {
        show(pointer = true)
        rule.onNodeWithText(folder.name).performMouseInput { rightClick() }
        click(Res.string.common_move_trash)
        rule.waitForIdle()

        assertEquals(emptyList<String>(), trashed)

        click(Res.string.common_move_trash)
        rule.waitUntil(TIMEOUT_MS) { trashed.isNotEmpty() }

        assertEquals(listOf(folder.id), trashed)
    }

    @Test
    fun `a tap still opens the folder and archived ones are marked`() {
        show(pointer = false)
        waitForDescription(Res.string.preview_archived)
        rule.onNodeWithText(folder.name).performClick()

        assertEquals(listOf(folder.id), opened)
    }

    @Test
    fun `folders and files can be selected together`() {
        show(pointer = false)
        waitFor(file.name)
        rule.onNodeWithText(folder.name).performSemanticsAction(SemanticsActions.OnLongClick)
        waitFor("1")
        rule.onNodeWithText(other.name).performClick()
        waitFor("2")
        rule.onNodeWithText(file.name).performClick()
        waitFor("3")
        rule.onNodeWithContentDescription(label(Res.string.common_actions)).performClick()
        waitFor(label(Res.string.common_organize))

        rule.onNodeWithText(label(Res.string.common_share)).assertDoesNotExist()

        click(Res.string.common_organize)
        click(Res.string.files_archive)
        rule.waitUntil(TIMEOUT_MS) { archived.size == 2 }

        assertEquals(listOf(folder.id to true, other.id to true), archived)
        assertEquals(listOf(file.id), archivedFiles)
        assertEquals(emptyList<String>(), opened)
    }

    private fun show(pointer: Boolean) {
        val files = object : FileRepository by unused() {
            override fun searchFolders(
                query: String,
                showHidden: Boolean,
                showArchived: Boolean,
                underFolderId: String?
            ) = flowOf(listOf(folder, other))
            override fun observeArchivedTreeIds() = flowOf(setOf(folder.id))
            override fun pagedFiles(spec: FileQuerySpec) = flowOf(PagingData.from(listOf(file), states))
            override fun observeFilesByIds(ids: List<String>) = flowOf(listOf(file).filter { it.id in ids })
            override suspend fun fileIdsInTree(folderId: String) = emptyList<String>()
            override suspend fun getFolder(id: String) = folder.takeIf { it.id == id }
            override suspend fun folderSize(id: String) = 0L
            override suspend fun setFolderArchived(id: String, archived: Boolean) {
                this@SearchFolderMenuTest.archived += id to archived
            }
            override suspend fun setFilesArchived(ids: List<String>, archived: Boolean) {
                archivedFiles += ids
            }
        }

        val model = SearchViewModel(
            savedStateHandle = SavedStateHandle(),
            fileRepository = files,
            trashRepository = object : TrashRepository by unused() {
                override suspend fun moveFolderToTrash(id: String): AppResult<Unit> {
                    trashed += id
                    return AppResult.Success(Unit)
                }
            },
            transferRepository = unused(),
            makeAvailableOffline = MakeAvailableOfflineUseCase(files, unused()),
            notices = UserNotices()
        )

        rule.setContent {
            CompositionLocalProvider(
                LocalPlatformCapabilities provides FakeCapabilities(pointer),
                LocalFileSharer provides FileSharer { _, _, _ -> },
                LocalDeleteConsentLauncher provides DeleteConsentLauncher { _, _ -> }
            ) {
                SearchScreen({}, { _, _ -> }, { id, _ -> opened += id }, model)
            }
        }

        model.setQuery("trip")
        waitFor(folder.name)
    }

    private fun click(resource: StringResource) {
        val text = label(resource)
        waitFor(text)
        rule.onNode(hasText(text) and hasClickAction()).performClick()
    }

    private fun waitFor(text: String) =
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForDescription(resource: StringResource) {
        val matcher = hasContentDescription(label(resource))
        rule.waitUntil(TIMEOUT_MS) {
            rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun label(resource: StringResource) = runBlocking { getString(resource) }

    private class FakeCapabilities(override val usesPointerSelection: Boolean) : PlatformCapabilities {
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
    }
}
