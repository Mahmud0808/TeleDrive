package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals

internal class StreamHarness(
    freeBytes: Long = DISK,
    diskBytes: Long = DISK,
    localPath: String? = null,
    unfinishedDownload: Boolean = false,
    gradual: Boolean = false,
    idle: Duration = 1.minutes
) {

    val telegram = SparseTelegram(VIDEO, localPath, gradual)

    val files = StreamedFiles(
        telegramClient = telegram,
        transferDao = object : TransferDao by unused() {
            override suspend fun hasUnfinishedDownload(remoteFileId: String) = unfinishedDownload
        },
        settingsRepository = FakeSettings(UserPreferences(maxCacheSizeMb = (CACHE_LIMIT / MB).toInt())),
        storageInspector = StorageInspector(FakeDisk(diskBytes) { diskBytes - freeBytes + telegram.store.bytes }),
        linger = LINGER,
        idle = idle
    )

    fun source(session: StreamSession? = null): MediaByteSource =
        TelegramMediaByteSource(files, "remote", session)

    suspend fun playThrough(source: MediaByteSource) {
        var position = 0L
        while (position < VIDEO) {
            val bytes = source.read(position, CHUNK)
            assertArrayEquals(SparseTelegram.contentAt(position, bytes.size), bytes)
            position += bytes.size
        }
    }

    suspend fun outlastLinger() = delay(LINGER + LINGER + LINGER)

    suspend fun awaitReleased(claims: Int = 0) = withTimeout(5.seconds) {
        while (telegram.claims.get() != claims) delay(10.milliseconds)
    }

    companion object {
        const val MB = 1024L * 1024
        const val VIDEO = 700 * MB + 123
        const val CACHE_LIMIT = 256 * MB
        const val CHUNK = 512 * 1024
        private const val DISK = 64 * 1024 * MB
        private val LINGER = 200.milliseconds
    }
}
