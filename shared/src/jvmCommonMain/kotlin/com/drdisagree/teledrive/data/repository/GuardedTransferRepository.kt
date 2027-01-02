package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.PendingUploads
import com.drdisagree.teledrive.domain.repository.TransferRepository

class GuardedTransferRepository(
    private val transfers: TransferRepositoryImpl,
    private val guard: DriveEditGuard
) : TransferRepository by transfers {

    override suspend fun enqueueUpload(fileId: String, priority: Int): AppResult<String> =
        guard.edit { transfers.enqueueUpload(fileId, priority) }

    override suspend fun enqueuePendingUploads(): AppResult<PendingUploads> =
        guard.edit { transfers.enqueuePendingUploads() }

    override suspend fun enqueueBackupBatch(fileIds: List<String>, sessionId: String): AppResult<Int> =
        guard.edit { transfers.enqueueBackupBatch(fileIds, sessionId) }
}
