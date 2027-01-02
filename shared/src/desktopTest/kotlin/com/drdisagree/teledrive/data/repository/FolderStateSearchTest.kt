package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.telegram.RemoteDocument
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderStateSearchTest {

    private val harness = SyncHarness()
    private val telegram = harness.telegram
    private val pagesRead = mutableListOf<Long>()

    init {
        telegram.onFetch = { pagesRead += it }
    }

    @After
    fun cleanUp() = harness.close()

    private fun publishFolder(messageId: Long) = telegram.publishFolderState(
        RemoteFolderState(
            folders = listOf(RemoteFolderEntry(id = "trips", name = "Trips", createdAt = 1, modifiedAt = 1))
        ),
        messageId
    )

    private fun addFiles(count: Int) {
        telegram.documents = (1..count).map { number ->
            RemoteDocument(
                chatId = TEST_CHAT,
                messageId = FIRST_FILE + number,
                remoteFileId = "file-$number",
                uniqueFileId = "file-$number",
                fileName = "$number.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 1,
                caption = "",
                dateSeconds = 1
            )
        }
    }

    private suspend fun folderNames(): List<String> {
        harness.folderState.pull()
        return harness.database.folderDao().allFolders(TEST_CHAT).map { it.name }
    }

    @Test
    fun `folders buried under many files are found in one search`() = runBlocking {
        publishFolder(BEFORE_FILES)
        addFiles(MANY_FILES)

        assertEquals(listOf("Trips"), folderNames())
        assertEquals(1, pagesRead.size)
    }

    @Test
    fun `folders the search misses are still found`() = runBlocking {
        telegram.searchFindsTags = false
        publishFolder(BEFORE_FILES)
        addFiles(MANY_FILES)

        assertEquals(listOf("Trips"), folderNames())
    }

    @Test
    fun `a failing search does not lose the folders`() = runBlocking {
        telegram.onSearch = { throw TelegramException(SERVER_ERROR, "search failed") }
        publishFolder(BEFORE_FILES)
        addFiles(MANY_FILES)

        assertEquals(listOf("Trips"), folderNames())
    }

    @Test
    fun `recent folders need no search`() = runBlocking {
        var searches = 0
        telegram.onSearch = { searches++ }
        addFiles(MANY_FILES)
        publishFolder(AFTER_FILES)

        assertEquals(listOf("Trips"), folderNames())
        assertEquals(0, searches)
    }

    @Test
    fun `a drive without folders stays empty`() = runBlocking {
        addFiles(MANY_FILES)

        assertTrue(folderNames().isEmpty())
    }

    private companion object {
        const val BEFORE_FILES = 1L
        const val FIRST_FILE = 1_000L
        const val MANY_FILES = 1_000
        const val AFTER_FILES = 1_000_000L
        const val SERVER_ERROR = 500
    }
}
