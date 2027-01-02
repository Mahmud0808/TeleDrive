package com.drdisagree.teledrive.desktop

import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Two instances sharing the database and TDLib session deadlock; the lock releases with the
 * process, even after a crash.
 */
class SingleInstanceLock(private val directory: File) {

    fun acquire(): Boolean = runCatching {
        directory.mkdirs()

        val opened = FileChannel.open(
            File(directory, LOCK_FILE).toPath(),
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE
        )
        val lock = opened.tryLock()

        if (lock == null) {
            opened.close()
            false
        } else {
            held += opened
            true
        }
    }.getOrDefault(true)

    private companion object {
        const val LOCK_FILE = "app.lock"
        val held = CopyOnWriteArrayList<FileChannel>()
    }
}
