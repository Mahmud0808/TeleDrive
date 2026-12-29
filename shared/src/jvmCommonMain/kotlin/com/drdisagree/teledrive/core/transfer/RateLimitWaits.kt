package com.drdisagree.teledrive.core.transfer

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RateLimitWaits {

    private val waits = MutableStateFlow<Map<String, ComparableTimeMark>>(emptyMap())

    val resumeTimes: StateFlow<Map<String, ComparableTimeMark>> = waits.asStateFlow()

    suspend fun during(transferId: String, seconds: Int, wait: suspend () -> Unit) {
        waits.update { it + (transferId to TimeSource.Monotonic.markNow() + seconds.seconds) }

        try {
            wait()
        } finally {
            waits.update { it - transferId }
        }
    }
}
