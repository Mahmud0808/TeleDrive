package com.drdisagree.teledrive.core.media

import java.io.IOException

internal class StreamLease(
    private val streamedFiles: StreamedFiles,
    private val session: StreamSession? = null
) {

    private val held = mutableListOf<StreamedFile>()
    private var closed = false

    suspend fun open(remoteFileId: String): StreamedFile {
        val file = streamedFiles.open(remoteFileId)
        val accepted = synchronized(held) {
            if (!closed) held += file
            !closed
        }
        if (accepted) {
            session?.keep(file)
            return file
        }

        streamedFiles.close(file)
        throw IOException("Stream is closed")
    }

    fun close(file: StreamedFile) {
        val owned = synchronized(held) { held.remove(file) }
        if (owned) streamedFiles.close(file)
    }

    fun closeAll() {
        val remaining = synchronized(held) {
            closed = true
            held.toList().also { held.clear() }
        }

        remaining.forEach(streamedFiles::close)
    }
}
