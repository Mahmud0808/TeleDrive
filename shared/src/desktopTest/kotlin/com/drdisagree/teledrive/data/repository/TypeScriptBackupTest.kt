package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.domain.model.BackupTrigger
import com.drdisagree.teledrive.domain.model.FileCategory
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

internal class TypeScriptBackupTest : BackupScanFixture() {

    @Test
    fun `a backup registers TypeScript files as documents`() = runBlocking {
        val source = File(media, "index.d.ts").apply { writeText("export declare const answer: number;\n") }

        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        val entity = database.fileDao().byLocalPath(source.absolutePath, TEST_CHAT)!!
        assertEquals(MimeTypes.PLAIN_TEXT, entity.mimeType)
        assertEquals(FileCategory.DOCUMENT, entity.category)
    }
}
