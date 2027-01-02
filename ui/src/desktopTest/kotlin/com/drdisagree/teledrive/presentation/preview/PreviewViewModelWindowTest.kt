package com.drdisagree.teledrive.presentation.preview

import androidx.lifecycle.SavedStateHandle
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.CacheTrimmer
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.core.media.StreamedFiles
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.usecase.MakeAvailableOfflineUseCase
import com.drdisagree.teledrive.presentation.common.UserNotices
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewViewModelWindowTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `stale pagination does not merge into a recentered window`() = runTest(dispatcher) {
        val allFiles = (0 until FILE_COUNT).map { mediaFile("f$it") }
        val gate = CompletableDeferred<Unit>()
        var blockNextBatch = false
        val repository = fakeRepository(allFiles) { requested ->
            if (blockNextBatch && "f101" in requested) gate.await()
            allFiles.filter { it.id in requested }
        }
        val model = viewModel(repository)
        advanceUntilIdle()

        blockNextBatch = true
        model.onPageShown("f$PAGINATE_AT")
        advanceUntilIdle()
        val targetIndex = model.preparePage("f$FAR_TARGET")
        advanceUntilIdle()

        gate.complete(Unit)
        advanceUntilIdle()

        val loadedIds = model.uiState.value.files.map { it.id }
        assertEquals(loadedIds.size, loadedIds.distinct().size)
        assertTrue(targetIndex != null && loadedIds[targetIndex] == "f$FAR_TARGET")
        assertTrue("f101" !in loadedIds)
    }

    @Test
    fun `two quick preparePage calls leave uiState on the second slice`() = runTest(dispatcher) {
        val allFiles = (0 until FILE_COUNT).map { mediaFile("f$it") }
        val firstGate = CompletableDeferred<Unit>()
        val repository = fakeRepository(allFiles) { requested ->
            if ("f$FIRST_TARGET" in requested) firstGate.await()
            allFiles.filter { it.id in requested }
        }
        val model = viewModel(repository)
        advanceUntilIdle()

        val firstJump = async { model.preparePage("f$FIRST_TARGET") }
        advanceUntilIdle()
        val secondIndex = model.preparePage("f$SECOND_TARGET")
        advanceUntilIdle()

        firstGate.complete(Unit)
        val firstResult = firstJump.await()
        advanceUntilIdle()

        val state = model.uiState.value
        assertNull(firstResult)
        assertTrue(secondIndex != null && state.files[secondIndex].id == "f$SECOND_TARGET")
        assertEquals("f$SECOND_TARGET", state.files[state.initialIndex].id)
    }

    @Test
    fun `preparePage keeps window and uiState unchanged when target is missing`() = runTest(dispatcher) {
        val allFiles = (0 until FILE_COUNT).map { mediaFile("f$it") }
        val repository = fakeRepository(allFiles) { requested ->
            allFiles.filter { it.id in requested && it.id != "f$FAR_TARGET" }
        }
        val model = viewModel(repository)
        advanceUntilIdle()
        val before = model.uiState.value

        val result = model.preparePage("f$FAR_TARGET")
        advanceUntilIdle()

        assertNull(result)
        assertEquals(before, model.uiState.value)
    }

    private fun viewModel(fileRepository: FileRepository): PreviewViewModel {
        val settings = object : SettingsRepository by unused() {
            override val preferences = flowOf(UserPreferences())
        }
        val streamCrypto = StreamCrypto()
        val driveKeys = DriveKeys(unused(), unused(), settings)
        val inspector = StorageInspector(unused())
        val testDispatchers = object : DispatcherProvider {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
        }
        val resolver = PreviewContentResolver(
            storagePaths = unused(),
            telegramClient = unused(),
            streamCrypto = streamCrypto,
            driveKeys = driveKeys,
            cacheDao = unused(),
            filePartDao = unused(),
            settingsRepository = settings,
            thumbnailStore = unused(),
            networkMonitor = unused(),
            cacheTrimmer = CacheTrimmer(unused(), unused(), settings, inspector),
            dispatchers = testDispatchers
        )
        val mediaSources = MediaSourceFactory(
            telegramClient = unused(),
            streamCrypto = streamCrypto,
            driveKeys = driveKeys,
            filePartDao = unused(),
            streamedFiles = StreamedFiles(unused(), unused(), settings, inspector)
        )
        return PreviewViewModel(
            savedStateHandle = previewHandle(),
            fileRepository = fileRepository,
            trashRepository = unused(),
            transferRepository = unused(),
            settingsRepository = settings,
            contentResolver = resolver,
            mediaSourceFactory = mediaSources,
            localStreamServer = LocalStreamServer(),
            notices = UserNotices(),
            playbackPositions = unused(),
            fileActions = PreviewFileActions(fileRepository, MakeAvailableOfflineUseCase(fileRepository, unused()))
        )
    }

    private fun previewHandle(): SavedStateHandle = SavedStateHandle(
        mapOf(
            "fileId" to "f0",
            "folderId" to null,
            "filterByFolder" to false,
            "nameQuery" to null,
            "categories" to null,
            "favoritesOnly" to false,
            "availableOfflineOnly" to false,
            "hiddenOnly" to false,
            "archivedOnly" to false,
            "showHidden" to false,
            "showArchived" to false,
            "sortField" to null,
            "sortDescending" to false
        )
    )

    private fun fakeRepository(
        allFiles: List<DriveFile>,
        loadFiles: suspend (List<String>) -> List<DriveFile>
    ): FileRepository = object : FileRepository by unused() {
        override suspend fun getFile(id: String): DriveFile? = allFiles.firstOrNull { it.id == id }
        override suspend fun fileIds(spec: FileQuerySpec): List<String> = allFiles.map { it.id }
        override suspend fun getFiles(ids: List<String>): List<DriveFile> = loadFiles(ids)
    }

    private fun mediaFile(id: String) = DriveFile(
        id = id,
        folderId = null,
        name = "$id.mp4",
        sizeBytes = 100L,
        mimeType = "video/mp4",
        category = FileCategory.VIDEO,
        localPath = null,
        contentHash = null,
        chatId = 1L,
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
        createdAt = 1L,
        modifiedAt = 1L,
        addedAt = 1L
    )

    private companion object {
        const val FILE_COUNT = 500
        const val PAGINATE_AT = 90
        const val FIRST_TARGET = 450
        const val SECOND_TARGET = 250
        const val FAR_TARGET = 400
    }
}
