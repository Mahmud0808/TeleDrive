package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.presentation.components.FolderSearchHit
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPickerSearchTest {

    @Test
    fun `blank query returns empty without calling repository`() = runTest {
        var calls = 0
        val repository = object : FileRepository by unused() {
            override fun searchFolders(
                nameQuery: String,
                showHidden: Boolean,
                showArchived: Boolean,
                underFolderId: String?
            ): Flow<List<DriveFolder>> {
                calls++
                return flowOf(emptyList())
            }
        }

        val search = FolderPickerSearch(repository)

        assertTrue(search.search("").isEmpty())
        assertTrue(search.search("   ").isEmpty())
        assertEquals(0, calls)
    }

    @Test
    fun `trims query and searches hidden and archived folders`() = runTest {
        var receivedQuery: String? = null
        var receivedHidden: Boolean? = null
        var receivedArchived: Boolean? = null
        val target = folder("target", "Trips", parentId = null)
        val repository = fakeRepository(
            matches = listOf(target),
            paths = mapOf("target" to listOf(target)),
            onSearch = { query, hidden, archived ->
                receivedQuery = query
                receivedHidden = hidden
                receivedArchived = archived
            }
        )

        val hits = FolderPickerSearch(repository).search("  Trips  ")

        assertEquals("Trips", receivedQuery)
        assertEquals(true, receivedHidden)
        assertEquals(true, receivedArchived)
        assertEquals(listOf("target"), hits.map { it.folder.id })
        assertEquals("", hits.single().parentPath)
    }

    @Test
    fun `drops excluded folder and all descendants while keeping siblings`() = runTest {
        val moving = folder("moving", "Work", parentId = null)
        val child = folder("child", "Docs", parentId = "moving")
        val grandchild = folder("grand", "Docs", parentId = "child")
        val siblingRoot = folder("other", "Personal", parentId = null)
        val siblingDocs = folder("siblingDocs", "Docs", parentId = "other")

        val repository = fakeRepository(
            matches = listOf(moving, child, grandchild, siblingDocs),
            paths = mapOf(
                "moving" to listOf(moving),
                "child" to listOf(moving, child),
                "grand" to listOf(moving, child, grandchild),
                "siblingDocs" to listOf(siblingRoot, siblingDocs)
            )
        )

        val hits = FolderPickerSearch(repository).search(
            query = "Docs",
            excludedFolderIds = setOf("moving")
        )

        assertEquals(listOf("siblingDocs"), hits.map { it.folder.id })
        assertEquals("Personal", hits.single().parentPath)
        assertEquals(listOf(siblingRoot, siblingDocs), hits.single().path)
    }

    @Test
    fun `drops trashed folders and folders under trashed ancestors`() = runTest {
        val trashedRoot = folder("trashedRoot", "Old", parentId = null, trashedAt = 1L)
        val underTrashed = folder("underTrashed", "Photos", parentId = "trashedRoot")
        val trashedLeaf = folder("trashedLeaf", "Photos", parentId = null, trashedAt = 2L)
        val liveParent = folder("liveParent", "2026", parentId = null)
        val liveLeaf = folder("liveLeaf", "Photos", parentId = "liveParent")

        val repository = fakeRepository(
            matches = listOf(underTrashed, trashedLeaf, liveLeaf),
            paths = mapOf(
                "underTrashed" to listOf(trashedRoot, underTrashed),
                "trashedLeaf" to listOf(trashedLeaf),
                "liveLeaf" to listOf(liveParent, liveLeaf)
            )
        )

        val hits = FolderPickerSearch(repository).search("Photos")

        assertEquals(listOf("liveLeaf"), hits.map { it.folder.id })
        assertEquals("2026", hits.single().parentPath)
    }

    @Test
    fun `drops hits with empty, mismatched or truncated paths`() = runTest {
        val emptyPath = folder("empty", "Notes", parentId = null)
        val wrongLeaf = folder("wrongLeaf", "Notes", parentId = null)
        val otherRoot = folder("otherRoot", "Other", parentId = null)
        val truncated = folder("truncated", "Notes", parentId = "deepParent")
        val truncatedParent = folder("deepParent", "Parent", parentId = "hiddenAncestor")
        val root = folder("root", "Root", parentId = null)
        val valid = folder("valid", "Notes", parentId = "root")

        val repository = fakeRepository(
            matches = listOf(emptyPath, wrongLeaf, truncated, valid),
            paths = mapOf(
                "empty" to emptyList(),
                "wrongLeaf" to listOf(otherRoot),
                "truncated" to listOf(truncatedParent, truncated),
                "valid" to listOf(root, valid)
            )
        )

        val hits = FolderPickerSearch(repository).search("Notes")

        assertEquals(listOf("valid"), hits.map { it.folder.id })
    }

    @Test
    fun `cachePath populates names and parent links for the full chain`() {
        val root = folder("root", "Work", parentId = null)
        val year = folder("year", "2026", parentId = "root")
        val leaf = folder("leaf", "Trips", parentId = "year")
        val names = mutableMapOf<String, String>()
        val parents = mutableMapOf<String, String?>()

        cachePath(FolderSearchHit(leaf, listOf(root, year, leaf)), names, parents)

        assertEquals(mapOf("root" to "Work", "year" to "2026", "leaf" to "Trips"), names)
        assertNull(parents["root"])
        assertEquals("root", parents["year"])
        assertEquals("year", parents["leaf"])
    }

    @Test
    fun `trailing space keeps results and loading state unchanged`() {
        val hitFolder = folder("work", "Work", parentId = null)
        val state = FolderPickerSearchState().apply {
            searching = true
            query = "Work"
            results = listOf(FolderSearchHit(hitFolder, listOf(hitFolder)))
            loading = false
        }

        state.onQueryChange("Work ")

        assertEquals("Work ", state.query)
        assertEquals(listOf("work"), state.results.map { it.folder.id })
        assertEquals(false, state.loading)
    }

    private fun fakeRepository(
        matches: List<DriveFolder>,
        paths: Map<String, List<DriveFolder>>,
        onSearch: (String, Boolean, Boolean) -> Unit = { _, _, _ -> }
    ): FileRepository = object : FileRepository by unused() {
        override fun searchFolders(
            nameQuery: String,
            showHidden: Boolean,
            showArchived: Boolean,
            underFolderId: String?
        ): Flow<List<DriveFolder>> {
            onSearch(nameQuery, showHidden, showArchived)
            return flowOf(matches)
        }

        override fun observeFolderPath(id: String): Flow<List<DriveFolder>> =
            flowOf(paths[id].orEmpty())
    }

    private fun folder(
        id: String,
        name: String,
        parentId: String?,
        trashedAt: Long? = null
    ) = DriveFolder(
        id = id,
        parentId = parentId,
        name = name,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = trashedAt,
        createdAt = 0L,
        modifiedAt = 0L
    )
}
