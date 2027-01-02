package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.LEGACY
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.NEW
import com.drdisagree.teledrive.data.repository.KeyBackupHarness.Companion.OLD
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.BACKUP_MARKER
import com.drdisagree.teledrive.data.repository.KeyBackupRepositoryImpl.Companion.OWN_KEY_MARKER
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyBackupSearchTest {

    private val harness = KeyBackupHarness()
    private val telegram = harness.telegram

    @After
    fun cleanUp() = harness.close()

    private fun addBackup(chatId: Long, hint: String, caption: String = BACKUP_MARKER) =
        harness.addBackup(chatId, hint, caption)

    private suspend fun hint(chatId: Long) = harness.repository.backupHint(chatId)

    @Test
    fun `an old backup is found without reading the whole channel`() = runBlocking {
        addBackup(OLD, "old")
        telegram.addFiles(OLD, MANY_FILES)

        assertEquals(AppResult.Success("old"), hint(OLD))
        assertEquals(1, telegram.pagesRead.size)
    }

    @Test
    fun `a backup without the tag is found by its file name`() = runBlocking {
        addBackup(OLD, "untagged", caption = "")
        telegram.addFiles(OLD, MANY_FILES)

        assertEquals(AppResult.Success("untagged"), hint(OLD))
        assertEquals(1, telegram.pagesRead.size)
    }

    @Test
    fun `a backup the search misses is found past the old page limit`() = runBlocking {
        telegram.searchable = { false }
        addBackup(OLD, "deep", caption = "")
        telegram.addFiles(OLD, PAST_OLD_LIMIT)

        assertEquals(AppResult.Success("deep"), hint(OLD))
    }

    @Test
    fun `a failing search falls back to reading the channel`() = runBlocking {
        telegram.onSearch = { throw TelegramException(SERVER_ERROR, "search failed") }
        addBackup(LEGACY, "old")
        telegram.addFiles(LEGACY, MANY_FILES)

        assertEquals(AppResult.Success("old"), hint(LEGACY))
    }

    @Test
    fun `a drive's own backup wins over a newer shared one`() = runBlocking {
        addBackup(LEGACY, "own", caption = "$BACKUP_MARKER $OWN_KEY_MARKER")
        telegram.addFiles(LEGACY, MANY_FILES)
        addBackup(LEGACY, "shared")

        assertEquals(AppResult.Success("own"), hint(LEGACY))
    }

    @Test
    fun `a drive with its own key is read in full when the search misses the backup`() = runBlocking {
        harness.own += LEGACY
        telegram.searchable = { false }
        addBackup(LEGACY, "own", caption = "$BACKUP_MARKER $OWN_KEY_MARKER")
        telegram.addFiles(LEGACY, MANY_FILES)

        assertEquals(AppResult.Success("own"), hint(LEGACY))
    }

    @Test
    fun `a backup in another drive is found before any drive is read in full`() = runBlocking {
        harness.shared += NEW
        telegram.addFiles(NEW, MANY_FILES)
        telegram.addFiles(OLD, MANY_FILES)
        addBackup(LEGACY, "elsewhere")

        assertEquals(AppResult.Success("elsewhere"), hint(NEW))
        assertEquals(listOf(NEW, OLD, LEGACY), telegram.pagesRead)
    }

    @Test
    fun `a large drive without a backup answers at once`() = runBlocking {
        telegram.addFiles(NEW, MANY_FILES)

        assertEquals(AppResult.Failure(AppError.NotFound), hint(NEW))
        assertEquals(1, telegram.pagesRead.size)
    }

    private companion object {
        const val MANY_FILES = 1_000
        const val PAST_OLD_LIMIT = 20_500
        const val SERVER_ERROR = 500
    }
}
