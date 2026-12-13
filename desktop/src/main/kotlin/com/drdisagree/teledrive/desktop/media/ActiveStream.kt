package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.media.MediaByteSource
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex

internal class ActiveStream(
    val source: MediaByteSource,
    val mimeType: String,
    val token: String
) {
    val readLock = Mutex()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var closed = false

    fun shutdown() {
        closed = true
        scope.cancel()
        closer.execute { runCatching { source.close() } }
    }

    private companion object {
        val closer: ExecutorService = Executors.newSingleThreadExecutor { task ->
            Thread(task, "media-stream-close").apply { isDaemon = true }
        }
    }
}
