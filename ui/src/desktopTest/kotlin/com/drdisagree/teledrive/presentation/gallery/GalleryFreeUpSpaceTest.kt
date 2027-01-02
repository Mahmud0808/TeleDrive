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
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.core.files.LocalCleanup
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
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
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.files.FileClipboard
import com.drdisagree.teledrive.presentation.platform.DeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.files_delete_local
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryFreeUpSpaceTest {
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

    private val removals = CopyOnWriteArrayList<List<String>>()
    private val removalThreads = CopyOnWriteArrayList<Thread>()
    private var consentNeeded = false
    private var consentGranted = true

    @Volatile
    private var consentAsked = false

    @Test
    fun `a backed up photo on the device can be freed after confirming`() {
        show(photo)
        openStorageMenu()
        click(Res.string.common_free_space)

        assertTrue(removals.isEmpty())

        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { removals.isNotEmpty() }

        assertEquals(listOf(listOf(photo.id)), removals)
    }

    @Test
    fun `the removal runs again once the system allows it`() {
        consentNeeded = true

        show(photo)
        openStorageMenu()
        click(Res.string.common_free_space)
        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { removals.size == 2 }

        assertEquals(listOf(listOf(photo.id), listOf(photo.id)), removals)
    }

    @Test
    fun `the removal does not run again when the system request is declined`() {
        consentNeeded = true
        consentGranted = false

        show(photo)
        openStorageMenu()
        click(Res.string.common_free_space)
        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { consentAsked }
        rule.waitForIdle()

        assertEquals(listOf(listOf(photo.id)), removals)
    }

    @Test
    fun `the removal does not block the screen`() {
        show(photo)
        openStorageMenu()
        click(Res.string.common_free_space)
        click(Res.string.files_delete_local)
        rule.waitUntil(TIMEOUT_MS) { removals.isNotEmpty() }

        assertNotEquals(rule.runOnUiThread { Thread.currentThread() }, removalThreads.single())
    }

    @Test
    fun `a photo that is only in the cloud has nothing to free`() {
        show(photo.copy(localPath = null))
        openStorageMenu()

        rule.onNodeWithText(label(Res.string.common_free_space)).assertDoesNotExist()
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
            override suspend fun deleteLocalCopy(ids: List<String>): AppResult<LocalCleanup> {
                removalThreads += Thread.currentThread()
                removals += ids

                return AppResult.Success(
                    if (consentNeeded && removals.size == 1) {
                        LocalCleanup(0, consentRequest = DeleteConsentRequest())
                    } else {
                        LocalCleanup(ids.size)
                    }
                )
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
            clipboard = FileClipboard(),
            notices = UserNotices()
        )

        rule.setContent {
            CompositionLocalProvider(
                LocalPlatformCapabilities provides FakeCapabilities,
                LocalDeleteConsentLauncher provides DeleteConsentLauncher { _, onResult ->
                    onResult(consentGranted)
                    consentAsked = true
                }
            ) {
                GalleryScreen(onOpenFile = { _, _ -> }, onOpenFolder = null, viewModel = model)
            }
        }

        waitFor(file.name)
        rule.onNodeWithText(file.name).performSemanticsAction(SemanticsActions.OnLongClick)
    }

    private fun openStorageMenu() {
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
