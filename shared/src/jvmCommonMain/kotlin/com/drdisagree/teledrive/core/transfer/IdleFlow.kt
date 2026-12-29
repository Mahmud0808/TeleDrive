package com.drdisagree.teledrive.core.transfer

import kotlin.time.Duration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ChannelResult
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A dead connection stops emitting without an error, which would leave the row RUNNING forever.
 */
internal fun <T> Flow<T>.failWhenIdle(
    timeout: Duration,
    isHeld: () -> Boolean,
    stalled: () -> Throwable
): Flow<T> = channelFlow {
    val relay = Channel<T>(Channel.BUFFERED)
    launch {
        val ended = runCatching { collect { relay.send(it) } }
        relay.close(ended.exceptionOrNull())
    }

    while (true) {
        val received = relay.receiveWithin(timeout, isHeld) ?: throw stalled()
        received.exceptionOrNull()?.let { throw it }
        if (received.isClosed) break
        send(received.getOrThrow())
    }
}

private suspend fun <T> ReceiveChannel<T>.receiveWithin(
    timeout: Duration,
    isHeld: () -> Boolean
): ChannelResult<T>? {
    var received: ChannelResult<T>?
    do {
        received = withTimeoutOrNull(timeout) { receiveCatching() }
    } while (received == null && isHeld())

    return received
}
