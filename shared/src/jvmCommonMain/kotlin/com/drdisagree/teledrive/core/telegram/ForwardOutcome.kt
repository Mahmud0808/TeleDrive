package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError

internal data class ForwardOutcome(
    val succeeded: Boolean,
    val error: AppError? = null
)
