package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.RemoteDocumentPage
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramDownloadEvent
import com.drdisagree.teledrive.core.telegram.TelegramUploadEvent
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyBackupScopeTest {

    private val keyStore = mutableMapOf<String, ByteArray>()
    private val wrapped = object : WrappedKeyRepository {
        override fun getOrCreate(name: String, sizeBytes: Int) =
            keyStore.getOrPut(name) { ByteArray(sizeBytes).also(SecureRandom()::nextBytes) }

        override fun wasRecreated(name: String) = false
        override fun get(name: String) = keyStore[name]
        override fun exists(name: String) = name in keyStore

        override fun store(name: String, key: ByteArray) {
            keyStore[name] = key
        }
    }

    private val drives = mutableListOf(OLD, LEGACY, NEW)
    private val own = mutableSetOf<Long>()
    private val shared = mutableSetOf(OLD)
    private val channels = object : StorageChannelDao by unused() {
        override suspend fun all(): List<StorageChannelEntity> =
            drives.map { StorageChannelEntity(chatId = it, title = "$it", addedAt = 0, lastOpenedAt = 0) }

        override suspend fun ownKeyChatIds(): List<Long> = own.toList()
        override suspend fun setOwnKey(chatId: Long, ownKey: Boolean) {
            if (ownKey) own += chatId else own -= chatId
        }

        override suspend fun sharedKeyChatIds(): List<Long> = shared.toList()
        override suspend fun setSharedKey(chatId: Long) {
            shared += chatId
        }

        override suspend fun shareKeyWithUntouchedDrives() = Unit
        override suspend fun byId(chatId: Long): StorageChannelEntity? = null
    }

    private val settings = FakeSettings(UserPreferences(encryptFiles = true, keyBackupCreated = true))
    private val driveKeys = DriveKeys(wrapped, channels, settings)
    private val manifestCodec = ManifestCodec(StreamCrypto(), driveKeys)
    private val keyBackupCodec = KeyBackupCodec(PassphraseKdf(), StreamCrypto())
    private val telegram = ChatsTelegram()
    private val repository = KeyBackupRepositoryImpl(
        storagePaths = FakeStoragePaths(),
        telegramClient = telegram,
        keyBackupCodec = keyBackupCodec,
        wrappedKeyRepository = wrapped,
        driveKeys = driveKeys,
        channelDao = channels,
        settingsRepository = settings,
        manifestCodec = manifestCodec
    )

    @After
    fun cleanUp() = telegram.cleanUp()

    private suspend fun backUpOldDrive() {
        assertEquals(
            AppResult.Success(Unit),
            repository.createBackup(OLD, OLD_PASSPHRASE.toCharArray(), OLD_HINT)
        )
    }

    private fun sharedKeyCaption(): String = manifestCodec.encode(
        RemoteFileManifest(
            fileId = "f",
            name = "a.jpg",
            folderPath = "/",
            mimeType = "image/jpeg",
            sizeBytes = 1,
            createdAt = 1,
            modifiedAt = 1
        ),
        encrypt = true,
        chatId = OLD
    )

    @Test
    fun `a new drive does not show another drive's backup`() = runBlocking {
        backUpOldDrive()

        assertEquals(AppResult.Failure(AppError.NotFound), repository.backupHint(NEW))
        assertEquals(
            AppResult.Failure(AppError.NotFound),
            repository.restore(NEW, OLD_PASSPHRASE.toCharArray())
        )
    }

    @Test
    fun `a new drive gets its own key and leaves the old backup alone`() = runBlocking {
        backUpOldDrive()
        val sharedKey = driveKeys.sharedKey()!!.copyOf()

        assertEquals(
            AppResult.Success(Unit),
            repository.createBackup(NEW, "new passphrase".toCharArray(), "new hint")
        )

        assertTrue(driveKeys.usesOwnKey(NEW))
        assertFalse(driveKeys.ownKey(NEW)!!.contentEquals(sharedKey))
        assertEquals(AppResult.Success("new hint"), repository.backupHint(NEW))
        assertEquals(AppResult.Success(OLD_HINT), repository.backupHint(OLD))
        assertTrue(driveKeys.sharedKey()!!.contentEquals(sharedKey))
        assertTrue(telegram.deleted.isEmpty())
    }

    @Test
    fun `an unmarked drive with shared key files still finds the shared backup`() = runBlocking {
        backUpOldDrive()
        val sharedKey = driveKeys.sharedKey()!!.copyOf()
        telegram.add(LEGACY, fileName = "a.jpg", caption = sharedKeyCaption())
        keyStore.remove(CryptoKeys.CONTENT)

        assertEquals(AppResult.Success(OLD_HINT), repository.backupHint(LEGACY))
        assertEquals(
            AppResult.Success(true),
            repository.restore(LEGACY, OLD_PASSPHRASE.toCharArray())
        )
        assertTrue(driveKeys.sharedKey()!!.contentEquals(sharedKey))
    }

    @Test
    fun `an unmarked drive with its own backup finds it`() = runBlocking {
        backUpOldDrive()
        val blob = keyBackupCodec.encode(
            ByteArray(32) { 7 },
            "drive passphrase".toCharArray(),
            "drive hint",
            ownKey = true
        )
        telegram.add(
            LEGACY,
            fileName = KeyBackupCodec.BACKUP_FILE_NAME,
            caption = "${KeyBackupRepositoryImpl.BACKUP_MARKER} ${KeyBackupRepositoryImpl.OWN_KEY_MARKER}",
            bytes = blob
        )

        assertEquals(AppResult.Success("drive hint"), repository.backupHint(LEGACY))
        assertEquals(
            AppResult.Success(true),
            repository.restore(LEGACY, "drive passphrase".toCharArray())
        )
        assertTrue(driveKeys.usesOwnKey(LEGACY))
        assertTrue(driveKeys.ownKey(LEGACY)!!.contentEquals(ByteArray(32) { 7 }))
    }

    private class ChatsTelegram : TelegramClient by unused() {
        private val documents = mutableListOf<RemoteDocument>()
        private val files = mutableMapOf<String, File>()
        val deleted = mutableListOf<Long>()
        private var nextMessageId = 1L

        fun add(chatId: Long, fileName: String, caption: String, bytes: ByteArray = ByteArray(1)) {
            val messageId = nextMessageId++
            val file = File.createTempFile("chat", ".bin").apply { writeBytes(bytes) }
            val document = RemoteDocument(
                chatId = chatId,
                messageId = messageId,
                remoteFileId = "remote-$messageId",
                uniqueFileId = "unique-$messageId",
                fileName = fileName,
                mimeType = "application/octet-stream",
                sizeBytes = bytes.size.toLong(),
                caption = caption,
                dateSeconds = 1
            )

            documents += document
            files[document.remoteFileId] = file
        }

        override suspend fun fetchDocuments(
            chatId: Long,
            fromMessageId: Long,
            limit: Int
        ): RemoteDocumentPage {
            val page = documents
                .filter { it.chatId == chatId }
                .sortedByDescending { it.messageId }
                .filter { fromMessageId == 0L || it.messageId < fromMessageId }
                .take(limit)
            return RemoteDocumentPage(
                documents = page,
                nextFromMessageId = if (page.size < limit) 0L else page.last().messageId
            )
        }

        override fun uploadDocument(
            chatId: Long,
            localPath: String,
            fileName: String,
            mimeType: String,
            caption: String,
            thumbnailPath: String?
        ): Flow<TelegramUploadEvent> {
            add(chatId, fileName, caption, File(localPath).readBytes())
            return flowOf(TelegramUploadEvent.Completed(documents.last()))
        }

        override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> {
            val file = files[remoteFileId] ?: return flowOf()
            return flowOf(TelegramDownloadEvent.Completed(file.absolutePath, file.length()))
        }

        override suspend fun deleteLocalCopy(remoteFileId: String) = Unit

        override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
            deleted += messageIds
            documents.removeAll { it.chatId == chatId && it.messageId in messageIds }
        }

        fun cleanUp() = files.values.forEach { it.delete() }
    }

    private companion object {
        const val OLD = 1L
        const val LEGACY = 2L
        const val NEW = 3L
        const val OLD_PASSPHRASE = "old passphrase"
        const val OLD_HINT = "old hint"
    }
}
