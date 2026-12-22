package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.data.repository.SyncHarness
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ClaimQueuedTest {

    @Test
    fun `claiming a stale row cannot restart a cancelled file`() = runBlocking {
        SyncHarness().use { harness ->
            val dao = harness.database.transferDao()

            dao.upsert(
                TransferEntity(
                    id = "cancelled",
                    type = TransferType.DOWNLOAD,
                    fileId = "id",
                    displayName = "fixture",
                    localPath = null,
                    chatId = 1,
                    messageId = null,
                    remoteFileId = "remote",
                    sizeBytes = 16,
                    state = TransferState.QUEUED,
                    createdAt = 1,
                    updatedAt = 1
                )
            )

            val row = dao.nextQueuedOf(listOf(TransferType.DOWNLOAD), 1).single()
            dao.setState(row.id, TransferState.CANCELLED, 2)

            assertEquals(0, dao.claimQueued(row.id, 3))
            assertEquals(TransferState.CANCELLED, dao.byId(row.id)!!.state)
        }
    }
}
