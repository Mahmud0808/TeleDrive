package com.drdisagree.teledrive.core.crypto

import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking

class DriveKeys(
    private val wrappedKeyRepository: WrappedKeyRepository,
    private val channelDao: StorageChannelDao,
    private val settingsRepository: SettingsRepository
) {

    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()

    private val ownDrives: MutableSet<Long> by lazy {
        ConcurrentHashMap.newKeySet<Long>().apply {
            addAll(runBlocking { channelDao.ownKeyChatIds() })
        }
    }

    private val sharedDrives: MutableSet<Long> by lazy {
        ConcurrentHashMap.newKeySet<Long>().apply {
            addAll(runBlocking {
                if (settingsRepository.preferences.first().encryptFiles) {
                    channelDao.shareKeyWithUntouchedDrives()
                }
                channelDao.sharedKeyChatIds()
            })
        }
    }

    fun usesOwnKey(chatId: Long?): Boolean = chatId != null && chatId in ownDrives

    fun usesSharedKey(chatId: Long?): Boolean =
        chatId != null && chatId in sharedDrives && chatId !in ownDrives

    fun aliasFor(chatId: Long?): String =
        if (usesOwnKey(chatId)) ownAlias(chatId!!) else CryptoKeys.CONTENT

    fun ownAlias(chatId: Long): String = "${CryptoKeys.CONTENT}-$chatId"

    fun get(chatId: Long?): ByteArray? = wrappedKeyRepository.get(aliasFor(chatId))

    fun sharedKey(): ByteArray? = wrappedKeyRepository.get(CryptoKeys.CONTENT)

    fun ownKey(chatId: Long): ByteArray? = wrappedKeyRepository.get(ownAlias(chatId))

    fun hasSharedKey(): Boolean = wrappedKeyRepository.exists(CryptoKeys.CONTENT)

    fun hasOwnKey(chatId: Long): Boolean = wrappedKeyRepository.exists(ownAlias(chatId))

    fun require(chatId: Long?): ByteArray =
        get(chatId) ?: throw KeyUnavailableException(aliasFor(chatId))

    fun exists(chatId: Long?): Boolean = wrappedKeyRepository.exists(aliasFor(chatId))

    fun forEncryption(chatId: Long?): ByteArray = when {
        usesOwnKey(chatId) -> require(chatId)
        usesSharedKey(chatId) -> wrappedKeyRepository.getOrCreate(CryptoKeys.CONTENT)
        else -> throw KeyUnavailableException(chatId?.let(::ownAlias) ?: CryptoKeys.CONTENT)
    }

    fun store(alias: String, key: ByteArray) {
        wrappedKeyRepository.store(alias, key)
        _changes.update { it + 1 }
    }

    fun createOwnKey(chatId: Long): ByteArray =
        wrappedKeyRepository.getOrCreate(ownAlias(chatId)).also { _changes.update { it + 1 } }

    suspend fun markOwnKey(chatId: Long) {
        if (ownDrives.add(chatId)) {
            channelDao.setOwnKey(chatId, true)
            _changes.update { it + 1 }
        }
    }

    suspend fun markSharedKey(chatId: Long) {
        if (usesOwnKey(chatId)) return
        if (sharedDrives.add(chatId)) {
            channelDao.setSharedKey(chatId)
            _changes.update { it + 1 }
        }
    }

    suspend fun encryptsUploads(chatId: Long?): Boolean {
        val prefs = settingsRepository.preferences.first()
        val channel = chatId?.let { channelDao.byId(it) }
        return channel?.encryptUploads ?: (usesOwnKey(chatId) || prefs.encryptFiles)
    }

    suspend fun keyReady(chatId: Long?): Boolean = when {
        usesOwnKey(chatId) -> exists(chatId)
        usesSharedKey(chatId) -> settingsRepository.preferences.first().keyBackupCreated
        else -> false
    }

    suspend fun shouldEncrypt(chatId: Long?): Boolean =
        encryptsUploads(chatId) && keyReady(chatId)
}
