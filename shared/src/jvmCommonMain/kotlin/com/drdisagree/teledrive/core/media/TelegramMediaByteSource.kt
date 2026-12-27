package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.TimeoutCancellationException

class TelegramMediaByteSource(
    streamedFiles: StreamedFiles,
    private val remoteFileId: String,
    session: StreamSession? = null
) : MediaByteSource {

    private val lease = StreamLease(streamedFiles, session)

    @Volatile
    private var opened: StreamedFile? = null

    override suspend fun size(): Long = file().sizeBytes

    override suspend fun read(position: Long, count: Int): ByteArray =
        file().read(position, count.toLong())

    private suspend fun file(): StreamedFile {
        opened?.let { return it }

        return try {
            lease.open(remoteFileId).also { opened = it }
        } catch (e: Exception) {
            if (e !is CancellationException || e is TimeoutCancellationException) {
                SafeLog.w(TAG, "Stream could not resolve its file", e)
            }
            throw e
        }
    }

    override fun close() {
        opened = null
        lease.closeAll()
    }

    private companion object {
        const val TAG = "TelegramStream"
    }
}
