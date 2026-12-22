package com.drdisagree.teledrive.core.media

import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramFileInfo
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.domain.model.AutoDownload
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamedImageTest {

    private val data = Random(7).nextBytes(3 * 1024 * 1024 + 123)
    private var network = NetworkStatus.UNMETERED
    private var reads = 0
    private val settings = FakeSettings(UserPreferences())

    private val telegram = object : TelegramClient by unused() {
        private val info = TelegramFileInfo(
            fileId = 1,
            sizeBytes = data.size.toLong(),
            localPath = null,
            isDownloadingCompleted = false,
            isDownloadingActive = false,
            downloadOffset = 0,
            downloadedPrefixSize = data.size.toLong()
        )

        override suspend fun resolveFile(remoteFileId: String) = info
        override suspend fun getFileInfo(fileId: Int) = info
        override fun fileUpdates(fileId: Int): Flow<TelegramFileInfo> = emptyFlow()
        override fun isFileClaimed(fileId: Int) = false
        override fun fileClaimCount(fileId: Int) = 0L
        override suspend fun cancelFileDownload(fileId: Int) = Unit
        override suspend fun deleteLocalCopy(remoteFileId: String) = Unit

        override suspend fun readFilePart(fileId: Int, offset: Long, count: Long): ByteArray {
            reads++
            val end = minOf(data.size.toLong(), offset + count).toInt()
            return data.copyOfRange(offset.toInt(), end)
        }
    }

    private val source = StreamedFrameSource(
        telegram,
        StreamCrypto(),
        testDriveKeys(),
        object : FilePartDao by unused() {
            override suspend fun partsOf(fileId: String) = emptyList<Nothing>()
        },
        object : NetworkMonitor {
            override val status: Flow<NetworkStatus> = emptyFlow()
            override fun currentStatus() = network
        },
        settings
    )

    @Test
    fun `a remote image is read whole for its thumbnail`() = runBlocking {
        val bytes = source.grab(image("a", "image/jpeg", data.size.toLong())) { it.readFully() }

        assertArrayEquals(data, bytes)
    }

    @Test
    fun `images follow the auto download wifi setting`() = runBlocking {
        network = NetworkStatus.METERED
        settings.update { it.copy(autoDownloadWifiOnly = true) }

        assertNull(source.grab(image("a", "image/jpeg", data.size.toLong())) { it.readFully() })
        assertEquals(0, reads)

        settings.update { it.copy(autoDownloadWifiOnly = false) }
        assertArrayEquals(data, source.grab(image("b", "image/jpeg", data.size.toLong())) { it.readFully() })
    }

    @Test
    fun `images follow the auto download size limit`() = runBlocking {
        settings.update { it.copy(autoDownloadLimitMb = 1) }
        assertNull(source.grab(image("a", "image/jpeg", data.size.toLong())) { it.readFully() })

        settings.update { it.copy(autoDownloadLimitMb = AutoDownload.OFF) }
        assertNull(source.grab(image("b", "image/jpeg", 10)) { it.readFully() })
        assertEquals(0, reads)

        settings.update { it.copy(autoDownloadLimitMb = AutoDownload.NO_LIMIT) }
        assertArrayEquals(data, source.grab(image("c", "image/jpeg", data.size.toLong())) { it.readFully() })
    }

    @Test
    fun `videos stay on unmetered networks and other files are not fetched`() = runBlocking {
        network = NetworkStatus.METERED
        assertNull(source.grab(image("v", "video/mp4", data.size.toLong())) { it.readFully() })

        network = NetworkStatus.UNMETERED
        assertNull(source.grab(image("doc", "application/pdf", data.size.toLong())) { it.readFully() })
        assertEquals(0, reads)
    }

    @Test
    fun `a stream that ends early gives no bytes`() = runBlocking {
        val short = object : MediaByteSource {
            override suspend fun size() = 10L

            override suspend fun read(position: Long, count: Int) =
                if (position < 4) ByteArray(4) else ByteArray(0)

            override fun close() = Unit
        }

        assertNull(short.readFully())
    }

    private fun image(id: String, mimeType: String, size: Long) = FileEntity(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = size,
        mimeType = mimeType,
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = null,
        chatId = 1,
        messageId = 1,
        remoteFileId = "r-$id",
        remoteUniqueId = "u-$id",
        backupState = BackupState.BACKED_UP,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )
}
