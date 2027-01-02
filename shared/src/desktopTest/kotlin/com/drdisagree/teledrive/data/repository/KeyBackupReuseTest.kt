package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.OLD
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.BACKUP_MARKER
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyBackupReuseTest {

    private val harness = KeyBackupHarness()
    private val telegram = harness.telegram
    private val repository = harness.repository

    @After
    fun cleanUp() = harness.close()

    @Test
    fun `entering the passphrase does not search again`() = runBlocking {
        harness.addBackup(OLD, "old")
        telegram.addFiles(OLD, MANY_FILES)
        repository.backupHint(OLD)

        telegram.pagesRead.clear()
        telegram.searched.clear()

        assertEquals(AppResult.Success(true), repository.restore(OLD, harness.passphrase()))
        assertTrue(telegram.pagesRead.isEmpty())
        assertTrue(telegram.searched.isEmpty())
    }

    @Test
    fun `a backup replaced after the hint was shown is looked up again`() = runBlocking {
        telegram.add(OLD, KeyBackupCodec.BACKUP_FILE_NAME, BACKUP_MARKER)
        val replaced = telegram.fetchDocuments(OLD, 0L, 1).documents.single().messageId
        repository.backupHint(OLD)

        telegram.deleteMessages(OLD, listOf(replaced))
        harness.addBackup(OLD, "new")

        assertEquals(AppResult.Success(true), repository.restore(OLD, harness.passphrase()))
    }

    private companion object {
        const val MANY_FILES = 1_000
    }
}
