package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StreamedFile internal constructor(
    private val telegramClient: TelegramClient,
    private val remoteFileId: String,
    info: TelegramFileInfo,
    private val limit: StreamLimit,
    private val awaitedByDownload: suspend (String) -> Boolean
) {

    val fileId: Int = info.fileId
    val sizeBytes: Long = info.sizeBytes

    @Volatile
    internal var readers = 0
    internal var closings = 0

    private val mutex = Mutex()
    private val download = RangeDownload(telegramClient, fileId, sizeBytes)
    private var alreadyOnDevice = info.hasLocalCopy
    private var lastUse = TimeSource.Monotonic.markNow()

    init {
        telegramClient.claimFile(fileId)
    }

    suspend fun read(position: Long, count: Long): ByteArray = mutex.withLock {
        lastUse = TimeSource.Monotonic.markNow()

        val wanted = minOf(count, sizeBytes - position)
        if (wanted <= 0) return@withLock ByteArray(0)

        download.moveTo(position, wanted)

        val ready = readDownloaded(position, wanted)
        if (ready != null) {
            runCatchingCancellable { readAhead(position + wanted) }
            return@withLock ready
        }

        val info = telegramClient.getFileInfo(fileId)
        if (!info.holds(position, wanted) && !download.isDelivering(info, position, wanted)) {
            request(position, info)
        }
        download.await(position, wanted)

        readDownloaded(position, wanted) ?: run {
            request(position, telegramClient.getFileInfo(fileId))
            download.await(position, wanted)
            telegramClient.readFilePart(fileId, position, wanted)
        }
    }

    suspend fun prefetch() = mutex.withLock { readAhead(0) }

    internal suspend fun pause() = mutex.withLock {
        if (readers == 0 && !download.isShared) download.cancel()
    }

    internal suspend fun discard() = mutex.withLock {
        if (readers == 0) dropCopy()
    }

    internal suspend fun discardIfIdle(idle: Duration) = mutex.withLock {
        if (lastUse.elapsedNow() < idle) return@withLock

        lastUse = TimeSource.Monotonic.markNow()
        dropCopy()
    }

    internal fun release() = telegramClient.releaseFile(fileId)

    private suspend fun readDownloaded(position: Long, count: Long): ByteArray? = runCatchingCancellable {
        telegramClient.readFilePart(fileId, position, count).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private suspend fun readAhead(position: Long) {
        if (position >= sizeBytes || download.reachesFarPast(position)) return

        val info = telegramClient.getFileInfo(fileId)
        if (info.hasLocalCopy) return

        if (!limit.reached(info.downloadedSize)) {
            val ahead = telegramClient.downloadedAhead(fileId, position)
            if (download.needsMore(info, position, ahead)) request(position, info, ahead)
        } else if (download.hasOutgrownSharing) {
            download.cancel()
        }
    }

    private suspend fun request(position: Long, info: TelegramFileInfo, ahead: Long = 0) {
        alreadyOnDevice = false

        val needed = minOf(RangeDownload.READ_AHEAD_BYTES, sizeBytes - position)
        val full = !download.isShared && (limit.reached(info.downloadedSize) || !limit.hasRoomFor(needed))

        if (full) {
            dropCopy()
            if (!limit.hasRoomFor(needed)) throw IOException("Not enough free space to stream")
        }

        download.request(position, if (full) 0 else ahead)
    }

    private suspend fun dropCopy() {
        if (alreadyOnDevice || download.isShared || awaitedByDownload(remoteFileId)) return

        download.cancel()
        runCatchingCancellable { telegramClient.deleteLocalCopy(remoteFileId) }
            .onFailure { SafeLog.w(TAG, "Could not delete streamed data", it) }

        if (download.isShared) {
            download.cancel()
            download.request(0)
        }
    }

    private companion object {
        const val TAG = "TelegramStream"
    }
}
