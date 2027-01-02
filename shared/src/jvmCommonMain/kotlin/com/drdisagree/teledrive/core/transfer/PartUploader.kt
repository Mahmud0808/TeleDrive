package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.HashAccumulator
import com.drdisagree.teledrive.core.files.SafePaths
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.PendingDeleteDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.local.entity.PendingDeleteEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import java.io.File
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

/**
 * Each part is sent and deleted before the next is built, so encryption never needs room for a
 * second copy, and recorded parts are skipped, so an interrupted upload resumes.
 */
class PartUploader(
    private val storagePaths: AppStoragePaths,
    private val telegramClient: TelegramClient,
    private val filePartDao: FilePartDao,
    private val manifestCodec: ManifestCodec,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys,
    private val thumbnailStore: ThumbnailStore,
    private val dispatchers: DispatcherProvider,
    private val pendingDeleteDao: PendingDeleteDao,
    private val publishScheduler: PublishScheduler
) {

    private val uploading = ConcurrentHashMap.newKeySet<String>()

    fun upload(
        entity: FileEntity,
        source: File,
        chatId: Long,
        manifest: RemoteFileManifest,
        encrypt: Boolean,
        thumbnailPath: String? = null
    ): Flow<PartUploadEvent> = flow {
        val totalSize = source.length()
        val partCount = FileParts.countFor(totalSize)
        val recorded = filePartDao.partsOf(entity.id).filter { it.messageId != null }
        val sourceChanged = entity.messageId == null && recorded.any { part ->
            part.plainOffset != FileParts.offsetOf(part.partIndex) ||
                    part.plainSize != FileParts.sizeOf(part.partIndex, totalSize) ||
                    part.uploadedAt < source.lastModified()
        }
        if (sourceChanged) discardParts(entity.id)
        val done = recorded.takeUnless { sourceChanged }.orEmpty()
            .associateBy { it.partIndex }
            .toMutableMap()

        var uploadedBefore = done.values.sumOf { it.plainSize }
        emit(PartUploadEvent.Progress(uploadedBefore))

        var hasher = if (done.isEmpty()) HashAccumulator() else null

        for (index in 0 until partCount) {
            if (done.containsKey(index)) continue

            val plainOffset = FileParts.offsetOf(index)
            val plainSize = FileParts.sizeOf(index, totalSize)
            val scratch = SafePaths.child(scratchDir(), "${entity.id}.${index}$PART_EXT")
            val sidecar = SafePaths.child(scratchDir(), "${entity.id}.${index}$SIDECAR_EXT")
            var keepScratchForRetry = false

            try {
                val rehashed = hasher?.copy()
                val reuse = !encrypt && withContext(dispatchers.io) {
                    canReuseScratch(source, plainOffset, plainSize, scratch, sidecar, rehashed)
                }

                if (reuse) {
                    hasher = rehashed
                } else {
                    if (encrypt) emit(PartUploadEvent.Sealing(index))
                    withContext(dispatchers.io) {
                        writePart(source, plainOffset, plainSize, scratch, sidecar, encrypt, chatId, hasher)
                    }
                    if (encrypt) emit(PartUploadEvent.PartDone(index, partCount))
                }

                val partManifest = manifest.copy(
                    version = RemoteFileManifest.PART_VERSION,
                    partCount = partCount,
                    partIndex = index,
                    partOffset = plainOffset,
                    partSize = plainSize
                )
                val partName = if (encrypt) {
                    FileParts.nameFor(entity.id, index)
                } else {
                    FileParts.nameFor(entity.name, index)
                }

                var stored: FilePartEntity? = null
                val alreadySent = uploadedBefore
                telegramClient.uploadDocument(
                    chatId = chatId,
                    localPath = scratch.absolutePath,
                    fileName = partName,
                    mimeType = if (encrypt) OCTET_STREAM else entity.mimeType,
                    caption = manifestCodec.encode(partManifest, encrypt, chatId),
                    thumbnailPath = if (index == 0) thumbnailPath else null
                ).collect { event ->
                    when (event) {
                        is TelegramUploadEvent.Started -> Unit
                        is TelegramUploadEvent.Progress -> {
                            val within = event.transferredBytes
                                .coerceAtMost(plainSize)
                            emit(PartUploadEvent.Progress(alreadySent + within))
                        }

                        is TelegramUploadEvent.Completed -> {
                            val document = event.document
                            stored = FilePartEntity(
                                fileId = entity.id,
                                partIndex = index,
                                chatId = document.chatId,
                                messageId = document.messageId,
                                remoteFileId = document.remoteFileId,
                                remoteUniqueId = document.uniqueFileId,
                                plainOffset = plainOffset,
                                plainSize = plainSize,
                                storedSize = scratch.length(),
                                uploadedAt = System.currentTimeMillis()
                            )
                        }
                    }
                }

                val part = stored ?: error("Part ${index + 1} did not finish")
                filePartDao.upsert(part)
                done[index] = part
                uploadedBefore += plainSize
                emit(PartUploadEvent.Progress(uploadedBefore))
                emit(PartUploadEvent.PartDone(index, partCount))
            } catch (e: TelegramException) {
                if (e.isRateLimit && !encrypt) {
                    keepScratchForRetry = true
                }
                throw e
            } finally {
                if (!keepScratchForRetry) {
                    withContext(NonCancellable + dispatchers.io) {
                        scratch.delete()
                        sidecar.delete()
                    }
                }
            }
        }

        emit(PartUploadEvent.Completed(done.values.sortedBy { it.partIndex }, hasher?.result()))
    }
        .onStart { uploading += entity.id }
        .onCompletion { uploading -= entity.id }

    suspend fun discardParts(fileId: String) {
        deleteScratchParts(fileId)
        val sent = filePartDao.partsOf(fileId).mapNotNull { part ->
            val chatId = part.chatId ?: return@mapNotNull null
            val messageId = part.messageId ?: return@mapNotNull null
            PendingDeleteEntity(chatId, messageId, PendingDeleteEntity.NO_FILE)
        }

        if (sent.isNotEmpty()) pendingDeleteDao.upsertAll(sent)
        filePartDao.deleteFor(listOf(fileId))

        for ((chatId, group) in sent.groupBy { it.chatId }) {
            val messageIds = group.map { it.messageId }
            try {
                telegramClient.deleteMessages(chatId, messageIds)
                pendingDeleteDao.clear(chatId, messageIds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SafeLog.w(TAG, "Deleting ${messageIds.size} orphan parts later", e)
                publishScheduler.kick()
            }
        }
    }

    suspend fun deleteScratchParts(fileId: String) = withContext(NonCancellable + dispatchers.io) {
        val prefix = "$fileId."
        scratchDir().listFiles()
            ?.filter { file ->
                file.name.startsWith(prefix) &&
                    (file.name.endsWith(PART_EXT) || file.name.endsWith(SIDECAR_EXT))
            }
            ?.forEach { it.delete() }
    }

    suspend fun idleScratchFileIds(): Set<String> = withContext(dispatchers.io) {
        scratchDir().list().orEmpty()
            .map { name -> name.removeSuffix(SIDECAR_EXT).removeSuffix(PART_EXT).substringBeforeLast('.') }
            .filterNot { it in uploading }
            .toSet()
    }

    private fun canReuseScratch(
        source: File,
        plainOffset: Long,
        plainSize: Long,
        scratch: File,
        sidecar: File,
        hasher: HashAccumulator?
    ): Boolean {
        if (!scratch.isFile || scratch.length() != plainSize || !sidecar.isFile) return false
        val expectedPrefix = "$plainOffset:$plainSize:"
        val text = sidecar.readText().trim()
        return text.startsWith(expectedPrefix) &&
            digestRange(source, plainOffset, plainSize, hasher) == text.removePrefix(expectedPrefix)
    }

    private fun digestRange(
        source: File,
        plainOffset: Long,
        plainSize: Long,
        hasher: HashAccumulator?
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        source.readRange(plainOffset, plainSize) { ranged ->
            val hashed = hasher?.wrap(ranged) ?: ranged
            val buffer = ByteArray(DIGEST_BUFFER_BYTES)
            while (true) {
                val read = hashed.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun writePart(
        source: File,
        plainOffset: Long,
        plainSize: Long,
        target: File,
        sidecar: File,
        encrypt: Boolean,
        chatId: Long,
        hasher: HashAccumulator?
    ) {
        target.parentFile?.mkdirs()
        sidecar.delete()
        val partDigest = if (encrypt) null else MessageDigest.getInstance("SHA-256")
        source.readRange(plainOffset, plainSize) { ranged ->
            val digested = partDigest?.let { DigestInputStream(ranged, it) } ?: ranged
            val hashed = hasher?.wrap(digested) ?: digested
            target.outputStream().buffered().use { output ->
                if (encrypt) {
                    val key = driveKeys.forEncryption(chatId)
                    streamCrypto.encryptStream(key, hashed, output)
                } else {
                    hashed.copyTo(output)
                }
            }
        }
        partDigest?.let { digest ->
            val hex = digest.digest().joinToString("") { "%02x".format(it) }
            sidecar.writeText("$plainOffset:$plainSize:$hex")
        }
    }

    private fun scratchDir(): File = File(storagePaths.cacheDir, SCRATCH_DIR).apply { mkdirs() }

    private companion object {
        const val TAG = "PartUploader"
        const val SCRATCH_DIR = "parts"
        const val PART_EXT = ".part"
        const val SIDECAR_EXT = ".part.sha256"
        const val DIGEST_BUFFER_BYTES = 64 * 1024
        const val OCTET_STREAM = "application/octet-stream"
    }
}
