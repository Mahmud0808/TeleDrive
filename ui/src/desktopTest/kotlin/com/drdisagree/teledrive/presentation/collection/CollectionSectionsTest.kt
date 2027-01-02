package com.drdisagree.teledrive.presentation.collection

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.paging.PagingData
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.GalleryDay
import com.drdisagree.teledrive.domain.model.GalleryEntry
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.MediaAlbum
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.model.ViewMode
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.presentation.files.FileClipboard
import com.drdisagree.teledrive.presentation.gallery.GalleryViewModel
import com.drdisagree.teledrive.presentation.navigation.Route
import com.drdisagree.teledrive.presentation.platform.DeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.gallery_tab_albums
import com.drdisagree.teledrive.resources.nav_files
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionSectionsTest {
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

    private val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }

    private val photo = DriveFile(
        id = "photo",
        folderId = "folder",
        name = "fixture.jpg",
        sizeBytes = 12,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = null,
        chatId = 1,
        messageId = null,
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

    private val files = object : FileRepository by unused() {
        override fun observeHiddenAlbums(sortField: FileSortField, direction: SortDirection) =
            flowOf(listOf(MediaAlbum("folder", "Fixture", 1, null, 1)))
        override fun galleryDays(spec: FileQuerySpec) = flowOf(emptyList<GalleryDay>())
        override suspend fun getFiles(ids: List<String>) = emptyList<DriveFile>()
        override fun pagedGallery(spec: FileQuerySpec) = flowOf(
            PagingData.from<GalleryEntry>(
                if (spec.hiddenOnly && spec.showHidden) listOf(GalleryEntry.Item(photo)) else emptyList()
            )
        )
    }

    private val settings = object : SettingsRepository by unused() {
        override val preferences = flowOf(UserPreferences(galleryViewMode = ViewMode.LIST))
    }

    @After
    fun close() {
        owner.viewModelStore.clear()
        stopKoin()
    }

    @Test
    fun `files gallery album and preview keep the hidden scope`() {
        startKoin {
            modules(module {
                viewModel {
                    GalleryViewModel(
                        savedStateHandle = get(),
                        fileRepository = files,
                        trashRepository = unused(),
                        transferRepository = unused(),
                        settingsRepository = settings,
                        syncRepository = unused(),
                        makeAvailableOffline = MakeAvailableOfflineUseCase(files, unused()),
                        clipboard = FileClipboard(),
                        notices = UserNotices()
                    )
                }
            })
        }

        var preview: Route.Preview? = null
        rule.setContent {
            CompositionLocalProvider(
                LocalPlatformCapabilities provides FakeCapabilities,
                LocalDeleteConsentLauncher provides DeleteConsentLauncher { _, _ -> },
                LocalViewModelStoreOwner provides owner
            ) {
                CollectionSections(false, {}, { id, sequence -> preview = sequence.routeFor(id) }) { onShowGallery ->
                    Text("files fixture", Modifier.clickable(onClick = onShowGallery))
                }
            }
        }

        fun click(text: String) {
            rule.waitUntil(5000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText(text).performClick()
        }

        fun label(res: StringResource) = runBlocking { getString(res) }

        fun tap(description: String) {
            rule.waitUntil(5000) {
                rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onNodeWithContentDescription(description).performClick()
        }

        click("files fixture")
        click(label(Res.string.gallery_tab_albums))
        click("Fixture")
        click(photo.name)

        rule.runOnIdle {
            val route = requireNotNull(preview)
            assertTrue(route.hiddenOnly && route.filterByFolder)
            assertEquals("folder", route.folderId)
            assertEquals(photo.id, route.fileId)
        }

        tap(label(Res.string.common_back))
        tap(label(Res.string.nav_files))
        rule.onNodeWithText("files fixture").assertExists()
    }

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
