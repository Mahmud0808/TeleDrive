package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.data.local.dao.DriveAccessRow
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import java.security.SecureRandom

internal class KeyBackupHarness : AutoCloseable {

    val keyStore = mutableMapOf<String, ByteArray>()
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
    val own = mutableSetOf<Long>()
    val shared = mutableSetOf(OLD)
    val guests = mutableMapOf<Long, DriveAccess>()
    private val channels = object : StorageChannelDao by unused() {
        override suspend fun all(): List<StorageChannelEntity> =
            drives.map { StorageChannelEntity(chatId = it, title = "$it", addedAt = 0, lastOpenedAt = 0) }

        override suspend fun guestDrives(): List<DriveAccessRow> =
            guests.map { (chatId, access) -> DriveAccessRow(chatId, access) }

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
    val driveKeys = DriveKeys(wrapped, channels, settings)
    val manifestCodec = ManifestCodec(StreamCrypto(), driveKeys)
    val keyBackupCodec = KeyBackupCodec(PassphraseKdf(), StreamCrypto())
    val telegram = ChatsTelegram()
    private val storagePaths = FakeStoragePaths()
    val repository = KeyBackupRepositoryImpl(
        storagePaths = storagePaths,
        telegramClient = telegram,
        keyBackupCodec = keyBackupCodec,
        wrappedKeyRepository = wrapped,
        driveKeys = driveKeys,
        channelDao = channels,
        settingsRepository = settings,
        keyBackupFinder = KeyBackupFinder(telegram, driveKeys, channels, manifestCodec)
    )

    fun addBackup(
        chatId: Long,
        hint: String,
        caption: String = KeyBackupRepositoryImpl.BACKUP_MARKER
    ) = telegram.add(
        chatId = chatId,
        fileName = KeyBackupCodec.BACKUP_FILE_NAME,
        caption = caption,
        bytes = keyBackupCodec.encode(
            ByteArray(KEY_BYTES) { 1 },
            passphrase(),
            hint,
            ownKey = KeyBackupRepositoryImpl.OWN_KEY_MARKER in caption
        )
    )

    fun passphrase(): CharArray = "passphrase".toCharArray()

    override fun close() {
        telegram.cleanUp()
        storagePaths.cacheDir.deleteRecursively()
        storagePaths.filesDir.deleteRecursively()
    }

    companion object {
        const val OLD = 1L
        const val LEGACY = 2L
        const val NEW = 3L
        private const val KEY_BYTES = 32
    }
}
