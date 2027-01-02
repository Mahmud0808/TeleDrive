package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import java.io.File

class UploadedCopy(
    private val telegramClient: TelegramClient,
    private val manifestCodec: ManifestCodec,
    private val filePartDao: FilePartDao
) {

    suspend fun isWhole(entity: FileEntity): Boolean {
        if (entity.messageId == null) return false

        val sentParts = filePartDao.partsOf(entity.id).count { it.messageId != null }

        return when (entity.partCount) {
            0 -> sentParts == 0
            1 -> true
            else -> sentParts >= entity.partCount
        }
    }

    suspend fun matches(entity: FileEntity, source: File): Boolean {
        val manifest = (if (isWhole(entity)) manifestOf(entity) else null) ?: return false

        return manifest.fileId == entity.id &&
                manifest.sizeBytes == source.length() &&
                holdsSameBytes(manifest, source)
    }

    private fun holdsSameBytes(manifest: RemoteFileManifest, source: File): Boolean {
        val hash = manifest.contentHash ?: return manifest.modifiedAt == source.lastModified()

        return hash == Hashing.sha256(source)
    }

    private suspend fun manifestOf(entity: FileEntity): RemoteFileManifest? {
        val chatId = entity.chatId
        val messageId = entity.messageId
        if (chatId == null || messageId == null) return null

        val document = try {
            telegramClient.getDocument(chatId, messageId)
        } catch (e: TelegramException) {
            SafeLog.w(TAG, "Could not read an uploaded file back: ${e.code}")
            null
        }

        return document?.let { manifestCodec.decode(it.caption, it.chatId) }
    }

    private companion object {
        const val TAG = "UploadedCopy"
    }
}
