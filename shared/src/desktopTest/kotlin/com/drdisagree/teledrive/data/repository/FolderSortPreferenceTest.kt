package com.drdisagree.teledrive.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.data.local.preferences.PreferenceKeys
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.testing.unused
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderSortPreferenceTest {

    private val root = createTempDirectory("teledrive-settings").toFile()
    private val dataStore = PreferenceDataStoreFactory.createWithPath {
        File(root, "settings.preferences_pb").toOkioPath()
    }
    private val settings = SettingsRepositoryImpl(dataStore, unused<CredentialCipher>())

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `folders keep the sort they shared with files before the upgrade`() = runBlocking {
        dataStore.edit {
            it[PreferenceKeys.SORT_FIELD] = FileSortField.SIZE.name
            it[PreferenceKeys.SORT_DIRECTION] = SortDirection.DESCENDING.name
        }

        settings.update { it.copy(sortField = FileSortField.NAME, sortDirection = SortDirection.ASCENDING) }

        val prefs = settings.preferences.first()
        assertEquals(FileSortField.NAME to SortDirection.ASCENDING, prefs.sortField to prefs.sortDirection)
        assertEquals(
            FileSortField.SIZE to SortDirection.DESCENDING,
            prefs.folderSortField to prefs.folderSortDirection
        )
    }
}
