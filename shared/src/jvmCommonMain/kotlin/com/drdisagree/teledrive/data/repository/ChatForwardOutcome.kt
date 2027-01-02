package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError

internal data class ChatForwardOutcome(
    val confirmed: Set<Long>,
    val failed: Set<Long>,
    val unconfirmed: Set<Long>,
    val error: AppError?,
    val stopAll: Boolean
)
