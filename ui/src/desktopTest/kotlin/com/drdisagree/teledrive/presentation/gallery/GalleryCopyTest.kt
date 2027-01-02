package com.drdisagree.teledrive.presentation.gallery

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
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.GalleryDay
import com.drdisagree.teledrive.domain.model.GalleryEntry
import com.drdisagree.teledrive.domain.model.MediaAlbum
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.files.FileClipboard
import com.drdisagree.teledrive.presentation.platform.DeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_copy_here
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

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryCopyTest {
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

    private val photo = DriveFile(
        id = "photo",
        folderId = null,
        name = "fixture.jpg",
        sizeBytes = 12,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = "/missing/fixture.jpg",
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

    private val target = DriveFolder(
        id = "target",
        parentId = null,
        name = "Holiday",
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )

    private val copies = CopyOnWriteArrayList<Pair<List<String>, String?>>()

    @Test
    fun `a selected photo can be copied into a folder`() {
        show(photo)
        rule.onNodeWithContentDescription(label(Res.string.common_actions)).performClick()
        click(Res.string.files_copy)
        waitFor(target.name)
        rule.onNodeWithText(target.name).performClick()
        click(Res.string.files_copy_here)
        waitFor("Copied 1 file")

        assertEquals(listOf(listOf(photo.id) to target.id), copies)
    }

    private fun show(file: DriveFile) {
        val files = object : FileRepository by unused() {
            override fun observeFavoritesAlbum(sortField: FileSortField) = flowOf<MediaAlbum?>(null)
            override fun observeAlbums(sortField: FileSortField, direction: SortDirection) =
                flowOf(emptyList<MediaAlbum>())
            override fun galleryDays(spec: FileQuerySpec) = flowOf(emptyList<GalleryDay>())
            override fun pagedGallery(spec: FileQuerySpec) =
                flowOf(PagingData.from<GalleryEntry>(listOf(GalleryEntry.Item(file))))
            override suspend fun getFiles(ids: List<String>) = listOf(file).filter { it.id in ids }
            override fun observeFolders(
                parentId: String?,
                showHidden: Boolean,
                showArchived: Boolean,
                sortField: FileSortField,
                sortDirection: SortDirection
            ) = flowOf(listOf(target).filter { it.parentId == parentId })
            override suspend fun copyFiles(ids: List<String>, targetFolderId: String?): AppResult<Int> {
                copies += ids to targetFolderId

                return AppResult.Success(ids.size)
            }
        }

        val model = GalleryViewModel(
            savedStateHandle = SavedStateHandle(),
            fileRepository = files,
            trashRepository = unused(),
            transferRepository = unused(),
            settingsRepository = object : SettingsRepository by unused() {
                override val preferences = flowOf(UserPreferences(galleryViewMode = ViewMode.LIST))
            },
            syncRepository = unused(),
            makeAvailableOffline = MakeAvailableOfflineUseCase(files, unused()),
            clipboard = FileClipboard()
        )

        rule.setContent {
            CompositionLocalProvider(
                LocalPlatformCapabilities provides FakeCapabilities,
                LocalDeleteConsentLauncher provides DeleteConsentLauncher { _, _ -> }
            ) {
                GalleryScreen(onOpenFile = { _, _ -> }, onOpenFolder = null, viewModel = model)
            }
        }

        waitFor(file.name)
        rule.onNodeWithText(file.name).performSemanticsAction(SemanticsActions.OnLongClick)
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
