package com.drdisagree.teledrive.core.crypto

import com.drdisagree.teledrive.data.local.dao.StorageChannelDao
import com.drdisagree.teledrive.domain.model.DriveAccess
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

    val access = DriveAccessRegistry(channelDao)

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
        if (chatId != null && (usesOwnKey(chatId) || access.isGuest(chatId))) {
            ownAlias(chatId)
        } else {
            CryptoKeys.CONTENT
        }

    fun ownAlias(chatId: Long): String = "${CryptoKeys.CONTENT}-$chatId"

    fun get(chatId: Long?): ByteArray? = wrappedKeyRepository.get(aliasFor(chatId))

    fun sharedKey(chatId: Long? = null): ByteArray? = wrappedKeyRepository.get(sharedAlias(chatId))

    fun ownKey(chatId: Long): ByteArray? = wrappedKeyRepository.get(ownAlias(chatId))

    fun hasSharedKey(chatId: Long? = null): Boolean = wrappedKeyRepository.exists(sharedAlias(chatId))

    fun hasOwnKey(chatId: Long): Boolean = wrappedKeyRepository.exists(ownAlias(chatId))

    fun require(chatId: Long?): ByteArray =
        get(chatId) ?: throw KeyUnavailableException(aliasFor(chatId))

    fun exists(chatId: Long?): Boolean = wrappedKeyRepository.exists(aliasFor(chatId))

    fun forEncryption(chatId: Long?): ByteArray = when {
        usesOwnKey(chatId) -> require(chatId)
        access.isGuest(chatId) -> require(chatId)
        usesSharedKey(chatId) -> wrappedKeyRepository.getOrCreate(CryptoKeys.CONTENT)
        else -> throw KeyUnavailableException(chatId?.let(::ownAlias) ?: CryptoKeys.CONTENT)
    }

    private fun sharedAlias(chatId: Long?): String =
        if (chatId != null && access.isGuest(chatId)) ownAlias(chatId) else CryptoKeys.CONTENT

    fun isLocked(chatId: Long?): Boolean =
        (usesOwnKey(chatId) || usesSharedKey(chatId)) && !exists(chatId)

    fun canEdit(chatId: Long?): Boolean = when (access.of(chatId)) {
        DriveAccess.OWNER -> true
        DriveAccess.EDIT -> !isLocked(chatId)
        DriveAccess.VIEW -> false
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
        if (access.isGuest(chatId)) return usesOwnKey(chatId) || usesSharedKey(chatId)

        return channel?.encryptUploads ?: (usesOwnKey(chatId) || prefs.encryptFiles)
    }

    suspend fun keyReady(chatId: Long?): Boolean = when {
        usesOwnKey(chatId) || (access.isGuest(chatId) && usesSharedKey(chatId)) -> exists(chatId)
        usesSharedKey(chatId) -> settingsRepository.preferences.first().keyBackupCreated
        else -> false
    }

    suspend fun shouldEncrypt(chatId: Long?): Boolean =
        encryptsUploads(chatId) && keyReady(chatId)
}
