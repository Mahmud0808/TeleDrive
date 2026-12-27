package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class StreamedFiles(
    private val telegramClient: TelegramClient,
    private val transferDao: TransferDao,
    private val settingsRepository: SettingsRepository,
    private val storageInspector: StorageInspector,
    private val linger: Duration = LINGER,
    private val idle: Duration = IDLE
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val files = HashMap<Int, StreamedFile>()

    suspend fun open(remoteFileId: String): StreamedFile {
        val info = telegramClient.resolveFile(remoteFileId)
        val maxBytes = settingsRepository.preferences.first().maxCacheSizeMb * BYTES_PER_MB

        return synchronized(files) {
            val file = files.getOrPut(info.fileId) {
                StreamedFile(
                    telegramClient = telegramClient,
                    remoteFileId = remoteFileId,
                    info = info,
                    limit = StreamLimit(maxBytes, storageInspector),
                    awaitedByDownload = transferDao::hasUnfinishedDownload
                ).also(::watch)
            }

            file.readers++
            file
        }
    }

    internal fun retain(file: StreamedFile) = synchronized(files) {
        file.readers++
    }

    fun close(file: StreamedFile) {
        val closing = synchronized(files) {
            file.readers--
            ++file.closings
        }
        if (file.readers > 0) return

        scope.launch {
            file.pause()
            delay(linger)
            if (!abandoned(file, closing)) return@launch

            runCatchingCancellable { file.discard() }
                .onFailure { SafeLog.w(TAG, "Could not clean up after a stream", it) }
            forget(file, closing)
        }
    }

    private fun watch(file: StreamedFile) = scope.launch {
        do {
            delay(idle)
            runCatchingCancellable { file.discardIfIdle(idle) }
                .onFailure { SafeLog.w(TAG, "Could not free an idle stream", it) }
        } while (synchronized(files) { files[file.fileId] === file })
    }

    private fun abandoned(file: StreamedFile, closing: Int): Boolean = synchronized(files) {
        file.readers == 0 && file.closings == closing
    }

    private fun forget(file: StreamedFile, closing: Int) = synchronized(files) {
        if (file.readers == 0 && file.closings == closing) {
            files.remove(file.fileId)
            file.release()
        }
    }

    private companion object {
        const val TAG = "StreamedFiles"
        const val BYTES_PER_MB = 1024L * 1024
        val LINGER = 5.seconds
        val IDLE = 5.minutes
    }
}
