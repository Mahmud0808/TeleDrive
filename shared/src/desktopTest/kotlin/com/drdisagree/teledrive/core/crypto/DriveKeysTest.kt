package com.drdisagree.teledrive.core.crypto

import com.drdisagree.teledrive.data.local.dao.DriveAccessRow
import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.data.local.entity.StorageChannelEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.repository.FakeSettings
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import java.security.SecureRandom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveKeysTest {

    private val store = mutableMapOf<String, ByteArray>()
    private val wrapped = object : WrappedKeyRepository {
        override fun getOrCreate(name: String, sizeBytes: Int) =
            store.getOrPut(name) { ByteArray(sizeBytes).also(SecureRandom()::nextBytes) }

        override fun wasRecreated(name: String) = false
        override fun get(name: String) = store[name]
        override fun exists(name: String) = name in store

        override fun store(name: String, key: ByteArray) {
            store[name] = key
        }
    }

    private val channels = object : StorageChannelDao by unused() {
        val own = mutableSetOf<Long>()
        val shared = mutableSetOf(SHARED)

        override suspend fun guestDrives(): List<DriveAccessRow> = emptyList()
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

    private val keys = DriveKeys(
        wrapped,
        channels,
        FakeSettings(UserPreferences(encryptFiles = true, keyBackupCreated = true))
    )

    private val codec = ManifestCodec(StreamCrypto(), keys)

    private val manifest = RemoteFileManifest(
        fileId = "f",
        name = "a.jpg",
        folderPath = "/",
        mimeType = "image/jpeg",
        sizeBytes = 1,
        createdAt = 1,
        modifiedAt = 1
    )

    @Test
    fun `an own key drive never falls back to the shared key`() = runBlocking {
        keys.markOwnKey(OWN)
        assertThrows(KeyUnavailableException::class.java) { keys.forEncryption(OWN) }

        val own = keys.createOwnKey(OWN)
        val shared = keys.forEncryption(SHARED)

        assertFalse(own.contentEquals(shared))
        assertTrue(keys.forEncryption(OWN).contentEquals(own))
        assertTrue(keys.get(SHARED)!!.contentEquals(shared))
    }

    @Test
    fun `captions say which key sealed them`() = runBlocking {
        keys.markOwnKey(OWN)
        keys.createOwnKey(OWN)

        val ownCaption = codec.encode(manifest, encrypt = true, chatId = OWN)
        val sharedCaption = codec.encode(manifest, encrypt = true, chatId = SHARED)

        assertTrue(ownCaption.startsWith("tdk1:"))
        assertTrue(sharedCaption.startsWith("tde1:"))
        assertEquals("a.jpg", codec.decode(ownCaption, OWN)?.name)
        assertEquals("a.jpg", codec.decode(sharedCaption, OWN)?.name)
        assertNull(codec.decode(ownCaption, SHARED))
    }

    @Test
    fun `a drive key caption is locked until that drive's key is restored`() = runBlocking {
        keys.markOwnKey(OWN)
        keys.createOwnKey(OWN)
        val caption = codec.encode(manifest, encrypt = true, chatId = OWN)
        store.remove(keys.ownAlias(OWN))
        keys.forEncryption(SHARED)

        assertTrue(codec.isLocked(caption, OWN))
        assertFalse(codec.isLocked(codec.encode(manifest, true, SHARED), OWN))
    }

    @Test
    fun `own key drives encrypt even before a shared backup exists`() = runBlocking {
        val fresh = DriveKeys(wrapped, channels, FakeSettings(UserPreferences()))
        fresh.markOwnKey(OWN)
        fresh.createOwnKey(OWN)

        assertTrue(fresh.shouldEncrypt(OWN))
        assertFalse(fresh.shouldEncrypt(SHARED))
    }

    @Test
    fun `a drive with no key scope never encrypts with the shared key`() = runBlocking<Unit> {
        keys.forEncryption(SHARED)

        assertFalse(keys.keyReady(NEW))
        assertFalse(keys.shouldEncrypt(NEW))
        assertThrows(KeyUnavailableException::class.java) { keys.forEncryption(NEW) }
    }

    private companion object {
        const val OWN = 5L
        const val SHARED = 7L
        const val NEW = 9L
    }
}
