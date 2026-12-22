package com.drdisagree.teledrive.desktop

import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class InstanceSignal(directory: File) {

    private val request = File(directory, REQUEST_FILE)

    fun requestShow(): Boolean {
        runCatching { request.writeText(System.currentTimeMillis().toString()) }
            .onFailure { return false }

        val deadline = System.currentTimeMillis() + ANSWER_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (!request.exists()) return true
            Thread.sleep(POLL_MS)
        }

        request.delete()
        return false
    }

    fun showRequests(): Flow<Unit> = flow {
        request.delete()

        while (true) {
            if (request.exists() && request.delete()) emit(Unit)
            delay(POLL_MS.milliseconds)
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val REQUEST_FILE = "show.request"
        const val POLL_MS = 500L
        const val ANSWER_TIMEOUT_MS = 3_000L
    }
}
