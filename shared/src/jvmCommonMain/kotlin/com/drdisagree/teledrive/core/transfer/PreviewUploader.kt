package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ThumbnailDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.repository.FileManifestPublisher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.UUID

class PreviewUploader(
    private val telegramClient: TelegramClient,
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val streamCrypto: StreamCrypto,
    private val thumbnailStore: ThumbnailStore,
    private val storagePaths: AppStoragePaths,
    private val fileDao: FileDao,
    private val thumbnailDao: ThumbnailDao,
    private val thumbnailMemoryCache: ThumbnailMemoryCache,
    private val manifestPublisher: FileManifestPublisher
) {
    private fun stagingDir(): File = storagePaths.cacheDir.resolve("staging").apply { mkdirs() }

    suspend fun prepare(entity: FileEntity, contentChanged: Boolean): String? {
        if (contentChanged) forgetLocalThumbnail(entity.id)
        return try {
            thumbnailStore.uploadThumbnailFile(entity.id)?.absolutePath
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun telegramThumbnail(fileId: String): String? = try {
        thumbnailStore.telegramThumbnailFile(fileId)?.absolutePath
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        null
    }

    suspend fun attach(
        fileId: String,
        chatId: Long,
        encrypt: Boolean,
        thumbnailPath: String?,
        replacedIcon: String?
    ) {
        val entity = fileDao.byId(fileId) ?: return
        val wanted = encrypt || MimeTypes.isApk(entity.mimeType, entity.name)
        var icon = thumbnailPath?.takeIf { wanted }?.let { upload(chatId, encrypt, it) }
        if (icon != null || entity.iconFileId != null) fileDao.setIconFileId(fileId, icon)
        if (icon != null) {
            val published = fileDao.byId(fileId)?.let { manifestPublisher.publish(it) }
            if (published !is AppResult.Success) {
                fileDao.setIconFileId(fileId, null)
                deleteMessage(chatId, icon)
                icon = null
            }
        }
        replacedIcon?.takeIf { it != icon }?.let { release(chatId, it) }
    }

    suspend fun release(chatId: Long, iconFileId: String) {
        if (fileDao.iconReferences(listOf(iconFileId)).isNotEmpty()) return
        deleteMessage(chatId, iconFileId)
    }

    private suspend fun deleteMessage(chatId: Long, iconFileId: String) {
        val messageId = messageIdOf(iconFileId) ?: return
        try {
            telegramClient.deleteMessages(chatId, listOf(messageId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
        }
    }

    private suspend fun forgetLocalThumbnail(fileId: String) {
        thumbnailDao.byFileId(fileId)?.let { File(it.path).delete() }
        thumbnailDao.delete(fileId)
        thumbnailMemoryCache.remove(fileId)
    }

    private suspend fun upload(chatId: Long, encrypt: Boolean, thumbnailPath: String): String? {
        var staging: File? = null
        return try {
            val uploadPath: String
            val fileName: String
            val mimeType: String
            if (encrypt) {
                val key = wrappedKeyRepository.getOrCreate(CryptoKeys.CONTENT)
                val sealed = streamCrypto.encryptBytes(key, File(thumbnailPath).readBytes())
                fileName = "${UUID.randomUUID()}.tde"
                staging = File(stagingDir(), fileName).apply { writeBytes(sealed) }
                uploadPath = staging.absolutePath
                mimeType = "application/octet-stream"
            } else {
                uploadPath = thumbnailPath
                fileName = "${UUID.randomUUID()}.jpg"
                mimeType = "image/jpeg"
            }
            val completed = telegramClient.uploadDocument(
                chatId = chatId,
                localPath = uploadPath,
                fileName = fileName,
                mimeType = mimeType,
                caption = ICON_CAPTION,
                thumbnailPath = null
            ).first { it is TelegramUploadEvent.Completed } as TelegramUploadEvent.Completed
            "${completed.document.remoteFileId}:${completed.document.messageId}"
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        } finally {
            staging?.delete()
        }
    }

    companion object {
        const val ICON_CAPTION = "#teledrive-icon"

        fun messageIdOf(iconFileId: String): Long? =
            iconFileId.substringAfter(":", "").toLongOrNull()
    }
}
