package com.drdisagree.teledrive.desktop

import java.io.File
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleInstanceLockTest {

    private val directory = Files.createTempDirectory("teledrive-lock").toFile()

    @Test
    fun `the lock stays held after memory is cleaned up`() {
        assertTrue(SingleInstanceLock(directory).acquire())

        repeat(CLEANUPS) {
            System.gc()
            Thread.sleep(CLEANUP_WAIT_MS)
        }

        FileChannel.open(File(directory, "app.lock").toPath(), StandardOpenOption.WRITE).use { second ->
            assertThrows(OverlappingFileLockException::class.java) { second.tryLock() }
        }
    }

    private companion object {
        const val CLEANUPS = 3
        const val CLEANUP_WAIT_MS = 300L
    }
}
