package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.desktop.publish.DesktopPublishScheduler
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopBackgroundPolicy(
    settingsRepository: SettingsRepository,
    transferRepository: TransferRepository,
    publishScheduler: DesktopPublishScheduler,
    private val streamServer: LocalStreamServer
) {

    val keepRunning: Flow<Boolean> = combine(
        settingsRepository.preferences.map { it.onboardingComplete && it.autoBackupEnabled },
        transferRepository.observeActiveCount().map { it > 0 },
        publishScheduler.publishing.transformLatest { active ->
            if (active) delay(PUBLISH_START_SECONDS.seconds)
            emit(active)
        },
        streaming()
    ) { backup, transfers, publishing, streams -> backup || transfers || publishing || streams }
        .distinctUntilChanged()
        .transformLatest { needed ->
            if (!needed) delay(STOP_DELAY_SECONDS.seconds)
            emit(needed)
        }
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
        const val PUBLISH_START_SECONDS = 1
        const val STOP_DELAY_SECONDS = 2
        const val STREAM_CHECK_SECONDS = 5
        const val STREAM_IDLE_MS = 5 * 60_000L
    }
}
