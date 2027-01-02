package com.drdisagree.teledrive.domain.model

import com.drdisagree.teledrive.core.common.AppError

data class ForwardSavedResult(
    val forwarded: Int,
    val skippedEncrypted: Int = 0,
    val skippedNotUploaded: Int = 0,
    val failed: Int = 0,
    val unconfirmed: Int = 0,
    val error: AppError? = null
)
