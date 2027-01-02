package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.domain.model.DriveAccess

data class DriveAccessChange(val chatId: Long, val access: DriveAccess?)
