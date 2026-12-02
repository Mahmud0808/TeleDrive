package com.drdisagree.teledrive.core.media

import kotlinx.coroutines.sync.Mutex

class LocalStream(val source: MediaByteSource, val mimeType: String) {

    val lock = Mutex()

    @Volatile
    var closed = false
        private set

    fun close() {
        closed = true
        runCatching { source.close() }
    }
}
