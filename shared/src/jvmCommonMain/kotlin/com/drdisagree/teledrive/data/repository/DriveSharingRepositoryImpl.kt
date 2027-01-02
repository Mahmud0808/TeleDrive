package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.telegram.DriveMembersClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.domain.model.InviteOutcome
import com.drdisagree.teledrive.domain.repository.DriveSharingRepository
import com.drdisagree.teledrive.domain.repository.KeyBackupRepository

class DriveSharingRepositoryImpl(
    private val membersClient: DriveMembersClient,
    private val keyBackupRepository: KeyBackupRepository,
    private val driveKeys: DriveKeys
) : DriveSharingRepository {

    override suspend fun members(chatId: Long): AppResult<List<DriveMember>> = runOwned(chatId) {
        AppResult.Success(membersClient.members(chatId).sortedBy { it.name.lowercase() })
    }

    override suspend fun invite(chatId: Long, query: String): AppResult<InviteOutcome> = runOwned(chatId) {
        val user = membersClient.findUser(query)
            ?: return@runOwned AppResult.Success(InviteOutcome.NOT_FOUND)
        if (membersClient.members(chatId).any { it.userId == user.userId }) {
            return@runOwned AppResult.Success(InviteOutcome.ALREADY_ADDED)
        }

        whenReady(chatId) {
            if (membersClient.add(chatId, user.userId)) InviteOutcome.ADDED else InviteOutcome.NOT_ALLOWED
        }
    }

    override suspend fun createInviteLink(chatId: Long): AppResult<String> = runOwned(chatId) {
        whenReady(chatId) { membersClient.createInviteLink(chatId) }
    }

    override suspend fun setAccess(
        chatId: Long,
        userId: Long,
        access: DriveAccess
    ): AppResult<Unit> = runOwned(chatId) {
        membersClient.setAccess(chatId, userId, access)
        AppResult.Success(Unit)
    }

    override suspend fun remove(chatId: Long, userId: Long): AppResult<Unit> = runOwned(chatId) {
        membersClient.remove(chatId, userId)
        AppResult.Success(Unit)
    }

    private suspend fun <T> whenReady(chatId: Long, action: suspend () -> T): AppResult<T> {
        membersClient.ensureDiscoverable(chatId)

        return when (val copied = keyBackupRepository.copyIntoDrive(chatId)) {
            is AppResult.Success -> AppResult.Success(action())
            is AppResult.Failure -> copied
        }
    }

    private inline fun <T> runOwned(chatId: Long, block: () -> AppResult<T>): AppResult<T> {
        if (driveKeys.access.isGuest(chatId)) return AppResult.Failure(AppError.DriveNotOwned)

        return try {
            block()
        } catch (e: TelegramException) {
            AppResult.Failure(
                if (e.isRateLimit) {
                    AppError.RateLimited(e.retryAfterSeconds ?: 0)
                } else {
                    AppError.TelegramError(e.code, e.message)
                }
            )
        }
    }
}
