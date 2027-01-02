package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError

internal data class ForwardPairsOutcome(
    val confirmed: Set<Pair<Long, Long>>,
    val failed: Set<Pair<Long, Long>>,
    val unconfirmed: Set<Pair<Long, Long>>,
    val error: AppError?
)
