package com.drdisagree.teledrive.desktop.update

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

object AppImageReplacer {

    fun replace(source: File, destination: File): Result<Unit> = runCatching {
        val destPath = destination.toPath()
        val srcPath = source.toPath()
        require(Files.isRegularFile(srcPath)) { "Update source is missing" }
        require(Files.isRegularFile(destPath)) { "Current AppImage is missing" }

        val parent = destination.parentFile ?: error("AppImage has no parent directory")
        val permissions = runCatching { Files.getPosixFilePermissions(destPath) }.getOrNull()
        val tempPath = Files.createTempFile(parent.toPath(), ".teledrive-update-", ".tmp")

        try {
            Files.copy(srcPath, tempPath, StandardCopyOption.REPLACE_EXISTING)
            if (permissions != null) {
                Files.setPosixFilePermissions(tempPath, permissions)
            }
            Files.move(
                tempPath,
                destPath,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (e: IOException) {
            runCatching { Files.deleteIfExists(tempPath) }
            throw e
        } catch (e: SecurityException) {
            runCatching { Files.deleteIfExists(tempPath) }
            throw e
        } catch (e: UnsupportedOperationException) {
            runCatching { Files.deleteIfExists(tempPath) }
            throw e
        }
    }
}
