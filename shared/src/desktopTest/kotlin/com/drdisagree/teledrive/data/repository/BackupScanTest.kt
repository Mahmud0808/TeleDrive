package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.MediaInfo
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramLimits
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.transfer.BackupIssueNotifier
import com.drdisagree.teledrive.core.transfer.CountingBackupSessionTracker
import com.drdisagree.teledrive.core.transfer.MissingSourceCleaner
import com.drdisagree.teledrive.core.transfer.PartUploader
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.data.local.entity.BackupRecordEntity
import com.drdisagree.teledrive.data.local.entity.BackupSessionEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.domain.model.PendingUploads
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.DecideBackupActionUseCase
import com.drdisagree.teledrive.domain.usecase.EvaluateExclusionsUseCase
import com.drdisagree.teledrive.domain.usecase.ValidateUploadUseCase
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupScanTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val root: File = Files.createTempDirectory("storage").toFile()
    private val media = File(root, "WhatsApp/Media").apply { mkdirs() }
    private val downloads = File(media, "TeleDrive")
    private var kicks = 0
    private val reported = mutableSetOf<Long>()

    @After
    fun tearDown() {
        harness.close()
        root.deleteRecursively()
    }

    @Test
    fun `a scan creates drive folders only for files it backs up`() = runBlocking {
        File(media, "Images").mkdirs()
        File(media, "Images/a.jpg").writeText("a")
        File(media, "Private").mkdirs()
        File(media, "Private/b.jpg").writeText("b")

        backups(exclude = File(media, "Private").absolutePath).startBackup(BackupTrigger.MANUAL)

        val names = database.folderDao().allFolders(TEST_CHAT).map { it.name }
        assertTrue(names.any { it.endsWith("Images") })
        assertTrue(names.none { "Private" in it })
    }

    @Test
    fun `last backup time belongs to the drive it was made for`() = runBlocking {
        val backupDao = database.backupDao()
        backupDao.upsertRecord(BackupRecordEntity("r1", "/a", null, 1, 1, null, backedUpAt = 100, chatId = TEST_CHAT))
        backupDao.upsertRecord(BackupRecordEntity("r2", "/b", null, 1, 1, null, backedUpAt = 500, chatId = OTHER_CHAT))

        assertEquals(100L, backupDao.observeLastBackupAt(TEST_CHAT).first())
        assertEquals(500L, backupDao.observeLastBackupAt(OTHER_CHAT).first())
    }

    @Test
    fun `canceling a backup removes the empty folders it created`() = runBlocking {
        File(media, "Images").mkdirs()
        File(media, "Images/a.jpg").writeText("a")

        val repository = backups(exclude = null)
        val sessionId = (repository.startBackup(BackupTrigger.MANUAL) as AppResult.Success).value.single()
        assertTrue(database.folderDao().allFolders(TEST_CHAT).isNotEmpty())

        repository.cancelBackup(sessionId)

        assertTrue(database.folderDao().allFolders(TEST_CHAT).isEmpty())
        assertTrue(database.folderDao().pendingPublishCount() > 0)
    }

    @Test
    fun `a scan backs up the folders of drives that are not selected`() = runBlocking {
        val photos = File(root, "DCIM/Camera").apply { mkdirs() }
        val photo = File(photos, "p.jpg").apply { writeText("p") }
        File(media, "a.jpg").writeText("a")

        backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to photos))
            .startBackup(BackupTrigger.MANUAL)

        assertNotNull(database.fileDao().byLocalPath(photo.absolutePath, OTHER_CHAT))
        assertNull(database.fileDao().byLocalPath(photo.absolutePath, TEST_CHAT))
        assertNotNull(database.fileDao().byLocalPath(File(media, "a.jpg").absolutePath, TEST_CHAT))
    }

    @Test
    fun `each drive gets its own session with its own counts`() = runBlocking {
        val sessions = startOnBothDrives()

        assertEquals(1, sessions.getValue(TEST_CHAT).totalFiles)
        assertEquals(2, sessions.getValue(OTHER_CHAT).totalFiles)
    }

    @Test
    fun `canceling one drive's backup leaves the other drive's queue alone`() = runBlocking {
        val sessions = startOnBothDrives()

        bothDrives().cancelBackup(sessions.getValue(OTHER_CHAT).id)

        assertEquals(listOf(TEST_CHAT), database.backupDao().activeSessions().map { it.chatId })
        assertEquals(listOf(TransferState.QUEUED), statesOf(sessions.getValue(TEST_CHAT).id))
    }

    @Test
    fun `pausing and resuming one drive's backup leaves the other drive running`() = runBlocking {
        val sessions = startOnBothDrives()
        val paused = sessions.getValue(OTHER_CHAT).id

        bothDrives().pauseBackup(paused)
        bothDrives().refreshActiveSessions()

        assertEquals(BackupSessionStatus.PAUSED, database.backupDao().sessionById(paused)!!.status)
        assertEquals(
            BackupSessionStatus.RUNNING,
            database.backupDao().sessionById(sessions.getValue(TEST_CHAT).id)!!.status
        )
        assertEquals(listOf(TransferState.QUEUED), statesOf(sessions.getValue(TEST_CHAT).id))

        bothDrives().resumeBackup(paused)

        assertEquals(listOf(TransferState.QUEUED, TransferState.QUEUED), statesOf(paused))
    }

    @Test
    fun `a drive still backing up does not block a scan of another drive`() = runBlocking {
        File(media, "a.jpg").writeText("a")
        val first = (backups(exclude = null).startBackup(BackupTrigger.MANUAL) as AppResult.Success)
            .value.single()

        File(media, "later.jpg").writeText("later")
        val second = startOnBothDrives().getValue(OTHER_CHAT).id

        assertEquals(1, statesOf(first).size)
        assertEquals(2, statesOf(second).size)
        assertTrue(bothDrives().startBackup(BackupTrigger.MANUAL) is AppResult.Failure)
    }

    @Test
    fun `an automatic backup reports only the drive whose folder cannot be read`() = runBlocking {
        File(media, "a.jpg").writeText("a")
        val unreadable = File(root, "not-a-folder").apply { writeText("x") }
        val repository = backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to unreadable))

        repository.startBackup(BackupTrigger.SCHEDULED)

        assertEquals(setOf(OTHER_CHAT), reported)

        unreadable.delete()
        unreadable.mkdirs()
        repository.startBackup(BackupTrigger.SCHEDULED)

        assertTrue(reported.isEmpty())
    }

    @Test
    fun `a manual backup leaves an unreadable folder to the in-app message`() = runBlocking {
        val unreadable = File(root, "not-a-folder").apply { writeText("x") }

        val result = backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to unreadable))
            .startBackup(BackupTrigger.MANUAL)

        assertEquals(AppResult.Failure(AppError.BackupFoldersUnreadable), result)
        assertTrue(reported.isEmpty())
    }

    @Test
    fun `canceling while files are still being queued stops the rest`() = runBlocking {
        val total = createManyFiles()
        val repository = backupsInterruptedAt(total) { cancelBackup(it) }

        val result = repository.startBackup(BackupTrigger.MANUAL)

        assertEquals(AppResult.Success(emptyList<String>()), result)
        assertTrue(database.backupDao().activeSessions().isEmpty())
        assertTrue(database.transferDao().nextQueued(total).isEmpty())
        assertEquals(0, database.fileDao().fileCount(TEST_CHAT))
        assertTrue(database.folderDao().allFolders(TEST_CHAT).isEmpty())
    }

    @Test
    fun `pausing while files are still being queued pauses the rest`() = runBlocking {
        val total = createManyFiles()
        val repository = backupsInterruptedAt(total) { pauseBackup(it) }

        val sessionId = (repository.startBackup(BackupTrigger.MANUAL) as AppResult.Success).value.single()

        assertEquals(BackupSessionStatus.PAUSED, database.backupDao().sessionById(sessionId)!!.status)
        assertEquals(List(total) { TransferState.PAUSED }, statesOf(sessionId))
    }

    private fun createManyFiles(): Int {
        val images = File(media, "Images").apply { mkdirs() }
        repeat(MORE_THAN_ONE_BATCH) { File(images, "$it.jpg").writeText("$it") }

        return MORE_THAN_ONE_BATCH
    }

    private fun backupsInterruptedAt(
        fileNumber: Int,
        action: suspend BackupRepositoryImpl.(String) -> Unit
    ): BackupRepositoryImpl {
        lateinit var repository: BackupRepositoryImpl
        var registered = 0

        repository = backups(
            exclude = null,
            onRegister = {
                if (++registered == fileNumber) {
                    val sessionId = runBlocking { database.backupDao().activeSessions().single().id }

                    CoroutineScope(Dispatchers.IO).launch(start = CoroutineStart.UNDISPATCHED) {
                        repository.action(sessionId)
                    }
                }
            }
        )

        return repository
    }

    private fun bothDrives() =
        backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to File(root, "DCIM/Camera")))

    private suspend fun startOnBothDrives(): Map<Long?, BackupSessionEntity> {
        val photos = File(root, "DCIM/Camera").apply { mkdirs() }
        File(photos, "p.jpg").writeText("p")
        File(photos, "q.jpg").writeText("q")
        File(media, "a.jpg").writeText("a")

        bothDrives().startBackup(BackupTrigger.MANUAL)

        return database.backupDao().activeSessions().associateBy { it.chatId }
    }

    private suspend fun statesOf(sessionId: String): List<TransferState> =
        database.transferDao().bySession(sessionId).map { it.state }

    @Test
    fun `a drive's exclusions do not apply to another drive's folders`() = runBlocking {
        val photos = File(root, "DCIM/Camera").apply { mkdirs() }
        val photo = File(photos, "p.jpg").apply { writeText("p") }

        backups(exclude = photos.absolutePath, otherFolders = mapOf(OTHER_CHAT to photos))
            .startBackup(BackupTrigger.MANUAL)

        assertNotNull(database.fileDao().byLocalPath(photo.absolutePath, OTHER_CHAT))
    }

    @Test
    fun `adding an exclusion cancels the queued backups it matches`() = runBlocking {
        val private = File(media, "Private").apply { mkdirs() }
        File(private, "b.jpg").writeText("b")
        File(media, "a.jpg").writeText("a")
        val sessionId = (backups(exclude = null).startBackup(BackupTrigger.MANUAL) as AppResult.Success)
            .value.single()

        ExclusionRepositoryImpl(
            database.exclusionDao(),
            ActiveChannel(harness.settings),
            transfers(),
            EvaluateExclusionsUseCase()
        ).add(ExclusionType.FOLDER_PATH, private.absolutePath)

        val states = database.transferDao().bySession(sessionId).associate { it.displayName to it.state }
        assertEquals(TransferState.CANCELLED, states["b.jpg"])
        assertEquals(TransferState.QUEUED, states["a.jpg"])
    }

    @Test
    fun `a queued backup whose file was deleted is removed with its transfer`() = runBlocking {
        val gone = File(media, "gone.jpg").apply { writeText("g") }
        File(media, "kept.jpg").writeText("k")
        val sessionId = (backups(exclude = null).startBackup(BackupTrigger.MANUAL) as AppResult.Success)
            .value.single()
        val goneId = database.fileDao().byLocalPath(gone.absolutePath, TEST_CHAT)!!.id
        gone.delete()

        val result = (transfers().enqueuePendingUploads() as AppResult.Success).value

        assertEquals(1, result.removed)
        assertNull(database.fileDao().byId(goneId))

        val names = database.transferDao().bySession(sessionId).map { it.displayName }
        assertEquals(listOf("kept.jpg"), names)
    }

    @Test
    fun `a pending file on a disconnected drive is reported and kept`() = runBlocking {
        val photo = File(media, "p.jpg").apply { writeText("p") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val fileId = localOnly(photo)
        database.fileDao().setLocalPath(fileId, DISCONNECTED)

        val result = (transfers().enqueuePendingUploads() as AppResult.Success).value

        assertEquals(PendingUploads(queued = 0, unavailable = 1), result)
        assertNotNull(database.fileDao().byId(fileId))
        assertEquals(1, transfers().unavailablePendingCount(TEST_CHAT))

        database.fileDao().setLocalPath(fileId, photo.absolutePath)
        assertEquals(0, transfers().unavailablePendingCount(TEST_CHAT))
    }

    @Test
    fun `an unsent file whose folder was deleted is removed`() = runBlocking {
        val folder = File(media, "Trip").apply { mkdirs() }
        val photo = File(folder, "p.jpg").apply { writeText("p") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val fileId = localOnly(photo)
        folder.deleteRecursively()

        assertEquals(1, transfers().removeMissingFiles(TEST_CHAT))
        assertNull(database.fileDao().byId(fileId))
    }

    @Test
    fun `only unsent files with no copy left are removed`() = runBlocking {
        val lost = File(media, "lost.jpg").apply { writeText("lost") }
        val kept = File(media, "kept.jpg").apply { writeText("kept") }
        val offline = File(media, "o.jpg").apply { writeText("offline") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        val files = database.fileDao()
        val lostId = localOnly(lost)
        val keptId = localOnly(kept)
        val offlineId = localOnly(offline)
        files.setLocalPath(lostId, null)
        files.setLocalPath(offlineId, DISCONNECTED)

        val lostRow = files.byId(lostId)!!
        files.upsert(lostRow.copy(id = "sent", messageId = 40, remoteFileId = "remote"))
        files.upsert(lostRow.copy(id = "part", chatId = null, backupState = BackupState.BACKED_UP))
        files.upsert(lostRow.copy(id = "other", chatId = TEST_CHAT + 1))
        files.upsert(lostRow.copy(id = "trashed", trashedAt = 1))

        assertEquals(1, transfers().removeMissingFiles(TEST_CHAT))
        assertNull(files.byId(lostId))

        listOf(keptId, offlineId, "sent", "part", "other", "trashed").forEach { id ->
            assertNotNull(id, files.byId(id))
        }

        assertEquals(0, transfers().removeMissingFiles(TEST_CHAT))
        assertEquals(0, transfers().removeMissingFiles(null))
    }

    @Test
    fun `backing up pending files also drops the ones with no copy left`() = runBlocking {
        val lost = File(media, "lost.jpg").apply { writeText("lost") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        database.fileDao().setLocalPath(localOnly(lost), null)

        val result = (transfers().enqueuePendingUploads() as AppResult.Success).value

        assertEquals(PendingUploads(queued = 0, removed = 1), result)
    }

    @Test
    fun `a pending file saved with no size is measured again and queued`() = runBlocking {
        val photo = File(media, "s.jpg").apply { writeText("size") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val fileId = localOnly(photo)
        database.fileDao().setSize(fileId, 0)

        val result = (transfers().enqueuePendingUploads() as AppResult.Success).value

        assertEquals(PendingUploads(queued = 1), result)
        assertEquals(photo.length(), database.fileDao().byId(fileId)!!.sizeBytes)
    }

    @Test
    fun `a pending file that became empty is removed from the list and kept on disk`() = runBlocking {
        val photo = File(media, "e.jpg").apply { writeText("e") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val fileId = localOnly(photo)
        photo.writeText("")

        val result = (transfers().enqueuePendingUploads() as AppResult.Success).value

        assertEquals(PendingUploads(queued = 0, removed = 1), result)
        assertNull(database.fileDao().byId(fileId))
        assertTrue(photo.exists())
    }

    @Test
    fun `a paused drive is skipped and keeps its folders`() = runBlocking {
        val photos = File(root, "DCIM/Camera").apply { mkdirs() }
        val photo = File(photos, "p.jpg").apply { writeText("p") }

        backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to photos), pausedChat = OTHER_CHAT)
            .startBackup(BackupTrigger.MANUAL)

        assertNull(database.fileDao().byLocalPath(photo.absolutePath, OTHER_CHAT))
    }

    @Test
    fun `queueing files that are already queued still wakes the queue`() = runBlocking {
        File(media, "a.jpg").writeText("a")
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val fileId = database.fileDao().byLocalPath(File(media, "a.jpg").absolutePath, TEST_CHAT)!!.id
        val before = kicks

        transfers().enqueueBackupBatch(listOf(fileId), "later")

        assertEquals(before + 1, kicks)
    }

    @Test
    fun `a backed up photo is dated by when it was taken, not when the file was written`() =
        runBlocking {
            val photo = File(media, "old.jpg").apply { writeText("a") }
            val taken = 1_683_000_000_000L

            backups(exclude = null, capturedAt = taken).startBackup(BackupTrigger.MANUAL)

            val entity = database.fileDao().byLocalPath(photo.absolutePath, TEST_CHAT)!!
            assertEquals(taken, entity.createdAt)
            assertEquals(photo.lastModified(), entity.modifiedAt)
        }

    @Test
    fun `a different file at a backed up path keeps the old backup and gets a numbered name`() =
        runBlocking {
            val path = File(media, "doc.pdf").apply { writeText("first") }
            backups(exclude = null).startBackup(BackupTrigger.MANUAL)
            val old = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
            markBackedUp(old.id, path)

            path.delete()
            path.writeText("a different document")
            backups(exclude = null).startBackup(BackupTrigger.MANUAL)

            val kept = database.fileDao().byId(old.id)!!
            assertEquals(10L, kept.messageId)
            assertEquals("doc.pdf", kept.name)
            assertNull(kept.localPath)

            val added = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
            assertNotEquals(old.id, added.id)
            assertEquals("doc (1).pdf", added.name)
            assertNull(added.messageId)
        }

    @Test
    fun `a changed file in a replacing folder sends the old backup to trash and keeps its name`() =
        runBlocking {
            val path = File(media, "doc.pdf").apply { writeText("first") }
            backups(exclude = null, replacing = true).startBackup(BackupTrigger.MANUAL)
            val old = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
            markBackedUp(old.id, path)

            path.delete()
            path.writeText("a different document")
            backups(exclude = null, replacing = true).startBackup(BackupTrigger.MANUAL)

            val trashed = database.fileDao().byId(old.id)!!
            assertNotNull(trashed.trashedAt)
            assertNull(trashed.localPath)

            val added = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
            assertNotEquals(old.id, added.id)
            assertEquals("doc.pdf", added.name)
            assertTrue(path.exists())
        }

    @Test
    fun `an unchanged backed up file is not uploaded again`() = runBlocking {
        val path = File(media, "doc.pdf").apply { writeText("first") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val old = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
        markBackedUp(old.id, path)

        assertEquals(
            AppResult.Success(emptyList<String>()),
            backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        )
        assertEquals(old.id, database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!.id)
    }

    @Test
    fun `a touched file whose record lacks a hash is not uploaded again`() = runBlocking {
        val path = File(media, "big.mkv").apply { writeText("same bytes") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val old = database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT)!!
        markBackedUp(old.id, path)

        database.fileDao().setContentHash(old.id, Hashing.sha256(path)!!)
        val record = database.backupDao().recordByPath(path.absolutePath, TEST_CHAT)!!
        database.backupDao().upsertRecord(record.copy(contentHash = null))
        path.setLastModified(path.lastModified() + 60_000)

        assertEquals(
            AppResult.Success(emptyList<String>()),
            backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        )

        val refreshed = database.backupDao().recordByPath(path.absolutePath, TEST_CHAT)!!
        assertEquals(path.lastModified(), refreshed.modifiedAt)
        assertNotNull(refreshed.contentHash)
    }

    @Test
    fun `an upload with the same name and content in the matching folder is linked`() = runBlocking {
        val first = File(media, "first.jpg").apply { writeText("first") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val firstFile = database.fileDao().byLocalPath(first.absolutePath, TEST_CHAT)!!
        markBackedUp(firstFile.id, first)

        val folderId = firstFile.folderId
        val path = File(media, "photo.jpg").apply { writeText("pixels") }
        database.fileDao().upsert(remoteCopy(path, name = "photo.jpg", folderId = folderId))

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertEquals(path.absolutePath, database.fileDao().byId("remote")!!.localPath)
    }

    @Test
    fun `an upload with the same content under another name is not linked`() = runBlocking {
        val first = File(media, "first.jpg").apply { writeText("first") }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)
        val firstFile = database.fileDao().byLocalPath(first.absolutePath, TEST_CHAT)!!
        markBackedUp(firstFile.id, first)

        val folderId = firstFile.folderId
        val path = File(media, "photo.jpg").apply { writeText("pixels") }
        database.fileDao().upsert(remoteCopy(path, name = "photo (1).jpg", folderId = folderId))

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertNull(database.fileDao().byId("remote")!!.localPath)
        assertNotNull(database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT))
    }

    @Test
    fun `an upload with the same name and content in another folder is not linked`() = runBlocking {
        val path = File(media, "photo.jpg").apply { writeText("pixels") }
        database.fileDao().upsert(remoteCopy(path, name = "photo.jpg", folderId = null))

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertNull(database.fileDao().byId("remote")!!.localPath)
        assertNotNull(database.fileDao().byLocalPath(path.absolutePath, TEST_CHAT))
    }

    @Test
    fun `files saved by TeleDrive downloads are not backed up`() = runBlocking {
        val kept = File(media, "a.jpg").apply { writeText("a") }
        val downloaded = File(downloads, "Docs/b.pdf").apply { parentFile.mkdirs(); writeText("b") }
        File(downloads, "c.pdf").writeText("c")

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertNotNull(database.fileDao().byLocalPath(kept.absolutePath, TEST_CHAT))
        assertNull(database.fileDao().byLocalPath(downloaded.absolutePath, TEST_CHAT))
        assertNull(database.fileDao().byLocalPath(File(downloads, "c.pdf").absolutePath, TEST_CHAT))
        assertTrue(database.folderDao().allFolders(TEST_CHAT).none { it.name == "TeleDrive" || it.name == "Docs" })
    }

    @Test
    fun `a backup folder inside the TeleDrive downloads is skipped`() = runBlocking {
        val music = File(downloads, "Music").apply { mkdirs() }
        val song = File(music, "s.mp3").apply { writeText("s") }
        File(media, "a.jpg").writeText("a")

        backups(exclude = null, otherFolders = mapOf(OTHER_CHAT to music)).startBackup(BackupTrigger.MANUAL)

        assertNull(database.fileDao().byLocalPath(song.absolutePath, OTHER_CHAT))
        assertNotNull(database.fileDao().byLocalPath(File(media, "a.jpg").absolutePath, TEST_CHAT))
    }

    @Test
    fun `a folder that only shares the TeleDrive downloads prefix is backed up`() = runBlocking {
        val similar = File(media, "TeleDriveOld/a.jpg").apply { parentFile.mkdirs(); writeText("a") }

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        assertNotNull(database.fileDao().byLocalPath(similar.absolutePath, TEST_CHAT))
    }

    private fun remoteCopy(source: File, name: String, folderId: String?) = FileEntity(
        id = "remote",
        folderId = folderId,
        name = name,
        sizeBytes = source.length(),
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = Hashing.sha256(source),
        chatId = TEST_CHAT,
        messageId = 7,
        remoteFileId = "r7",
        remoteUniqueId = "u7",
        backupState = BackupState.BACKED_UP,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private suspend fun markBackedUp(fileId: String, source: File) {
        database.backupDao().activeSessions().forEach {
            database.backupDao().setSessionStatus(it.id, BackupSessionStatus.COMPLETED, 1)
        }

        database.fileDao().setRemoteMapping(
            id = fileId,
            chatId = TEST_CHAT,
            messageId = 10,
            remoteFileId = "r10",
            remoteUniqueId = "u10",
            state = BackupState.BACKED_UP,
            encrypted = false,
            iconFileId = null
        )

        database.backupDao().upsertRecord(
            BackupRecordEntity(
                id = "record",
                sourcePath = source.absolutePath,
                fileId = fileId,
                sizeBytes = source.length(),
                modifiedAt = source.lastModified(),
                contentHash = Hashing.sha256(source),
                backedUpAt = 1,
                chatId = TEST_CHAT
            )
        )
    }

    private suspend fun localOnly(file: File): String {
        val id = database.fileDao().byLocalPath(file.absolutePath, TEST_CHAT)!!.id
        database.transferDao().deleteForFiles(listOf(id))
        database.fileDao().setBackupState(id, BackupState.FAILED)

        return id
    }

    private fun transfers() = TransferRepositoryImpl(
        transferDao = database.transferDao(),
        fileDao = database.fileDao(),
        telegramClient = object : TelegramClient by unused() {
            override suspend fun getLimits() = TelegramLimits.REGULAR
        },
        transferScheduler = object : TransferScheduler {
            override fun kick(allowMetered: Boolean) {
                kicks++
            }

            override fun rekick(allowMetered: Boolean) = kick(allowMetered)
        },
        settingsRepository = harness.settings,
        validateUpload = ValidateUploadUseCase(),
        driveKeys = harness.driveKeys,
        storageInspector = StorageInspector(paths),
        backupSessionTracker = CountingBackupSessionTracker(
            database.transferDao(),
            database.backupDao()
        ),
        missingSourceCleaner = MissingSourceCleaner(
            fileDao = database.fileDao(),
            transferDao = database.transferDao(),
            backupDao = database.backupDao(),
            partUploader = PartUploader(
                storagePaths = unused(),
                telegramClient = unused(),
                filePartDao = database.filePartDao(),
                manifestCodec = ManifestCodec(StreamCrypto(), testDriveKeys()),
                streamCrypto = StreamCrypto(),
                driveKeys = testDriveKeys(),
                thumbnailStore = unused(),
                dispatchers = unused(),
                pendingDeleteDao = database.pendingDeleteDao(),
                publishScheduler = unused()
            ),
            thumbnailDao = database.thumbnailDao(),
            secureFileDeleter = SecureFileDeleter(),
            backupSessionTracker = CountingBackupSessionTracker(
                database.transferDao(),
                database.backupDao()
            ),
            storagePaths = paths
        )
    )

    private val paths = object : AppStoragePaths by unused() {
        override val filesDir: File = root
        override val externalStorageRoot: File = root
    }

    private fun backups(
        exclude: String?,
        capturedAt: Long? = null,
        replacing: Boolean = false,
        otherFolders: Map<Long, File> = emptyMap(),
        pausedChat: Long? = null,
        onRegister: () -> Unit = {}
    ) = BackupRepositoryImpl(
        backupDao = database.backupDao(),
        fileDao = database.fileDao(),
        transferDao = database.transferDao(),
        transferRepository = transfers(),
        backupSessionTracker = CountingBackupSessionTracker(
            database.transferDao(),
            database.backupDao()
        ),
        exclusionRepository = object : ExclusionRepository by unused() {
            override suspend fun getEnabled(chatId: Long) = listOfNotNull(
                exclude?.takeIf { chatId == TEST_CHAT }
                    ?.let { Exclusion("x", ExclusionType.FOLDER_PATH, it, true, 1) }
            )
        },
        settingsRepository = harness.settings,
        decideBackupAction = DecideBackupActionUseCase(EvaluateExclusionsUseCase()),
        mediaMetadataExtractor = object : MediaMetadataExtractor {
            override fun extract(file: File, mimeType: String): MediaInfo {
                onRegister()
                return MediaInfo(null, null, null, capturedAt)
            }
        },
        folderPathResolver = harness.folderPaths,
        fileRepository = object : FileRepository by unused() {
            override suspend fun reviveTrashedCopy(
                localPath: String,
                folderId: suspend () -> String?
            ) = null
        },
        trashRepository = object : TrashRepository by unused() {
            override suspend fun moveFilesToTrash(ids: List<String>): AppResult<Unit> {
                database.fileDao().moveToTrash(ids, System.currentTimeMillis())
                return AppResult.Success(Unit)
            }
        },
        channelRepository = object : ChannelRepository by unused() {
            override fun observeChannels() = flowOf(
                (listOf(channel(TEST_CHAT, media, replacing)) +
                        otherFolders.map { (chatId, folder) -> channel(chatId, folder, false) })
                    .map { it.copy(backupPaused = it.chatId == pausedChat) }
            )
        },
        storagePaths = paths,
        dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        },
        emptyBackupFolders = EmptyBackupFolders(
            database.folderDao(),
            database.fileDao(),
            database.folderTombstoneDao(),
            harness.scheduler
        ),
        downloadWriter = object : DownloadWriter by unused() {
            override fun downloadRoot() = downloads
        },
        issueNotifier = object : BackupIssueNotifier {
            override suspend fun foldersUnreadable(chatId: Long) {
                reported += chatId
            }

            override fun foldersReadable(chatId: Long) {
                reported -= chatId
            }
        }
    )

    private fun channel(chatId: Long, folder: File, replacing: Boolean) = DriveChannel(
        chatId = chatId,
        title = "Drive $chatId",
        fileCount = 0,
        remoteFileCount = 0,
        storedBytes = 0,
        backupFolders = setOf(folder.absolutePath),
        replacingBackupFolders = if (replacing) setOf(folder.absolutePath) else emptySet(),
        photoPath = null,
        isActive = chatId == TEST_CHAT,
        isIndexed = true,
        lastOpenedAt = 0
    )

    private companion object {
        const val OTHER_CHAT = 88L
        const val MORE_THAN_ONE_BATCH = 501
        const val DISCONNECTED = "/no-such-mount/USB/p.jpg"
    }
}
