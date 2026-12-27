package com.drdisagree.teledrive.core.media

class StreamSession(private val streamedFiles: StreamedFiles) : AutoCloseable {

    private var kept: StreamedFile? = null
    private var closed = false

    internal fun keep(file: StreamedFile) {
        val previous = synchronized(this) {
            if (closed || kept === file) return

            streamedFiles.retain(file)
            kept.also { kept = file }
        }

        previous?.let(streamedFiles::close)
    }

    override fun close() {
        val last = synchronized(this) {
            closed = true
            kept.also { kept = null }
        }

        last?.let(streamedFiles::close)
    }
}
