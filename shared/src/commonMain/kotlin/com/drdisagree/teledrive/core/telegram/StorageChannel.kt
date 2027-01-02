package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.domain.model.DriveAccess

data class StorageChannel(
    val chatId: Long,
    val title: String,
    val documentCount: Int,
    val photoPath: String? = null,
    val access: DriveAccess = DriveAccess.OWNER
)
