package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveProgressTrackerTest {

    private val tracker = DriveProgressTracker()

    @Test
    fun `each running drive counts only its own files`() {
        val drives = tracker.update(
            listOf(
                transfer("a1", PHOTOS, TransferState.RUNNING, done = HALF),
                transfer("a2", PHOTOS, TransferState.QUEUED),
                transfer("b1", WORK, TransferState.RUNNING, type = TransferType.DOWNLOAD)
            ),
            PHOTOS
        )

        assertEquals(listOf<Long?>(PHOTOS, WORK), drives.map { it.chatId })
        assertEquals(listOf(2, 1), drives.map { it.total })
        assertEquals(listOf(QUARTER_PERCENT, 0), drives.map { it.percent })
        assertEquals(listOf(true, false), drives.map { it.uploading })
    }

    @Test
    fun `a drive that is only waiting gets no progress`() {
        val drives = tracker.update(
            listOf(
                transfer("a1", PHOTOS, TransferState.RUNNING),
                transfer("b1", WORK, TransferState.QUEUED)
            ),
            PHOTOS
        )

        assertEquals(listOf<Long?>(PHOTOS), drives.map { it.chatId })
    }

    @Test
    fun `finished files keep counting toward their drive`() {
        tracker.update(
            listOf(
                transfer("a1", PHOTOS, TransferState.RUNNING),
                transfer("a2", PHOTOS, TransferState.QUEUED)
            ),
            PHOTOS
        )

        val drive = tracker.update(listOf(transfer("a2", PHOTOS, TransferState.RUNNING)), PHOTOS).single()

        assertEquals(2, drive.position)
        assertEquals(2, drive.total)
        assertEquals(HALF.toInt(), drive.percent)
    }

    @Test
    fun `a short gap between files keeps the drive but a long wait drops it`() {
        val waiting = listOf(
            transfer("a2", PHOTOS, TransferState.QUEUED),
            transfer("b1", WORK, TransferState.RUNNING)
        )
        tracker.update(listOf(transfer("a1", PHOTOS, TransferState.RUNNING)), PHOTOS)

        assertEquals(listOf<Long?>(PHOTOS, WORK), tracker.update(waiting, PHOTOS).map { it.chatId })

        repeat(2) { tracker.update(waiting, PHOTOS) }
        assertEquals(listOf<Long?>(WORK), tracker.update(waiting, PHOTOS).map { it.chatId })
    }

    @Test
    fun `a drive with nothing left disappears at once`() {
        tracker.update(
            listOf(
                transfer("a1", PHOTOS, TransferState.RUNNING),
                transfer("b1", WORK, TransferState.RUNNING)
            ),
            PHOTOS
        )

        val drives = tracker.update(listOf(transfer("b1", WORK, TransferState.RUNNING)), PHOTOS)

        assertEquals(listOf<Long?>(WORK), drives.map { it.chatId })
        assertTrue(tracker.update(emptyList(), PHOTOS).isEmpty())
    }

    @Test
    fun `a transfer without a drive counts toward the open one`() {
        val drives = tracker.update(
            listOf(
                transfer("a1", PHOTOS, TransferState.RUNNING),
                transfer("x", null, TransferState.QUEUED)
            ),
            PHOTOS
        )

        assertEquals(2, drives.single().total)
    }

    private fun transfer(
        id: String,
        chatId: Long?,
        state: TransferState,
        done: Long = 0,
        type: TransferType = TransferType.BACKUP
    ) = TransferEntity(
        id = id,
        type = type,
        fileId = id,
        displayName = id,
        localPath = null,
        chatId = chatId,
        messageId = null,
        remoteFileId = null,
        sizeBytes = SIZE,
        transferredBytes = done,
        state = state,
        createdAt = 1,
        updatedAt = 1
    )

    private companion object {
        const val PHOTOS = 1L
        const val WORK = 2L
        const val SIZE = 100L
        const val HALF = 50L
        const val QUARTER_PERCENT = 25
    }
}
