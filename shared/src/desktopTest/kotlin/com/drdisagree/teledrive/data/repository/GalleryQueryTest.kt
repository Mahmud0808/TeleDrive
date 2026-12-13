package com.drdisagree.teledrive.data.repository

import androidx.paging.PagingSource
import com.drdisagree.teledrive.data.local.FileQueryBuilder
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FolderEntity
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryQueryTest {

    private val harness = SyncHarness()
    private val files = harness.database.fileDao()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `newest first puts one header before each day`() = runBlocking {
        files.upsert(photo("a", at(2026, 3, 1, 9)))
        files.upsert(photo("b", at(2026, 3, 1, 18)))
        files.upsert(photo("c", at(2026, 3, 2, 12)))
        files.upsert(photo("d", at(2026, 2, 27, 8)))

        assertEquals(
            listOf("2026-03-02", "c", "2026-03-01", "b", "a", "2026-02-27", "d"),
            rows(SortDirection.DESCENDING)
        )
    }

    @Test
    fun `oldest first still puts each header before its day`() = runBlocking {
        files.upsert(photo("a", at(2026, 3, 1, 9)))
        files.upsert(photo("b", at(2026, 3, 1, 18)))
        files.upsert(photo("c", at(2026, 3, 2, 12)))

        assertEquals(
            listOf("2026-03-01", "a", "b", "2026-03-02", "c"),
            rows(SortDirection.ASCENDING)
        )
    }

    @Test
    fun `days and their photo counts follow the display order`() = runBlocking {
        files.upsert(photo("a", at(2026, 3, 1, 9)))
        files.upsert(photo("b", at(2026, 3, 1, 18)))
        files.upsert(photo("c", at(2026, 3, 2, 12)))

        val query = FileQueryBuilder.buildGalleryDays(spec(SortDirection.DESCENDING))
        val days = files.observeGalleryDays(query).first()

        assertEquals(listOf("2026-03-02" to 1, "2026-03-01" to 2), days.map { it.day to it.count })
    }

    @Test
    fun `hidden grid album days and preview ids agree after restoring a tree`() = runBlocking {
        val folders = harness.database.folderDao()
        folders.upsert(FolderEntity("a", TEST_CHAT, null, "A", isHidden = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("b", TEST_CHAT, "a", "B", createdAt = 1, modifiedAt = 1))
        files.upsert(photo("nested", 1).copy(folderId = "b"))
        files.upsert(photo("private", 2).copy(folderId = "b", isHidden = true))
        files.upsert(photo("loose", 3).copy(isHidden = true))
        files.upsert(photo("normal", 4))
        files.upsert(photo("not-media", 5).copy(isHidden = true, category = FileCategory.AUDIO))
        files.upsert(photo("other", 6).copy(isHidden = true, chatId = TEST_CHAT + 1))
        val hidden = spec(SortDirection.DESCENDING).copy(hiddenOnly = true, showHidden = true)
        assertEquals(emptyList<String>(), files.idList(FileQueryBuilder.buildIds(hidden.copy(chatId = null))))
        val album = hidden.copy(folderId = "b", filterByFolder = true)
        val albums = files.observeMediaAlbums(FileQueryBuilder.buildHiddenAlbums(TEST_CHAT, FileSortField.DATE_TAKEN, SortDirection.DESCENDING))
        suspend fun ids(query: FileQuerySpec) = files.idList(FileQueryBuilder.buildIds(query))
        assertEquals(listOf("loose", "private", "nested"), ids(hidden))
        assertEquals(listOf("private", "nested"), ids(album))
        assertEquals(listOf("normal"), ids(spec(SortDirection.DESCENDING)))
        assertEquals(listOf(1, 2), albums.first().map { it.itemCount })
        assertEquals(listOf("loose", "private"), albums.first().map { it.coverFileId })
        val days = files.observeGalleryDays(FileQueryBuilder.buildGalleryDays(hidden))
        assertEquals(3, days.first().sumOf { it.count })
        folders.setHidden("a", false, 10)
        assertEquals(listOf("private"), ids(album))
        assertEquals(listOf(1, 1), albums.first().map { it.itemCount })
        assertEquals(listOf("normal", "nested"), ids(spec(SortDirection.DESCENDING)))
        files.setHidden(listOf("private"), false)
        assertEquals(emptyList<String>(), ids(album))
        assertEquals(listOf("loose"), albums.first().map { it.coverFileId })
        assertEquals(1, days.first().sumOf { it.count })
    }

    @Test
    fun `archived gallery flattens archived trees and keeps hidden out`() = runBlocking {
        val folders = harness.database.folderDao()
        folders.upsert(FolderEntity("a", TEST_CHAT, null, "A", isArchived = true, createdAt = 1, modifiedAt = 1))
        files.upsert(photo("nested", 1).copy(folderId = "a"))
        files.upsert(photo("loose", 2).copy(isArchived = true))
        files.upsert(photo("secret", 3).copy(isArchived = true, isHidden = true))
        files.upsert(photo("normal", 4))
        val archived = spec(SortDirection.DESCENDING).copy(archivedOnly = true, showArchived = true)
        val albums = files.observeMediaAlbums(FileQueryBuilder.buildArchivedAlbums(TEST_CHAT, FileSortField.DATE_TAKEN, SortDirection.DESCENDING)).first()
        assertEquals(listOf("loose", "nested"), files.idList(FileQueryBuilder.buildIds(archived)))
        assertEquals(listOf("loose", "nested"), albums.map { it.coverFileId })
        assertEquals(listOf("normal"), files.idList(FileQueryBuilder.buildIds(spec(SortDirection.DESCENDING))))
    }

    @Test
    fun `normal views skip hidden trees and other drives`() = runBlocking {
        val folders = harness.database.folderDao()
        folders.upsert(FolderEntity("secret", TEST_CHAT, null, "Secret", isHidden = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("child", TEST_CHAT, "secret", "Child", isFavorite = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("vault", TEST_CHAT, null, "Vault", isArchived = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("old", TEST_CHAT, "vault", "Old", createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("mixed", TEST_CHAT, null, "Mixed", isFavorite = true, createdAt = 1, modifiedAt = 1))
        files.upsert(photo("nested", 5).copy(folderId = "child"))
        files.upsert(photo("stored", 4).copy(folderId = "old"))
        files.upsert(photo("hidden", 3).copy(folderId = "mixed", isHidden = true))
        files.upsert(photo("visible", 2).copy(folderId = "mixed"))
        files.upsert(photo("other", 9).copy(chatId = TEST_CHAT + 1))
        files.upsert(photo("loose", 1))
        val recent = files.observeRecent(2, TEST_CHAT)
        val albums = files.observeMediaAlbums(FileQueryBuilder.buildAlbums(TEST_CHAT, FileSortField.DATE_TAKEN, SortDirection.DESCENDING))
        val matches = folders.observeMatchingWithCountsScoped("%", TEST_CHAT, false, false, 10)
        assertEquals(listOf("visible", "loose"), recent.first().map { it.id })
        assertEquals(listOf("visible", "loose"), albums.first().map { it.coverFileId })
        assertEquals(listOf("mixed"), folders.observeFavorites(TEST_CHAT).first().map { it.folder.id })
        assertEquals(listOf("mixed"), matches.first().map { it.folder.id })
        folders.setHidden("secret", false, 9)
        assertEquals("nested", recent.first().first().id)
        assertEquals(3, albums.first().size)
        assertEquals(listOf("child", "mixed"), folders.observeFavorites(TEST_CHAT).first().map { it.folder.id })
    }

    @Test
    fun `favorites album counts favorite media in any folder`() = runBlocking {
        val folders = harness.database.folderDao()
        val album = files.observeMediaAlbums(FileQueryBuilder.buildFavoritesAlbum(TEST_CHAT, FileSortField.DATE_TAKEN))
        assertEquals(emptyList<Int>(), album.first().map { it.itemCount })
        folders.upsert(FolderEntity("starred", TEST_CHAT, null, "Starred", isFavorite = true, createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("secret", TEST_CHAT, null, "Secret", isHidden = true, createdAt = 1, modifiedAt = 1))
        files.upsert(photo("inside", 1).copy(folderId = "starred", isFavorite = true))
        files.upsert(photo("loose", 2).copy(isFavorite = true))
        files.upsert(photo("private", 3).copy(folderId = "secret", isFavorite = true))
        files.upsert(photo("plain", 4))
        val favorites = spec(SortDirection.DESCENDING).copy(favoritesOnly = true)
        assertEquals(listOf(2 to "loose"), album.first().map { it.itemCount to it.coverFileId })
        assertEquals(listOf("loose", "inside"), files.idList(FileQueryBuilder.buildIds(favorites)))
    }

    @Test
    fun `albums sort by name with loose media last`() = runBlocking {
        val folders = harness.database.folderDao()
        folders.upsert(FolderEntity("b", TEST_CHAT, null, "beach", createdAt = 1, modifiedAt = 1))
        folders.upsert(FolderEntity("a", TEST_CHAT, null, "Alps", createdAt = 1, modifiedAt = 1))
        files.upsert(photo("one", 3).copy(folderId = "b"))
        files.upsert(photo("two", 2).copy(folderId = "a"))
        files.upsert(photo("three", 4))
        suspend fun order(field: FileSortField, direction: SortDirection) = files
            .observeMediaAlbums(FileQueryBuilder.buildAlbums(TEST_CHAT, field, direction)).first()
            .map { it.folderId }
        assertEquals(listOf("a", "b", null), order(FileSortField.NAME, SortDirection.ASCENDING))
        assertEquals(listOf("b", "a", null), order(FileSortField.NAME, SortDirection.DESCENDING))
        assertEquals(listOf("a", "b", null), order(FileSortField.DATE_TAKEN, SortDirection.ASCENDING))
        assertEquals(listOf(null, "b", "a"), order(FileSortField.DATE_TAKEN, SortDirection.DESCENDING))
    }

    private fun spec(direction: SortDirection) = FileQuerySpec(
        categories = listOf(FileCategory.IMAGE),
        sortField = FileSortField.DATE_TAKEN,
        sortDirection = direction,
        chatId = TEST_CHAT
    )

    private suspend fun rows(direction: SortDirection): List<String> {
        val spec = FileQuerySpec(
            categories = listOf(FileCategory.IMAGE),
            sortField = FileSortField.DATE_TAKEN,
            sortDirection = direction,
            chatId = TEST_CHAT
        )
        val result = files.galleryPagingSource(FileQueryBuilder.buildGallery(spec))
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 50, placeholdersEnabled = true))
        val page = result as PagingSource.LoadResult.Page
        assertEquals(0, page.itemsAfter)
        return page.data.map { row -> row.file?.id ?: row.day }
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int): Long =
        LocalDateTime.of(year, month, day, hour, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun photo(id: String, takenAt: Long) = FileEntity(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = 10,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = null,
        chatId = TEST_CHAT,
        messageId = null,
        remoteFileId = null,
        remoteUniqueId = null,
        backupState = BackupState.NONE,
        createdAt = takenAt,
        modifiedAt = takenAt,
        addedAt = takenAt
    )
}
