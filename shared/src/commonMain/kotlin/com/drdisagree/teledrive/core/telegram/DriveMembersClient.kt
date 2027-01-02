package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember

interface DriveMembersClient {

    suspend fun members(chatId: Long): List<DriveMember>

    suspend fun findUser(query: String): DriveMember?

    suspend fun add(chatId: Long, userId: Long): Boolean

    suspend fun setAccess(chatId: Long, userId: Long, access: DriveAccess)

    suspend fun remove(chatId: Long, userId: Long)

    suspend fun createInviteLink(chatId: Long): String

    suspend fun ensureDiscoverable(chatId: Long)
}
