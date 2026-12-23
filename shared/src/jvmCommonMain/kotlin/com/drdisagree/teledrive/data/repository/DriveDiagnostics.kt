package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec

internal class DriveDiagnostics(
    private val fileDao: FileDao,
    private val manifestCodec: ManifestCodec
) {

    suspend fun log(
        chatId: Long,
        documentCount: Int,
        fileDocuments: List<RemoteDocument>,
        owedDeletes: Int
    ) {
        if (!SafeLog.verbose) return

        val distinctFiles = fileDocuments
            .mapNotNullTo(HashSet()) { manifestCodec.decode(it.caption, it.chatId)?.fileId }
            .size

        SafeLog.d(
            TAG,
            "Channel: $documentCount documents, ${fileDocuments.size} for files, " +
                    "$distinctFiles distinct files, $owedDeletes deletes owed"
        )

        runCatchingCancellable { fileDao.driveFileStates(chatId) }
            .onSuccess { SafeLog.d(TAG, "Drive files: $it") }
            .onFailure { SafeLog.w(TAG, "Counting drive files failed", it) }
    }

    private companion object {
        const val TAG = "DriveDiagnostics"
    }
}
