package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class TransferTotalsTest {

    private val harness = SyncHarness()
    private val transfers = harness.database.transferDao()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `active totals count only queued and running transfers`() = runBlocking {
        transfers.upsert(transfer("a", TransferState.RUNNING, size = 100, done = 40))
        transfers.upsert(transfer("b", TransferState.QUEUED, size = 300, done = 0))
        transfers.upsert(transfer("c", TransferState.FAILED, size = 500, done = 200))
        transfers.upsert(transfer("d", TransferState.COMPLETED, size = 700, done = 700))

        val totals = transfers.observeActiveTotals(TEST_CHAT).first()

        assertEquals(2, totals.count)
        assertEquals(400L, totals.totalBytes)
        assertEquals(40L, totals.doneBytes)
    }

    @Test
    fun `retry failed queues every failed transfer again`() = runBlocking {
        transfers.upsert(transfer("a", TransferState.FAILED, size = 100, done = 30))
        transfers.upsert(transfer("b", TransferState.COMPLETED, size = 100, done = 100))

        assertEquals(1, transfers.retryFailed(now = 5, chatId = TEST_CHAT))

        val retried = transfers.byId("a")!!
        assertEquals(TransferState.QUEUED, retried.state)
        assertEquals(0L, retried.transferredBytes)
        assertEquals(TransferState.COMPLETED, transfers.byId("b")!!.state)
    }

    private fun transfer(id: String, state: TransferState, size: Long, done: Long) = TransferEntity(
        id = id,
        type = TransferType.UPLOAD,
        fileId = id,
        displayName = id,
        localPath = null,
        chatId = TEST_CHAT,
        messageId = null,
        remoteFileId = null,
        sizeBytes = size,
        transferredBytes = done,
        state = state,
        createdAt = 1,
        updatedAt = 1
    )
}
