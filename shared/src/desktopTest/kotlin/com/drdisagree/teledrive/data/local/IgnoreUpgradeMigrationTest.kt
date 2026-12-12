package com.drdisagree.teledrive.data.local

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IgnoreUpgradeMigrationTest {
    @Test
    fun `version 20 ignore entries survive upgrade and are marked for sync`() = runBlocking {
        val file = File.createTempFile("teledrive-ignore-v20", ".db")
        file.delete()
        createLegacyDatabase(file, 19)
        BundledSQLiteDriver().open(file.absolutePath).use { connection ->
            connection.execSQL("""CREATE TABLE ignored_files (
                id TEXT NOT NULL PRIMARY KEY, chatId INTEGER, path TEXT, name TEXT NOT NULL,
                sizeBytes INTEGER NOT NULL, contentHash TEXT, createdAt INTEGER NOT NULL
            )""")
            connection.execSQL("CREATE INDEX index_ignored_files_chatId ON ignored_files(chatId)")
            connection.execSQL("CREATE INDEX index_ignored_files_name_sizeBytes ON ignored_files(name, sizeBytes)")
            connection.execSQL("""INSERT INTO ignored_files
                (id, chatId, path, name, sizeBytes, contentHash, createdAt)
                VALUES ('one', 7, '/photos/a.jpg', 'a.jpg', 10, NULL, 123)""")
            connection.execSQL("PRAGMA user_version = 20")
        }
        val database = openMigrated(file)
        try {
            val row = database.ignoreDao().everything(7).single()
            assertEquals("one", row.id)
            assertEquals("/photos/a.jpg", row.path)
            assertEquals(123L, row.createdAt)
            assertEquals(123L, row.updatedAt)
            assertEquals(true, row.pendingPublish)
            assertNull(row.removedAt)
        } finally {
            database.close()
            file.delete()
        }
    }
}
