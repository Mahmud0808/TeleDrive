package com.drdisagree.teledrive.core.media

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class GradualArrival(private val store: SparseStore, private val onArrival: suspend () -> Unit) {

    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile
    private var running: Job? = null

    val isRunning: Boolean get() = running?.isActive == true

    fun start(range: LongRange) {
        running?.cancel()
        running = scope.launch {
            var from = range.first
            while (from <= range.last) {
                delay(1.milliseconds)
                val piece = from..minOf(from + STEP - 1, range.last)
                store.add(piece) { isActive }
                from = piece.last + 1
                onArrival()
            }
        }
    }

    fun stop() {
        running?.cancel()
    }

    private companion object {
        const val STEP = 4L * 1024 * 1024
    }
}
