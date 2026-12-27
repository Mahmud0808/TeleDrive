package com.drdisagree.teledrive.core.files

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.media.hasLocalCopy
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CacheTrimmer(
    private val telegramClient: TelegramClient,
    private val cacheRepository: CacheRepository,
    private val settingsRepository: SettingsRepository,
    private val storageInspector: StorageInspector
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    suspend fun makeRoom() {
        if (storageInspector.isLow()) {
            mutex.withLock { trim() }
        } else if (!mutex.isLocked) {
            scope.launch { mutex.withLock { trim() } }
        }
    }

    suspend fun makeRoomFor(remoteFileIds: List<String>) {
        val stored = runCatchingCancellable {
            remoteFileIds.all { telegramClient.resolveFile(it).hasLocalCopy }
        }.getOrDefault(false)

        if (!stored) makeRoom()
    }

    private suspend fun trim() {
        val limitMb = settingsRepository.preferences.first().maxCacheSizeMb
        runCatchingCancellable { cacheRepository.enforceLimit(limitMb.toLong() * BYTES_PER_MB) }
            .onFailure { SafeLog.w(TAG, "Trimming the cache failed", it) }
    }

    private companion object {
        const val TAG = "CacheTrimmer"
        const val BYTES_PER_MB = 1024 * 1024
    }
}
