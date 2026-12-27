package com.drdisagree.teledrive.core.media

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.telegram.TelegramClient
import java.io.IOException
import kotlinx.coroutines.runBlocking

@UnstableApi
class PartedTelegramDataSource(
    private val telegramClient: TelegramClient,
    private val streamCrypto: StreamCrypto,
    private val parts: List<MediaPart>,
    private val encrypted: Boolean,
    private val contentKey: ByteArray?,
    private val streamedFiles: StreamedFiles,
    private val session: StreamSession
) : BaseDataSource(true) {

    private var source: MediaByteSource? = null
    private var uri: Uri? = null
    private var position: Long = 0
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        uri = dataSpec.uri
        position = dataSpec.position

        val opening = BufferedMediaByteSource(
            PartedMediaByteSource(
                telegramClient = telegramClient,
                streamCrypto = streamCrypto,
                parts = parts,
                encrypted = encrypted,
                contentKey = contentKey,
                streamedFiles = streamedFiles,
                session = session
            )
        )
        source?.close()
        source = opening

        val totalSize = runTelegram("resolve") { opening.size() }
        bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.length
        } else {
            totalSize - position
        }
        if (bytesRemaining < 0) throw IOException("Position beyond end of file")

        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val toRead = minOf(length.toLong(), bytesRemaining).toInt()
        val active = source ?: throw IOException("Telegram stream is closed")
        val data = runTelegram("read") { active.read(position, toRead) }
        if (data.isEmpty()) return C.RESULT_END_OF_INPUT

        System.arraycopy(data, 0, buffer, offset, data.size)
        position += data.size
        bytesRemaining -= data.size
        bytesTransferred(data.size)
        return data.size
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        source?.let { active -> runCatching { active.close() } }
        source = null

        if (opened) {
            opened = false
            transferEnded()
        }

        uri = null
    }

    private fun <T> runTelegram(stage: String, block: suspend () -> T): T = try {
        runBlocking { block() }
    } catch (e: Exception) {
        throw IOException("Telegram stream $stage failed", e)
    }
}
