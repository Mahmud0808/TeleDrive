package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.DriveKeys

class DriveEditGuard(
    private val activeChannel: ActiveChannel,
    private val driveKeys: DriveKeys
) {

    suspend fun allowsEditing(): Boolean = allowsEditing(activeChannel.id())

    fun allowsEditing(chatId: Long?): Boolean = driveKeys.canEdit(chatId)

    suspend fun <T> edit(block: suspend () -> AppResult<T>): AppResult<T> =
        if (allowsEditing()) block() else AppResult.Failure(AppError.DriveNotEditable)
}
