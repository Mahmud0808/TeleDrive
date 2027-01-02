package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError

/** Per-message outcomes for one forward batch (at most 100 messages, one source chat). */
data class ForwardBatchResult(
    val confirmed: Set<Long> = emptySet(),
    val failed: Set<Long> = emptySet(),
    val unconfirmed: Set<Long> = emptySet(),
    val error: AppError? = null
)
