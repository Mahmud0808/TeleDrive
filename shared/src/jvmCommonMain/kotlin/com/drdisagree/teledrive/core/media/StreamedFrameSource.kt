package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.domain.model.AutoDownload
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class StreamedFrameSource(
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys,
    private val filePartDao: FilePartDao,
    private val networkMonitor: NetworkMonitor,
    private val settingsRepository: SettingsRepository
) {

    private val semaphore = Semaphore(1)
    private val failures = ConcurrentHashMap.newKeySet<String>()

    suspend fun <T : Any> grab(entity: FileEntity, frameOf: suspend (MediaByteSource) -> T?): T? {
        if (entity.id in failures || !allowed(entity)) return null
        val parts = partsOf(entity) ?: return null
        val key = if (entity.isEncrypted) {
            driveKeys.get(entity.chatId) ?: return null
        } else {
            null
        }

        return semaphore.withPermit {
            withContext(NonCancellable) { grabFrom(entity, parts, key, frameOf) }
        }
    }

    private suspend fun <T : Any> grabFrom(
        entity: FileEntity,
        parts: List<MediaPart>,
        key: ByteArray?,
        frameOf: suspend (MediaByteSource) -> T?
    ): T? {
        val first = runCatching { telegramClient.resolveFile(parts.first().remoteFileId) }.getOrNull()
            ?: return null
        if (first.isDownloadingActive || telegramClient.isFileClaimed(first.fileId)) return null

        val claimsBefore = telegramClient.fileClaimCount(first.fileId)
        val interfered = {
            telegramClient.isFileClaimed(first.fileId) ||
                    telegramClient.fileClaimCount(first.fileId) != claimsBefore
        }

        val startedAt = System.currentTimeMillis()
        val source = PartedMediaByteSource(
            telegramClient,
            streamCrypto,
            parts,
            entity.isEncrypted,
            key,
            byteBudget = budgetFor(entity),
            interfered = interfered
        )

        val frame = try {
            runCatching { frameOf(source) }.getOrNull()
        } finally {
            source.close()
            if (!interfered()) {
                source.freshRemoteFileIds.forEach { remoteFileId ->
                    runCatching { telegramClient.deleteLocalCopy(remoteFileId) }
                }
            }
        }

        SafeLog.d(
            TAG,
            "Stream frame ${entity.id}: ${if (frame != null) "ok" else "failed"}, " +
                    "${source.requestedBytes / 1024} KiB requested of ${entity.sizeBytes / 1024} KiB " +
                    "in ${System.currentTimeMillis() - startedAt} ms"
        )

        if (frame == null && !interfered()) failures += entity.id
        return frame
    }

    private suspend fun allowed(entity: FileEntity): Boolean {
        val network = networkMonitor.currentStatus()
        return when {
            MimeTypes.isVideo(entity.mimeType) -> network == NetworkStatus.UNMETERED
            MimeTypes.isImage(entity.mimeType) -> entity.sizeBytes > 0 &&
                    AutoDownload.allows(settingsRepository.preferences.first(), entity.sizeBytes, network)

            else -> false
        }
    }

    private fun budgetFor(entity: FileEntity): Long =
        if (MimeTypes.isImage(entity.mimeType)) entity.sizeBytes + IMAGE_OVERHEAD else BYTE_BUDGET

    private suspend fun partsOf(entity: FileEntity): List<MediaPart>? {
        val stored = filePartDao.partsOf(entity.id)
        if (stored.isEmpty()) {
            if (entity.partCount > 0) return null
            val remoteFileId = entity.remoteFileId ?: return null
            return listOf(MediaPart(remoteFileId, 0, entity.sizeBytes))
        }

        val parts = stored.mapNotNull { part ->
            part.remoteFileId?.let { MediaPart(it, part.plainOffset, part.plainSize) }
        }
        return parts.takeIf { it.size == stored.size }
    }

    private companion object {
        const val TAG = "StreamedFrameSource"
        const val BYTE_BUDGET = 16L * 1024 * 1024
        const val IMAGE_OVERHEAD = 2L * 1024 * 1024
    }
}
