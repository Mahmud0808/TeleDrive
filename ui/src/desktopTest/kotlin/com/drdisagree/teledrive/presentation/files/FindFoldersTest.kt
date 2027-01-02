package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FindFoldersTest {

    private val photos = folder("photos")
    private val secret = folder("secret").copy(isHidden = true)
    private val old = folder("old").copy(isArchived = true)
    private val deleted = folder("deleted").copy(trashedAt = 1)

    private val repository = object : FileRepository by unused() {
        override fun searchFolders(
            nameQuery: String,
            showHidden: Boolean,
            showArchived: Boolean,
            underFolderId: String?
        ): Flow<List<DriveFolder>> = flowOf(
            listOf(photos, secret, old, folder("orphan"))
                .filter { (showHidden || !it.isHidden) && (showArchived || !it.isArchived) }
        )

        override fun observeFolderPath(id: String): Flow<List<DriveFolder>> = flowOf(
            when (id) {
                "orphan" -> listOf(deleted, folder("orphan"))
                else -> listOf(photos, secret, old).filter { it.id == id }
            }
        )
    }

    @Test
    fun `hidden folders and folders in the trash are left out`() = runBlocking {
        assertEquals(listOf(listOf(photos), listOf(old)), repository.findFolders("o"))
    }

    private fun folder(id: String) = DriveFolder(
        id = id,
        parentId = null,
        name = id,
        isHidden = false,
        isArchived = false,
        isFavorite = false,
        trashedAt = null,
        createdAt = 1,
        modifiedAt = 1
    )
}
