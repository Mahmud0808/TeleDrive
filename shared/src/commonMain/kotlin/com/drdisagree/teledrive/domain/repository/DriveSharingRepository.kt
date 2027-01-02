package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.domain.model.InviteOutcome

interface DriveSharingRepository {

    suspend fun members(chatId: Long): AppResult<List<DriveMember>>

    suspend fun invite(chatId: Long, query: String): AppResult<InviteOutcome>

    suspend fun createInviteLink(chatId: Long): AppResult<String>

    suspend fun setAccess(chatId: Long, userId: Long, access: DriveAccess): AppResult<Unit>

    suspend fun remove(chatId: Long, userId: Long): AppResult<Unit>
}
