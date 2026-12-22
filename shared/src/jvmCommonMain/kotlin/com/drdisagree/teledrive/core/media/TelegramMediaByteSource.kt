package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class TelegramMediaByteSource(
    private val telegramClient: TelegramClient,
    private val remoteFileId: String
) : MediaByteSource {

    private var fileId: Int = 0
    private var totalSize: Long = -1

    override suspend fun size(): Long {
        resolve()
        return totalSize
    }

    override suspend fun read(position: Long, count: Int): ByteArray {
        resolve()
        val toRead = minOf(count.toLong(), totalSize - position)
        if (toRead <= 0) return ByteArray(0)

        readDownloaded(fileId, position, toRead)?.let { return it }

        awaitAvailable(position, toRead)
        return telegramClient.readFilePart(fileId, position, toRead)
    }

    private suspend fun readDownloaded(
        fileId: Int,
        position: Long,
        count: Long
    ): ByteArray? = runCatching {
        telegramClient.readFilePart(fileId, position, count).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private suspend fun resolve() {
        if (totalSize >= 0) return

        val info = try {
            telegramClient.resolveFile(remoteFileId)
        } catch (e: Exception) {
            if (e !is CancellationException || e is TimeoutCancellationException) {
                SafeLog.w(TAG, "Stream could not resolve its file", e)
            }
            throw e
        }

        fileId = info.fileId
        totalSize = info.sizeBytes
        telegramClient.claimFile(fileId)
        if (!info.hasLocalCopy) {
            telegramClient.requestFileRange(fileId, 0, 0)
        }
    }

    private suspend fun awaitAvailable(readPosition: Long, count: Long) {
        val info = telegramClient.getFileInfo(fileId)
        if (covers(info, readPosition, count)) return

        val downloading = info.hasLocalCopy || info.isDownloadingActive
        if (!downloading ||
            readPosition < info.downloadOffset ||
            readPosition > info.downloadOffset + info.downloadedPrefixSize
        ) {
            telegramClient.requestFileRange(fileId, readPosition, 0)
        }

        try {
            withTimeout(BUFFER_TIMEOUT_MS.milliseconds) {
                while (!covers(telegramClient.getFileInfo(fileId), readPosition, count)) {
                    withTimeoutOrNull(RECHECK_INTERVAL_MS.milliseconds) {
                        telegramClient.fileUpdates(fileId).first { covers(it, readPosition, count) }
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            val state = runCatching { telegramClient.getFileInfo(fileId) }.getOrNull()
            SafeLog.w(
                TAG,
                "Stream stalled on file $fileId at $readPosition+$count of $totalSize, " +
                        "offset=${state?.downloadOffset} prefix=${state?.downloadedPrefixSize} " +
                        "active=${state?.isDownloadingActive} done=${state?.isDownloadingCompleted}"
            )
            throw e
        }
    }

    private fun covers(info: TelegramFileInfo, readPosition: Long, count: Long): Boolean {
        if (info.isDownloadingCompleted) return info.hasLocalCopy

        val start = info.downloadOffset
        val end = start + info.downloadedPrefixSize
        return readPosition >= start && readPosition + count <= end
    }

    override fun close() {
        if (fileId != 0) {
            telegramClient.releaseFile(fileId)
            runCatching { runBlocking { telegramClient.cancelFileDownload(fileId) } }
        }
    }

    private companion object {
        const val TAG = "TelegramStream"
        const val BUFFER_TIMEOUT_MS = 30_000L
        const val RECHECK_INTERVAL_MS = 500L
    }
}
