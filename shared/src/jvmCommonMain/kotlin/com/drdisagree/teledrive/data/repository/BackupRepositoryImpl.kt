package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.DriveFolderMapper
import com.drdisagree.teledrive.core.files.FileMimeTypes
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.media.CaptureTime
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.transfer.BackupIssueNotifier
import com.drdisagree.teledrive.core.transfer.BackupSessionTracker
import com.drdisagree.teledrive.core.transfer.UploadedCopy
import com.drdisagree.teledrive.data.local.dao.BackupDao
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.BackupRecordEntity
import com.drdisagree.teledrive.data.local.entity.BackupSessionEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.mapper.toDomain
import com.drdisagree.teledrive.domain.model.BackupDecision
import com.drdisagree.teledrive.domain.model.BackupSession
import com.drdisagree.teledrive.domain.model.BackupSessionStatus
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.ExclusionType
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.domain.usecase.DecideBackupActionUseCase
import com.drdisagree.teledrive.domain.usecase.ExclusionCandidate
import com.drdisagree.teledrive.domain.usecase.ExistingBackupRecord
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class BackupRepositoryImpl(
    private val backupDao: BackupDao,
    private val fileDao: FileDao,
    private val transferDao: TransferDao,
    private val transferRepository: TransferRepositoryImpl,
    private val backupSessionTracker: BackupSessionTracker,
    private val exclusionRepository: ExclusionRepository,
    private val settingsRepository: SettingsRepository,
    private val decideBackupAction: DecideBackupActionUseCase,
    private val mediaMetadataExtractor: MediaMetadataExtractor,
    private val folderPathResolver: FolderPathResolver,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val channelRepository: ChannelRepository,
    private val storagePaths: AppStoragePaths,
    private val dispatchers: DispatcherProvider,
    private val emptyBackupFolders: EmptyBackupFolders,
    private val downloadWriter: DownloadWriter,
    private val issueNotifier: BackupIssueNotifier,
    private val uploadedCopy: UploadedCopy
) : BackupRepository {

    private val scanLock = Mutex()
    private val queueLock = Mutex()

    @Volatile
    private var queueingSessionId: String? = null

    override fun observeActiveSessions(): Flow<List<BackupSession>> =
        backupDao.observeActiveSessions().map { sessions -> sessions.map { it.toDomain() } }

    override fun observeLastBackupAt(chatId: Long?): Flow<Long?> = backupDao.observeLastBackupAt(chatId)

    override suspend fun startBackup(trigger: BackupTrigger): AppResult<List<String>> =
        withContext(dispatchers.io) { scanLock.withLock { runBackup(trigger) } }

    private suspend fun runBackup(trigger: BackupTrigger): AppResult<List<String>> {
        val prefs = settingsRepository.preferences.first()
        val selected = channelRepository.observeChannels().first()
            .filter { it.backingUpFolders.isNotEmpty() }

        if (selected.isEmpty()) {
            return AppResult.Failure(
                AppError.UnsupportedOperation(
                    "No backup folders selected. Pick folders in Settings, " +
                            "or upload files from Files."
                )
            )
        }

        val busy = backupDao.activeSessions().mapTo(HashSet()) { it.chatId }
        val channels = selected.filter { it.chatId !in busy }
        if (channels.isEmpty()) return AppResult.Failure(AppError.BackupAlreadyRunning)

        backupDao.deleteOrphanedRecords()
        val exclusionsByChat = channels.associate { it.chatId to exclusionRepository.getEnabled(it.chatId) }
        val maxSizeBytes = prefs.backupMaxFileSizeMb.toLong() * 1024 * 1024

        val candidates = mutableListOf<Pair<File, Long>>()
        val replacingCandidates = mutableSetOf<Pair<File, Long>>()
        val unreadable = mutableSetOf<Long>()
        val downloads = downloadWriter.downloadRoot()?.let(::pathOf)

        for (channel in channels) {
            val skipHidden = exclusionsByChat[channel.chatId].orEmpty()
                .any { it.type == ExclusionType.HIDDEN }

            for (folderPath in channel.backingUpFolders) {
                val root = File(folderPath)
                if (!root.exists() || root.isWithin(downloads)) continue
                if (root.listFiles() == null) {
                    unreadable.add(channel.chatId)
                    SafeLog.w(TAG, "Backup folder cannot be read: $folderPath")
                    continue
                }

                root.walkTopDown()
                    .onEnter { dir ->
                        dir == root || (!dir.isWithin(downloads) && (!skipHidden || !isHiddenName(dir)))
                    }
                    .filter { it.isFile && it.length() > 0 }
                    .forEach { file ->
                        val candidate = file to channel.chatId
                        candidates.add(candidate)
                        if (folderPath in channel.replacingBackupFolders) {
                            replacingCandidates.add(candidate)
                        }
                    }
            }
        }

        if (candidates.isEmpty() && storageUnreadable()) channels.mapTo(unreadable) { it.chatId }
        reportReadability(trigger, channels, unreadable)

        if (candidates.isEmpty() && unreadable.isNotEmpty()) {
            return AppResult.Failure(AppError.BackupFoldersUnreadable)
        }

        val skipped = mutableMapOf<Long, Int>()
        val reasons = mutableMapOf<BackupDecision, Int>()
        val toBackup = mutableListOf<Pair<File, Long>>()
        val replacedVersions = mutableMapOf<Pair<File, Long>, String>()
        for (entry in candidates) {
            val (candidate, chatId) = entry
            if (backupDao.recordByPath(candidate.absolutePath, chatId) == null &&
                (adoptLinkedUpload(candidate, chatId) ||
                        reviveTrashedUpload(candidate, chatId) ||
                        adoptUploadedCopy(candidate, chatId))
            ) {
                skipped[chatId] = (skipped[chatId] ?: 0) + 1
                continue
            }

            val record = backupDao.recordByPath(candidate.absolutePath, chatId)
            val knownHash = record?.contentHash ?: record?.fileId?.let { fileDao.byId(it)?.contentHash }
            var currentHash: String? = null
            val mime = FileMimeTypes.of(candidate)

            val decision = decideBackupAction(
                candidate = ExclusionCandidate(
                    absolutePath = candidate.absolutePath,
                    sizeBytes = candidate.length(),
                    mimeType = mime,
                    isHidden = candidate.name.startsWith('.')
                ),
                modifiedAt = candidate.lastModified(),
                existingRecord = record?.let {
                    ExistingBackupRecord(
                        it.sizeBytes, it.modifiedAt, knownHash
                    )
                },
                exclusions = exclusionsByChat[chatId].orEmpty(),
                maxFileSizeBytes = maxSizeBytes,
                contentHashProvider = { Hashing.sha256(candidate).also { hash -> currentHash = hash } }
            )

            val hashed = currentHash
            if (decision == BackupDecision.SKIP_UNCHANGED && record != null && hashed != null) {
                backupDao.upsertRecord(
                    record.copy(modifiedAt = candidate.lastModified(), contentHash = hashed)
                )
            }

            if (decision == BackupDecision.BACKUP) {
                toBackup.add(entry)
                if (entry in replacingCandidates) {
                    record?.fileId?.let { replacedVersions[entry] = it }
                }
            } else {
                skipped[chatId] = (skipped[chatId] ?: 0) + 1
                reasons[decision] = (reasons[decision] ?: 0) + 1
            }
        }

        if (toBackup.isEmpty()) {
            SafeLog.d(
                TAG,
                "Backup scan: nothing to do, ${skipped.values.sum()} of ${candidates.size} skipped, " +
                        "reasons=$reasons"
            )
            return AppResult.Success(emptyList())
        }

        val sessionIds = toBackup.groupBy { (_, chatId) -> chatId }
            .mapNotNull { (chatId, entries) ->
                startSession(trigger, chatId, entries, skipped[chatId] ?: 0, replacedVersions)
            }

        return AppResult.Success(sessionIds)
    }

    private suspend fun reportReadability(
        trigger: BackupTrigger,
        channels: List<DriveChannel>,
        unreadable: Set<Long>
    ) {
        for (channel in channels) {
            if (channel.chatId !in unreadable) {
                issueNotifier.foldersReadable(channel.chatId)
            } else if (trigger == BackupTrigger.SCHEDULED) {
                issueNotifier.foldersUnreadable(channel.chatId)
            }
        }
    }

    private suspend fun startSession(
        trigger: BackupTrigger,
        chatId: Long,
        entries: List<Pair<File, Long>>,
        skippedFiles: Int,
        replacedVersions: Map<Pair<File, Long>, String>
    ): String? {
        val session = BackupSessionEntity(
            id = UUID.randomUUID().toString(),
            trigger = trigger,
            status = BackupSessionStatus.RUNNING,
            totalFiles = entries.size,
            skippedFiles = skippedFiles,
            totalBytes = entries.sumOf { (source, _) -> source.length() },
            startedAt = System.currentTimeMillis(),
            chatId = chatId
        )

        queueingSessionId = session.id
        backupDao.upsertSession(session)

        for (batch in entries.chunked(ENQUEUE_BATCH)) {
            val fileIds = batch.mapNotNull { entry ->
                val source = entry.first
                if (!source.isFile || source.length() <= 0) return@mapNotNull null

                registerUnlessCancelled(session.id, source, chatId, replacedVersions[entry])
            }

            if (!queueUnlessCancelled(session, fileIds)) return null
        }

        queueingSessionId = null
        backupSessionTracker.refresh(session.id)

        return session.id.takeIf {
            backupDao.sessionById(it)?.status != BackupSessionStatus.CANCELLED
        }
    }

    private suspend fun registerUnlessCancelled(
        sessionId: String,
        source: File,
        chatId: Long,
        replacedVersion: String?
    ): String? = queueLock.withLock {
        if (queueingSessionId != sessionId) return@withLock null

        replacedVersion?.let { trashReplacedVersion(it, source) }
        registerFile(source, backupFolderIdFor(source, chatId), chatId)
    }

    private suspend fun queueUnlessCancelled(
        session: BackupSessionEntity,
        fileIds: List<String>
    ): Boolean = queueLock.withLock {
        if (queueingSessionId != session.id) {
            discardUnqueued(fileIds, session.startedAt)
            return@withLock false
        }

        transferRepository.enqueueBackupBatch(fileIds, session.id)

        if (backupDao.sessionById(session.id)?.status == BackupSessionStatus.PAUSED) {
            pauseTransfers(session.id)
        }

        true
    }

    private suspend fun discardUnqueued(fileIds: List<String>, addedSince: Long) {
        val folderIds = fileDao.byIds(fileIds).mapNotNullTo(HashSet()) { it.folderId }
        fileDao.deleteUnqueued(fileIds, addedSince)
        emptyBackupFolders.remove(folderIds, createdSince = addedSince)
    }

    private suspend fun trashReplacedVersion(fileId: String, source: File) {
        val previous = fileDao.byId(fileId) ?: return
        if (previous.messageId == null || previous.trashedAt != null) return

        if (previous.localPath == source.absolutePath) fileDao.setLocalPath(previous.id, null)
        trashRepository.moveFilesToTrash(listOf(previous.id))
        SafeLog.d(TAG, "Moved the previous version of a changed file to trash")
    }

    /**
     * A file uploaded by hand already has a remote mapping, so adding its folder to backup claims
     * it instead.
     */
    private suspend fun adoptLinkedUpload(candidate: File, chatId: Long?): Boolean {
        val existing = fileDao.byLocalPath(candidate.absolutePath, chatId)
            ?.takeIf { isStored(it, candidate) }
            ?: return false

        if (existing.backupState != BackupState.BACKED_UP) {
            fileDao.setBackupState(existing.id, BackupState.BACKED_UP)
        }

        recordBackedUp(candidate, existing.id, existing.contentHash, chatId)
        SafeLog.d(TAG, "Claimed a manual upload already stored at this path")
        return true
    }

    private suspend fun isStored(existing: FileEntity, candidate: File): Boolean = when {
        !uploadedCopy.isWhole(existing) -> false
        existing.backupState == BackupState.BACKED_UP -> true
        else -> uploadedCopy.matches(existing, candidate)
    }

    /** A file trashed in the app but still on disk is restored instead of uploaded again. */
    private suspend fun reviveTrashedUpload(candidate: File, chatId: Long?): Boolean {
        val revived = fileRepository.reviveTrashedCopy(candidate.absolutePath) {
            backupFolderIdFor(candidate, chatId)
        } ?: return false
        if (!revived.hasRemoteCopy) return false

        recordBackedUp(candidate, revived.id, revived.contentHash, chatId)
        SafeLog.d(TAG, "Restored a trashed file instead of uploading a copy")
        return true
    }

    /**
     * After a reinstall uploaded files have no local path; matching the identical file avoids a
     * second upload.
     */
    private suspend fun adoptUploadedCopy(candidate: File, chatId: Long?): Boolean {
        val relative = candidate.parentFile?.absolutePath?.let(::relativeToStorageRoot).orEmpty()
        val folderId = if (relative.isEmpty()) {
            null
        } else {
            folderPathResolver.resolveExisting(relative, chatId) ?: return false
        }

        val matches = fileDao.unlinkedRemoteMatches(candidate.name, candidate.length(), chatId)
            .filter { it.folderId == folderId }
        if (matches.isEmpty()) return false

        val localHash = Hashing.sha256(candidate)
        val match = matches.firstOrNull { it.contentHash != null && it.contentHash == localHash }
            ?: matches.singleOrNull()?.takeIf { it.contentHash == null }
            ?: return false

        fileDao.setLocalPath(match.id, candidate.absolutePath)
        recordBackedUp(candidate, match.id, localHash, chatId)
        SafeLog.d(TAG, "Linked an existing upload to its local copy")
        return true
    }

    private suspend fun recordBackedUp(
        candidate: File,
        fileId: String,
        contentHash: String?,
        chatId: Long?
    ) {
        backupDao.upsertRecord(
            BackupRecordEntity(
                id = UUID.randomUUID().toString(),
                sourcePath = candidate.absolutePath,
                fileId = fileId,
                sizeBytes = candidate.length(),
                modifiedAt = candidate.lastModified(),
                contentHash = contentHash,
                backedUpAt = System.currentTimeMillis(),
                chatId = chatId
            )
        )
    }

    /** Backed-up files share the drive tree with manual uploads instead of a separate silo. */
    private suspend fun backupFolderIdFor(source: File, chatId: Long?): String? {
        val parent = source.parentFile?.absolutePath ?: return null
        val relative = relativeToStorageRoot(parent)
        return if (relative.isEmpty()) {
            null
        } else {
            folderPathResolver.resolveOrCreate(relative, chatId = chatId)
        }
    }

    private fun relativeToStorageRoot(absolutePath: String): String =
        DriveFolderMapper.relativeFolder(
            absolutePath,
            storagePaths.externalStorageRoot?.absolutePath
        )

    /**
     * Refreshes size, timestamp and hash first, or the backup record is stale and every later scan
     * uploads again.
     */
    private suspend fun registerFile(
        source: File,
        folderId: String?,
        chatId: Long?
    ): String {
        val linked = fileDao.byLocalPath(source.absolutePath, chatId)
        val reusable = linked?.takeIf { it.messageId == null || canResume(it, source) }
        if (linked != null && reusable == null) fileDao.setLocalPath(linked.id, null)

        reusable?.let { existing ->
            val changed = existing.sizeBytes != source.length() ||
                    existing.modifiedAt != source.lastModified()

            if (changed) {
                val media = mediaMetadataExtractor.extract(
                    source, FileMimeTypes.of(source)
                )
                fileDao.upsert(
                    existing.copy(
                        sizeBytes = source.length(),
                        modifiedAt = source.lastModified()
                            .takeIf { it > 0 } ?: existing.modifiedAt,
                        contentHash = null,
                        width = media.width,
                        height = media.height,
                        durationMs = media.durationMs
                    )
                )
            }

            return existing.id
        }

        val mime = FileMimeTypes.of(source)
        val media = mediaMetadataExtractor.extract(source, mime)
        val now = System.currentTimeMillis()
        val entity = FileEntity(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            folderId = folderId,
            name = fileDao.freeNameIn(folderId, source.name),
            sizeBytes = source.length(),
            mimeType = mime,
            category = FileCategory.fromMimeType(mime, source.name),
            localPath = source.absolutePath,
            contentHash = null,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.QUEUED,
            width = media.width,
            height = media.height,
            durationMs = media.durationMs,
            createdAt = media.capturedAt ?: CaptureTime.plausible(source.lastModified()) ?: now,
            modifiedAt = source.lastModified().takeIf { it > 0 } ?: now,
            addedAt = now
        )

        fileDao.upsert(entity)
        return entity.id
    }

    private suspend fun canResume(linked: FileEntity, source: File): Boolean =
        !uploadedCopy.isWhole(linked) &&
                linked.trashedAt == null &&
                linked.sizeBytes == source.length() &&
                linked.modifiedAt == source.lastModified()

    override suspend fun pauseBackup(sessionId: String) = queueLock.withLock {
        pauseTransfers(sessionId)
        backupDao.setSessionStatus(sessionId, BackupSessionStatus.PAUSED, null)
    }

    private suspend fun pauseTransfers(sessionId: String) {
        setTransfers(sessionId, from = TransferState.QUEUED, to = TransferState.PAUSED)
        setTransfers(sessionId, from = TransferState.RUNNING, to = TransferState.PAUSED)
    }

    override suspend fun resumeBackup(sessionId: String) {
        queueLock.withLock {
            setTransfers(sessionId, from = TransferState.PAUSED, to = TransferState.QUEUED)
            backupDao.setSessionStatus(sessionId, BackupSessionStatus.RUNNING, null)
        }

        transferRepository.recoverOrphanedTransfers()
    }

    override suspend fun cancelBackup(sessionId: String) = queueLock.withLock {
        if (queueingSessionId == sessionId) queueingSessionId = null

        for (transfer in transferDao.bySession(sessionId)) {
            if (!transfer.state.isTerminal) {
                cancelTransfer(transfer)
            }
        }

        dropCancelledEntries(backupDao.sessionById(sessionId)?.startedAt)
        backupDao.setSessionStatus(
            sessionId,
            BackupSessionStatus.CANCELLED,
            System.currentTimeMillis()
        )
    }

    override suspend fun syncActiveSessionsWithSelection() {
        val sessions = backupDao.activeSessions()
        if (sessions.isEmpty()) return

        val activeChatId = settingsRepository.preferences.first().storageChatId
        val foldersByChat = channelRepository.observeChannels().first()
            .associate { it.chatId to it.backingUpFolders }

        for (session in sessions) {
            queueLock.withLock { dropUnselected(session, foldersByChat, activeChatId) }
        }
    }

    private suspend fun dropUnselected(
        session: BackupSessionEntity,
        foldersByChat: Map<Long, Set<String>>,
        activeChatId: Long?
    ) {
        var dropped = 0
        for (transfer in transferDao.bySession(session.id)) {
            if (transfer.state.isTerminal) continue
            val entity = transfer.fileId?.let { fileDao.byId(it) } ?: continue
            val sourcePath = entity.localPath ?: continue
            val folders = (entity.chatId ?: activeChatId)?.let { foldersByChat[it] }.orEmpty()
            if (folders.none { isInsideFolder(sourcePath, it) }) {
                cancelTransfer(transfer)
                dropped++
            }
        }

        if (dropped > 0) {
            dropCancelledEntries(session.startedAt)
            backupSessionTracker.refresh(session.id)
        }
    }

    private suspend fun dropCancelledEntries(sessionStartedAt: Long?) {
        val folderIds = fileDao.cancelledBackupFolderIds()
        fileDao.deleteCancelledBackupEntries()
        transferRepository.discardLeftoverParts()
        if (sessionStartedAt != null) emptyBackupFolders.remove(folderIds, createdSince = sessionStartedAt)
    }

    private suspend fun cancelTransfer(transfer: TransferEntity) {
        transferDao.setState(transfer.id, TransferState.CANCELLED, System.currentTimeMillis())
        transfer.fileId?.let { fileDao.setBackupStateIfLocalOnly(it, BackupState.NONE) }
    }

    private fun isInsideFolder(path: String, folder: String): Boolean =
        DriveFolderMapper.isInside(path, folder)

    override suspend fun refreshActiveSessions() {
        backupSessionTracker.refreshActive()
    }

    private suspend fun setTransfers(sessionId: String, from: TransferState, to: TransferState) {
        for (transfer in transferDao.bySession(sessionId)) {
            if (transfer.state == from) {
                transferDao.setState(transfer.id, to, System.currentTimeMillis())
            }
        }
    }

    /**
     * A marker like .nomedia says how a gallery indexes a folder, not whether its contents matter,
     * so only the item itself is hidden.
     */
    private fun isHiddenName(file: File): Boolean = file.name.startsWith('.')

    private fun File.isWithin(directory: String?): Boolean {
        if (directory == null) return false
        val path = pathOf(this)
        return path == directory || path.startsWith(directory + File.separator)
    }

    private fun pathOf(file: File): String = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)

    private fun storageUnreadable(): Boolean {
        val root = storagePaths.externalStorageRoot ?: return false
        return root.exists() && root.listFiles() == null
    }

    companion object {
        private const val TAG = "BackupRepository"
        private const val ENQUEUE_BATCH = 500
    }
}
