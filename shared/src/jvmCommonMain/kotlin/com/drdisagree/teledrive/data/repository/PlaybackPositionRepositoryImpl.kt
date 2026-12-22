package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.PlaybackPositionDao
import com.drdisagree.teledrive.data.local.entity.PlaybackPositionEntity
import com.drdisagree.teledrive.domain.repository.PlaybackPositionRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlaybackPositionRepositoryImpl(
    private val dao: PlaybackPositionDao,
    private val settingsRepository: SettingsRepository
) : PlaybackPositionRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun resumePosition(fileId: String): Long {
        if (!settingsRepository.preferences.first().resumePlayback) return 0
        return dao.positionOf(fileId) ?: 0
    }

    override fun save(fileId: String, positionMs: Long, durationMs: Long) {
        scope.launch {
            val worthKeeping = durationMs >= MIN_DURATION_MS &&
                    positionMs >= MIN_POSITION_MS &&
                    positionMs < durationMs * FINISHED_FRACTION

            if (worthKeeping) {
                dao.upsert(PlaybackPositionEntity(fileId, positionMs, System.currentTimeMillis()))
            } else {
                dao.delete(fileId)
            }
        }
    }

    private companion object {
        const val MIN_DURATION_MS = 60_000L
        const val MIN_POSITION_MS = 5_000L
        const val FINISHED_FRACTION = 0.95
    }
}
