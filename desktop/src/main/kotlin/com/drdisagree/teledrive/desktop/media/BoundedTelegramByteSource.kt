package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.media.MediaByteSource
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Reads a Telegram file by asking TDLib for fixed-size ranges only, so a reader that stops early,
 * such as a thumbnail grab, never leaves an open-ended download running. Playback keeps using
 * open-ended reads, which buffer more smoothly. Past [byteBudget] it reads as end of file.
 */
internal class BoundedTelegramByteSource(
    private val telegramClient: TelegramClient,
    private val remoteFileId: String,
    private val byteBudget: Long = Long.MAX_VALUE
) : MediaByteSource {

    private var fileId: Int = 0
    private var totalSize: Long = -1

    /** Bytes asked of Telegram so far; an upper bound on what this source downloaded. */
    @Volatile
    var requestedBytes: Long = 0
        private set

    override suspend fun size(): Long {
        resolve()
        return totalSize
    }

    override suspend fun read(position: Long, count: Int): ByteArray {
        resolve()
        val toRead = minOf(count.toLong(), totalSize - position)
        if (toRead <= 0) return ByteArray(0)
        readDownloaded(position, toRead)?.let { return it }
        if (requestedBytes + toRead > byteBudget) return ByteArray(0)
        val limit = minOf(
            maxOf(toRead, CHUNK_BYTES),
            totalSize - position,
            byteBudget - requestedBytes
        )
        telegramClient.requestFileRange(fileId, position, limit)
        requestedBytes += limit
        awaitAvailable(position, toRead)
        return telegramClient.readFilePart(fileId, position, toRead)
    }

    private suspend fun readDownloaded(position: Long, count: Long): ByteArray? = runCatching {
        telegramClient.readFilePart(fileId, position, count).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private suspend fun resolve() {
        if (totalSize >= 0) return
        val info = telegramClient.resolveFile(remoteFileId)
        fileId = info.fileId
        totalSize = info.sizeBytes
    }

    private suspend fun awaitAvailable(position: Long, count: Long) {
        withTimeout(BUFFER_TIMEOUT_MS.milliseconds) {
            while (!covers(telegramClient.getFileInfo(fileId), position, count)) {
                withTimeoutOrNull(RECHECK_INTERVAL_MS.milliseconds) {
                    telegramClient.fileUpdates(fileId).first { covers(it, position, count) }
                }
            }
        }
    }

    private fun covers(info: TelegramFileInfo, position: Long, count: Long): Boolean {
        if (info.isDownloadingCompleted) return true
        val start = info.downloadOffset
        val end = start + info.downloadedPrefixSize
        return position >= start && position + count <= end
    }

    override fun close() {
        if (fileId != 0) {
            runCatching { runBlocking { telegramClient.cancelFileDownload(fileId) } }
        }
    }

    private companion object {
        const val CHUNK_BYTES = 512L * 1024L
        const val BUFFER_TIMEOUT_MS = 30_000L
        const val RECHECK_INTERVAL_MS = 500L
    }
}
