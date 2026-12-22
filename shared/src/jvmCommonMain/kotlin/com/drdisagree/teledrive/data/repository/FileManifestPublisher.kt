package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.remote.telegram.ExtraFields
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest

/** Local rows are the fast path; the caption is the durable copy that survives a wipe. */
class FileManifestPublisher(
    private val telegramClient: TelegramClient,
    private val manifestCodec: ManifestCodec,
    private val folderPathResolver: FolderPathResolver,
    private val filePartDao: FilePartDao,
    private val captionOverrideDao: CaptionOverrideDao
) {

    suspend fun publish(entity: FileEntity): AppResult<Unit> = publish(entity, manifestOf(entity))

    suspend fun publish(entity: FileEntity, manifest: RemoteFileManifest): AppResult<Unit> {
        val chatId = entity.chatId ?: return AppResult.Success(Unit)
        val messageId = entity.messageId ?: return AppResult.Success(Unit)
        return publishCaption(chatId, messageId, manifestCodec.encode(manifest, entity.isEncrypted, chatId))
    }

    suspend fun manifestOf(entity: FileEntity): RemoteFileManifest {
        val fileManifest = RemoteFileManifest(
            fileId = entity.id,
            name = entity.name,
            folderPath = folderPathResolver.pathOf(entity.folderId ?: entity.preTrashFolderId),
            folderId = entity.folderId ?: entity.preTrashFolderId,
            mimeType = entity.mimeType,
            sizeBytes = entity.sizeBytes,
            contentHash = entity.contentHash,
            hidden = entity.isHidden,
            archived = entity.isArchived,
            favorite = entity.isFavorite,
            trashedAt = entity.trashedAt,
            encrypted = entity.isEncrypted,
            createdAt = entity.createdAt,
            modifiedAt = entity.modifiedAt,
            width = entity.width,
            height = entity.height,
            durationMs = entity.durationMs,
            iconFileId = entity.iconFileId,
            extra = ExtraFields.fromText(entity.manifestExtra)
        )

        val partCount = maxOf(filePartDao.countOf(entity.id), entity.partCount)
        return if (partCount > 1) FileParts.asFirstPart(fileManifest, partCount) else fileManifest
    }

    private suspend fun publishCaption(
        chatId: Long,
        messageId: Long,
        caption: String
    ): AppResult<Unit> {
        if (captionOverrideDao.byMessage(chatId, messageId) != null) {
            saveOverride(chatId, messageId, caption)
            return AppResult.Success(Unit)
        }

        return try {
            telegramClient.editCaption(chatId, messageId, caption)
            AppResult.Success(Unit)
        } catch (e: TelegramException) {
            when {
                e.isRateLimit -> AppResult.Failure(AppError.RateLimited(e.retryAfterSeconds ?: 0))
                refusesEdit(e, chatId, messageId) -> {
                    SafeLog.w(TAG, "Telegram refused a caption edit, keeping it in the folder state")
                    saveOverride(chatId, messageId, caption)
                    AppResult.Success(Unit)
                }
                else -> AppResult.Failure(AppError.TelegramError(e.code, e.message))
            }
        }
    }

    private suspend fun saveOverride(chatId: Long, messageId: Long, caption: String) {
        while (true) {
            val existing = captionOverrideDao.byMessage(chatId, messageId)
            if (existing?.caption == caption) return

            val clock = maxOf(System.currentTimeMillis(), (existing?.clock ?: 0L) + 1)
            val saved = if (existing == null) {
                captionOverrideDao.insertIfAbsent(
                    CaptionOverrideEntity(chatId, messageId, caption, clock, pendingPublish = true)
                ) != -1L
            } else {
                captionOverrideDao.replaceIfUnchanged(
                    chatId, messageId, caption, clock, true, existing.clock, existing.caption
                ) > 0
            }

            if (saved) return
        }
    }

    private suspend fun refusesEdit(e: TelegramException, chatId: Long, messageId: Long): Boolean =
        e.code == BAD_REQUEST &&
            e.message.contains(MESSAGE_ID_INVALID) &&
            telegramClient.getDocument(chatId, messageId) != null

    private companion object {
        const val TAG = "ManifestPublisher"
        const val BAD_REQUEST = 400
        const val MESSAGE_ID_INVALID = "MESSAGE_ID_INVALID"
    }

}
