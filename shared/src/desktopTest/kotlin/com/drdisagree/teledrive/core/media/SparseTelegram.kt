package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import com.drdisagree.teledrive.testing.unused
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

internal class SparseTelegram(
    private val sizeBytes: Long,
    private val localPath: String? = null,
    private val gradual: Boolean = false
) : TelegramClient by unused() {

    val store = SparseStore(localPath?.let { 0 until sizeBytes })
    val requests = CopyOnWriteArrayList<LongRange>()
    val deletes = AtomicInteger()
    val cancels = AtomicInteger()
    val claims = AtomicInteger()

    private val updates = MutableSharedFlow<TelegramFileInfo>()
    private val arrival: GradualArrival = GradualArrival(store) { updates.emit(info) }

    @Volatile
    private var offset = 0L

    private val info get() = TelegramFileInfo(
        fileId = FILE_ID,
        sizeBytes = sizeBytes,
        localPath = localPath,
        isDownloadingCompleted = localPath != null,
        isDownloadingActive = arrival.isRunning,
        downloadOffset = offset,
        downloadedPrefixSize = store.prefixFrom(offset),
        downloadedSize = store.bytes
    )

    override suspend fun resolveFile(remoteFileId: String) = info

    override suspend fun getFileInfo(fileId: Int) = info

    override fun fileUpdates(fileId: Int): Flow<TelegramFileInfo> = updates

    override fun claimFile(fileId: Int) {
        claims.incrementAndGet()
    }

    override fun releaseFile(fileId: Int) {
        claims.decrementAndGet()
    }

    override fun activeFileClaims(fileId: Int): Int = claims.get()

    override suspend fun requestFileRange(fileId: Int, offset: Long, limit: Long) {
        val end = if (limit == 0L) sizeBytes else minOf(offset + limit, sizeBytes)
        requests += offset until end
        this.offset = offset

        if (gradual) arrival.start(offset until end) else store.add(offset until end)
    }

    override suspend fun downloadedAhead(fileId: Int, offset: Long): Long = store.prefixFrom(offset)

    override suspend fun cancelFileDownload(fileId: Int) {
        cancels.incrementAndGet()
        arrival.stop()
    }

    override suspend fun deleteLocalCopy(remoteFileId: String) {
        deletes.incrementAndGet()
        arrival.stop()
        store.clear()
        offset = 0
    }

    override suspend fun readFilePart(fileId: Int, offset: Long, count: Long): ByteArray {
        check(store.prefixFrom(offset) >= count) { "Not downloaded" }
        return contentAt(offset, count.toInt())
    }

    companion object {
        const val FILE_ID = 7
        private const val PAGE = 4096

        fun contentAt(offset: Long, count: Int) = ByteArray(count) { ((offset + it) / PAGE).toByte() }
    }
}
