package com.drdisagree.teledrive.desktop.update

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppImageReplacerTest {

    @Test
    fun `replaces destination atomically and keeps permissions`() {
        val dir = Files.createTempDirectory("teledrive-appimage-test").toFile()
        try {
            val dest = File(dir, "TeleDrive.AppImage").apply { writeText("old") }
            val src = File(dir, "new.AppImage").apply { writeText("new-content") }
            val perms = setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE
            )
            runCatching { Files.setPosixFilePermissions(dest.toPath(), perms) }

            val result = AppImageReplacer.replace(src, dest)

            assertTrue(result.isSuccess)
            assertEquals("new-content", dest.readText())
            runCatching {
                assertEquals(perms, Files.getPosixFilePermissions(dest.toPath()))
            }
            assertEquals(setOf("TeleDrive.AppImage", "new.AppImage"), dir.list().orEmpty().toSet())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `leaves original untouched when source is missing`() {
        val dir = Files.createTempDirectory("teledrive-appimage-fail").toFile()
        try {
            val dest = File(dir, "TeleDrive.AppImage").apply { writeText("old") }
            val missing = File(dir, "missing.AppImage")

            val result = AppImageReplacer.replace(missing, dest)

            assertTrue(result.isFailure)
            assertEquals("old", dest.readText())
            assertEquals(setOf("TeleDrive.AppImage"), dir.list().orEmpty().toSet())
        } finally {
            dir.deleteRecursively()
        }
    }
}
