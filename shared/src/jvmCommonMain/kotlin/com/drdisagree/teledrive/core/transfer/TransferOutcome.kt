package com.drdisagree.teledrive.core.transfer

sealed interface TransferOutcome {
    data object Completed : TransferOutcome
    data object Paused : TransferOutcome
    data object Canceled : TransferOutcome
    data object SourceGone : TransferOutcome
    data class RateLimited(val retryAfterSeconds: Int) : TransferOutcome
    data class Failed(
        val message: String,
        val damaged: Boolean = false
    ) : TransferOutcome
}
