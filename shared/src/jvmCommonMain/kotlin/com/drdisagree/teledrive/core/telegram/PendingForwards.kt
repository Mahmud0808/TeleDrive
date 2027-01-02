package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Tracks pending forward sends across an updates flow so events arriving before
 * ForwardMessages returns are never lost.
 */
class PendingForwards(private val timeoutMs: Long) {

    private val outcomes = ConcurrentHashMap<Long, ForwardOutcome>()
    private val changed = Channel<Unit>(Channel.CONFLATED)

    fun recordSuccess(oldMessageId: Long) {
        outcomes[oldMessageId] = ForwardOutcome(succeeded = true)
        changed.trySend(Unit)
    }

    fun recordFailure(oldMessageId: Long, error: AppError) {
        outcomes[oldMessageId] = ForwardOutcome(succeeded = false, error = error)
        changed.trySend(Unit)
    }

    suspend fun await(pendingToSource: Map<Long, Long>): ForwardBatchResult {
        val confirmed = mutableSetOf<Long>()
        val failed = mutableSetOf<Long>()
        val remaining = pendingToSource.keys.toMutableSet()
        var firstError: AppError? = null

        if (remaining.isNotEmpty()) {
            withTimeoutOrNull(timeoutMs) {
                while (remaining.isNotEmpty()) {
                    firstError = drain(remaining, pendingToSource, confirmed, failed) ?: firstError
                    if (remaining.isNotEmpty()) changed.receive()
                }
            }
        }

        val unconfirmed = remaining.mapNotNullTo(mutableSetOf()) { pendingToSource[it] }
        return ForwardBatchResult(
            confirmed = confirmed,
            failed = failed,
            unconfirmed = unconfirmed,
            error = firstError
        )
    }

    private fun drain(
        remaining: MutableSet<Long>,
        pendingToSource: Map<Long, Long>,
        confirmed: MutableSet<Long>,
        failed: MutableSet<Long>
    ): AppError? {
        var firstError: AppError? = null
        val ready = remaining.mapNotNull { pendingId ->
            outcomes[pendingId]?.let { pendingId to it }
        }
        ready.forEach { (pendingId, outcome) ->
            remaining.remove(pendingId)
            val sourceId = pendingToSource[pendingId]
            if (sourceId != null) {
                if (outcome.succeeded) {
                    confirmed += sourceId
                } else {
                    failed += sourceId
                    if (firstError == null) firstError = outcome.error
                }
            }
        }
        return firstError
    }
}
