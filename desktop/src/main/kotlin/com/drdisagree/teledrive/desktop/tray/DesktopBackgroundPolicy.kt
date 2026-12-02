package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class DesktopBackgroundPolicy(
    settingsRepository: SettingsRepository,
    transferRepository: TransferRepository,
    private val streamServer: LocalStreamServer
) {

    val keepRunning: Flow<Boolean> = combine(
        settingsRepository.preferences.map { it.onboardingComplete && it.autoBackupEnabled },
        transferRepository.observeActiveCount().map { it > 0 },
        streaming()
    ) { backup, transfers, streams -> backup || transfers || streams }
        .distinctUntilChanged()

    private fun streaming(): Flow<Boolean> = flow {
        while (true) {
            emit(streamActive())
            delay(STREAM_CHECK_SECONDS.seconds)
        }
    }.distinctUntilChanged()

    private fun streamActive(): Boolean {
        if (!streamServer.isServing) return false
        val idleFor = System.currentTimeMillis() - streamServer.lastActivityAt
        return streamServer.isBusy || idleFor < STREAM_IDLE_MS
    }

    private companion object {
        const val STREAM_CHECK_SECONDS = 5
        const val STREAM_IDLE_MS = 5 * 60_000L
    }
}
