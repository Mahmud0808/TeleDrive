package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.telegram.TelegramClient
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A seek fetches only the part holding the position, and the next part starts buffering before the
 * current one ends.
 */
class PartedMediaByteSource(
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val parts: List<MediaPart>,
    private val encrypted: Boolean,
    private val contentKey: ByteArray?,
    streamedFiles: StreamedFiles? = null,
    session: StreamSession? = null,
    private val byteBudget: Long = Long.MAX_VALUE,
    private val interfered: () -> Boolean = { false }
) : MediaByteSource {

    private val bounded = streamedFiles == null
    private val lease = streamedFiles?.let { StreamLease(it, session) }
    private val fresh = mutableSetOf<String>()

    @Volatile
    var requestedBytes: Long = 0
        private set

    val freshRemoteFileIds: Set<String> get() = fresh

    private var open: OpenPart? = null
    private var preloaded: Int = -1
    private var preloadedFile: StreamedFile? = null
    private var frameIndex: Int = -1
    private var frame: ByteArray? = null

    private val totalSize: Long = parts.sumOf { it.plainSize }

    override suspend fun size(): Long = totalSize

    override suspend fun read(position: Long, count: Int): ByteArray {
        if (!bounded) return readRange(position, count)

        return try {
            readRange(position, count)
        } catch (e: IOException) {
            ByteArray(0)
        } catch (e: TimeoutCancellationException) {
            ByteArray(0)
        }
    }

    private suspend fun readRange(position: Long, count: Int): ByteArray {
        val part = parts.firstOrNull {
            position < it.plainOffset + it.plainSize && position >= it.plainOffset
        } ?: return ByteArray(0)

        val within = position - part.plainOffset
        val available = part.plainSize - within
        val toRead = minOf(count.toLong(), available).toInt()
        if (toRead <= 0) return ByteArray(0)

        val active = openPart(part)
        preloadNext(part, within)
        return if (encrypted) {
            readEncrypted(active, within, toRead)
        } else {
            readPlain(active, within, toRead)
        }
    }

    private suspend fun readPlain(active: OpenPart, within: Long, count: Int): ByteArray =
        fetch(active.file, active.fileId, within, count.toLong())

    private suspend fun fetch(
        file: StreamedFile?,
        fileId: Int,
        position: Long,
        count: Long
    ): ByteArray {
        if (file != null) return file.read(position, count)

        return readDownloaded(fileId, position, count) ?: run {
            awaitAvailable(fileId, position, count)
            telegramClient.readFilePart(fileId, position, count)
        }
    }

    private suspend fun readDownloaded(
        fileId: Int,
        position: Long,
        count: Long
    ): ByteArray? = runCatching {
        telegramClient.readFilePart(fileId, position, count).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private suspend fun readEncrypted(active: OpenPart, within: Long, count: Int): ByteArray {
        val key = contentKey ?: throw IOException("Encryption key missing")
        val salt = active.salt ?: throw IOException("Encrypted part has no header")
        val wanted = streamCrypto.frameIndexOf(within)

        if (wanted != frameIndex) {
            val start = streamCrypto.frameStart(wanted)
            if (start >= active.storedSize) return ByteArray(0)

            val span = minOf(
                streamCrypto.frameStoredSize(StreamCrypto.CHUNK_SIZE).toLong(),
                active.storedSize - start
            )
            val sealed = fetch(active.file, active.fileId, start, span)
            frame = streamCrypto.decryptFrame(key, salt, wanted, sealed)
            frameIndex = wanted
        }

        val plain = frame ?: return ByteArray(0)
        val insideFrame = (within % StreamCrypto.CHUNK_SIZE).toInt()
        if (insideFrame >= plain.size) return ByteArray(0)
        val take = minOf(count, plain.size - insideFrame)
        return plain.copyOfRange(insideFrame, insideFrame + take)
    }

    private suspend fun openPart(part: MediaPart): OpenPart {
        val index = parts.indexOf(part)
        open?.takeIf { it.index == index }?.let { return it }

        val file = lease?.let { takePreloaded(index) ?: it.open(part.remoteFileId) }
        val next = runCatchingCancellable {
            if (file != null) openStreamed(part, index, file) else openBounded(part, index)
        }.onFailure {
            file?.let { failed -> lease?.close(failed) }
        }.getOrThrow()

        open?.let { previous -> release(previous) }
        frameIndex = -1
        frame = null
        return next.also { open = it }
    }

    private suspend fun openStreamed(part: MediaPart, index: Int, file: StreamedFile): OpenPart =
        OpenPart(part, index, file.fileId, file.sizeBytes, saltOf(file, file.fileId), file)

    private suspend fun openBounded(part: MediaPart, index: Int): OpenPart {
        val info = telegramClient.resolveFile(part.remoteFileId)
        if (!info.isDownloadingCompleted && info.downloadedPrefixSize == 0L) fresh += part.remoteFileId

        return OpenPart(part, index, info.fileId, info.sizeBytes, saltOf(null, info.fileId), null)
    }

    private suspend fun saltOf(file: StreamedFile?, fileId: Int): ByteArray? {
        if (!encrypted) return null
        return streamCrypto.saltOf(fetch(file, fileId, 0, streamCrypto.headerSize().toLong()))
    }

    private suspend fun preloadNext(part: MediaPart, within: Long) {
        val streams = lease ?: return
        val nextIndex = parts.indexOf(part) + 1
        val next = parts.getOrNull(nextIndex) ?: return
        if (preloaded == nextIndex || part.plainSize - within > PRELOAD_MARGIN) return

        runCatchingCancellable {
            takePreloaded(nextIndex)
            preloadedFile = streams.open(next.remoteFileId)
            preloaded = nextIndex
            preloadedFile?.prefetch()
        }
    }

    private fun takePreloaded(index: Int): StreamedFile? {
        val file = preloadedFile ?: return null
        val wanted = preloaded == index
        preloadedFile = null
        preloaded = -1

        if (!wanted) lease?.close(file)
        return file.takeIf { wanted }
    }

    private suspend fun awaitAvailable(fileId: Int, readPosition: Long, count: Long) {
        val info = telegramClient.getFileInfo(fileId)
        if (info.holds(readPosition, count)) return

        if (interfered() || requestedBytes + count > byteBudget) {
            throw IOException("Stream budget used up")
        }

        val limit = minOf(maxOf(count, BOUNDED_CHUNK_BYTES), byteBudget - requestedBytes)
        telegramClient.requestFileRange(fileId, readPosition, limit)
        requestedBytes += limit

        withTimeout(BUFFER_TIMEOUT_MS.milliseconds) {
            while (!telegramClient.getFileInfo(fileId).holds(readPosition, count)) {
                withTimeoutOrNull(RECHECK_INTERVAL_MS.milliseconds) {
                    telegramClient.fileUpdates(fileId).first { it.holds(readPosition, count) }
                }
            }
        }
    }

    private suspend fun release(part: OpenPart) {
        if (part.file != null) {
            lease?.close(part.file)
            return
        }

        if (interfered() || telegramClient.isFileClaimed(part.fileId)) return
        runCatching { telegramClient.cancelFileDownload(part.fileId) }
    }

    override fun close() {
        if (bounded) open?.let { active -> runBlocking { release(active) } }
        lease?.closeAll()
        open = null
        frame = null
        frameIndex = -1
        preloaded = -1
        preloadedFile = null
    }

    private companion object {
        const val BUFFER_TIMEOUT_MS = 30_000L
        const val RECHECK_INTERVAL_MS = 500L
        const val PRELOAD_MARGIN = 8L * 1024 * 1024
        const val BOUNDED_CHUNK_BYTES = 512L * 1024
    }
}
