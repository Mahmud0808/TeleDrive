package com.drdisagree.teledrive.domain.model

import com.drdisagree.teledrive.core.common.AppError

data class PendingUploads(
    val queued: Int,
    val removed: Int = 0,
    val unavailable: Int = 0,
    val rejection: AppError? = null
)
