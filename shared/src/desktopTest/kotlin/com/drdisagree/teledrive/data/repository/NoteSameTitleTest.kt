package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.media.MediaInfo
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.testing.testDriveKeys
import com.drdisagree.teledrive.testing.unused
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NoteSameTitleTest {

    private val harness = SyncHarness()
    private val files = harness.database.fileDao()
    private val repository = FileRepositoryImpl(
        fileDao = files,
        folderDao = harness.database.folderDao(),
        publishScheduler = harness.scheduler,
        localCopyDeleter = unused(),
        telegramClient = harness.telegram,
        manifestCodec = harness.codec,
        folderPathResolver = harness.folderPaths,
        activeChannel = harness.activeChannel,
        noteStore = harness.noteStore,
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(),
        settingsRepository = harness.settings,
        fileImporter = unused(),
        mediaMetadataExtractor = object : MediaMetadataExtractor {
            override fun extract(file: File, mimeType: String) = MediaInfo(null, null, null, null)
        },
        downloadWriter = unused(),
        transferRepository = unused()
    )

    @After
    fun tearDown() = harness.close()

    @Test
    fun `a new note leaves an unsent note with the same title alone`() = runBlocking {
        val first = save(title = "todo", body = "first")
        val second = save(title = "todo", body = "second")

        assertNotEquals(first, second)
        assertNote(first, "todo.md", "first")
        assertNote(second, "todo (1).md", "second")
    }

    @Test
    fun `editing either note keeps both`() = runBlocking {
        val first = save(title = "todo", body = "first")
        val second = save(title = "todo", body = "second")

        save(title = "todo", body = "first edited", id = first)
        save(title = "todo (1)", body = "second edited", id = second)

        assertNote(first, "todo.md", "first edited")
        assertNote(second, "todo (1).md", "second edited")
    }

    @Test
    fun `renaming a note to a title in use keeps the other note`() = runBlocking {
        val first = save(title = "todo", body = "first")
        val second = save(title = "shopping", body = "second")

        save(title = "todo", body = "second edited", id = second)
        save(title = "todo", body = "second edited twice", id = second)

        assertEquals("first", read(first))
        assertEquals("second edited twice", read(second))
        assertEquals(2, noteFiles().size)
    }

    @Test
    fun `editing a note without a local copy keeps the other note`() = runBlocking {
        val first = save(title = "todo", body = "first")
        File(files.byId(first)!!.localPath!!).delete()
        files.setLocalPath(first, null)
        val second = save(title = "todo", body = "second")

        save(title = "todo", body = "first edited", id = first)

        assertEquals("first edited", read(first))
        assertEquals("second", read(second))
    }

    @Test
    fun `renaming a note moves its file`() = runBlocking {
        val id = save(title = "todo", body = "first")

        save(title = "Renamed", body = "second", id = id)
        save(title = "Renamed again", body = "third", id = id)

        assertNote(id, "Renamed again.md", "third")
        assertEquals(listOf("Renamed again.md"), noteFiles())
    }

    @Test
    fun `two notes with the longest title are both saved`() = runBlocking {
        val title = "a".repeat(LONGEST_TITLE)
        val first = save(title = title, body = "first")
        val second = save(title = title, body = "second")
        val third = save(title = title, body = "third")

        assertEquals(listOf("first", "second", "third"), listOf(first, second, third).map { read(it) })
    }

    private suspend fun save(title: String, body: String, id: String? = null): String =
        (repository.saveNote(id, null, title, body) as AppResult.Success).value

    private suspend fun read(id: String): String = (repository.readNote(id) as AppResult.Success).value

    private suspend fun assertNote(id: String, name: String, body: String) {
        assertEquals(name, files.byId(id)!!.name)
        assertEquals(body, read(id))
    }

    private fun noteFiles(): List<String> =
        File(harness.storagePaths.filesDir, "notes").list().orEmpty().toList()

    private companion object {
        const val LONGEST_TITLE = 252
    }
}
