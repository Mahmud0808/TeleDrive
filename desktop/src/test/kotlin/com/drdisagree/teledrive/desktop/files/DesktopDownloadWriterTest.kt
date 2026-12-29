package com.drdisagree.teledrive.desktop.files

import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DesktopDownloadWriterTest {

    private val dir = Files.createTempDirectory("download-writer").toFile()
    private val downloads = dir.resolve("downloads").apply { mkdirs() }
    private val writer = DesktopDownloadWriter(settings())

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun aDownloadKeepsItsFolderTree() {
        assertEquals(downloads.resolve("TeleDrive/Trips/2024/a.txt"), write("a.txt", "Trips/2024"))
    }

    @Test
    fun aWrittenDownloadStaysInTheDownloadFolder() {
        assertEquals(downloads.resolve("TeleDrive/__/__/victim/a.txt"), write("a.txt", "../../victim"))
        assertFalse(dir.resolve("victim").exists())
    }

    @Test
    fun aResumableDownloadStaysInTheDownloadFolder() {
        val partial = writer.openPartial("../a.txt", "text/plain", "../../victim", null)!!
        partial.append { it.write(1) }

        assertEquals(downloads.resolve("TeleDrive/__/__/victim/.._a.txt"), File(partial.finish()!!))
        assertFalse(dir.resolve("victim").exists())
    }

    private fun write(name: String, folderPath: String): File =
        File(writer.write(name, "text/plain", folderPath) { it.write(1) }!!)

    private fun settings(): SettingsRepository = object : SettingsRepository by unused() {
        override val preferences: Flow<UserPreferences> =
            flowOf(UserPreferences(downloadDirectory = downloads.path))
    }

    private fun unused(): SettingsRepository = Proxy.newProxyInstance(
        SettingsRepository::class.java.classLoader,
        arrayOf(SettingsRepository::class.java)
    ) { _, method, _ -> throw UnsupportedOperationException(method.name) } as SettingsRepository
}
