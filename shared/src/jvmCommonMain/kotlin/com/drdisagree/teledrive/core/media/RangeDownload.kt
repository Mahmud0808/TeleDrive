package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

internal class RangeDownload(
    private val telegramClient: TelegramClient,
    private val fileId: Int,
    private val sizeBytes: Long
) {

    private val heads = ReadHeads()
    private var requested = LongRange.EMPTY
    private var window = ReadHead.START_WINDOW_BYTES
    private var unlimited = false

    val isShared: Boolean get() = telegramClient.activeFileClaims(fileId) > 1

    val hasOutgrownSharing: Boolean get() = unlimited && !isShared

    fun moveTo(position: Long, count: Long) = heads.moveTo(position, count)

    suspend fun request(position: Long, ahead: Long = 0) {
        window = heads.nextWindow()

        val end = minOf(position + ahead + window, sizeBytes)
        val limited = !isShared

        telegramClient.requestFileRange(fileId, position, if (limited) end - position else 0)
        if (limited && isShared) telegramClient.requestFileRange(fileId, position, 0)

        unlimited = isShared
        requested = position until if (unlimited) sizeBytes else end
    }

    suspend fun cancel() {
        requested = LongRange.EMPTY
        unlimited = false
        runCatchingCancellable { telegramClient.cancelFileDownload(fileId) }
    }

    fun reachesFarPast(position: Long): Boolean {
        if (position !in requested || hasOutgrownSharing) return false

        val end = requested.last + 1
        return end == sizeBytes || end - position > window / 2
    }

    fun needsMore(info: TelegramFileInfo, position: Long, ahead: Long): Boolean {
        val frontier = position + ahead
        val coming = requested.last + 1 - frontier
        val busy = info.isDownloadingActive && (frontier < requested.first || coming !in 0..window / 2)

        return hasOutgrownSharing || frontier < sizeBytes && ahead <= window / 2 && !busy
    }

    fun isDelivering(info: TelegramFileInfo, position: Long, count: Long): Boolean =
        info.isDownloadingActive &&
                position in info.downloadOffset..(info.downloadOffset + info.downloadedPrefixSize) &&
                position + count - 1 in requested

    suspend fun await(position: Long, count: Long) {
        try {
            withTimeout(BUFFER_TIMEOUT_MS.milliseconds) {
                while (!telegramClient.getFileInfo(fileId).holds(position, count)) {
                    val arrived = withTimeoutOrNull(RECHECK_INTERVAL_MS.milliseconds) {
                        telegramClient.fileUpdates(fileId).first { it.holds(position, count) }
                    }

                    if (arrived == null && !telegramClient.getFileInfo(fileId).isDownloadingActive) {
                        request(position)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            logStall(position, count)
            throw e
        }
    }

    private suspend fun logStall(position: Long, count: Long) {
        val state = runCatchingCancellable { telegramClient.getFileInfo(fileId) }.getOrNull()
        SafeLog.w(
            TAG,
            "Stream stalled on file $fileId at $position+$count of $sizeBytes, " +
                    "offset=${state?.downloadOffset} prefix=${state?.downloadedPrefixSize} " +
                    "active=${state?.isDownloadingActive} done=${state?.isDownloadingCompleted}"
        )
    }

    companion object {
        const val READ_AHEAD_BYTES = 32L * 1024 * 1024
        private const val TAG = "TelegramStream"
        private const val BUFFER_TIMEOUT_MS = 30_000L
        private const val RECHECK_INTERVAL_MS = 500L
    }
}
