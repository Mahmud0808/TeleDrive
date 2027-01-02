package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.BackupTrigger
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class LeftoverPartsTest : BackupScanFixture() {

    @Test
    fun `canceling a paused upload deletes only its own part`() = runBlocking {
        val (first, second) = backUp("a.bin", "b.bin")
        val parts = transfers()
        parts.pauseAll()

        parts.cancel(transferOf(first))

        assertEquals(partNames(second), partsLeft())
    }

    @Test
    fun `canceling every upload deletes all parts`() = runBlocking {
        backUp("a.bin", "b.bin")
        val parts = transfers()
        parts.pauseAll()

        parts.cancelAll()

        assertTrue(partsLeft().isEmpty())
    }

    @Test
    fun `canceling a paused backup deletes its parts`() = runBlocking {
        File(media, "a.bin").writeText("a")
        val backups = backups(exclude = null)
        val session = (backups.startBackup(BackupTrigger.MANUAL) as AppResult.Success).value.single()
        keepPart(idOf("a.bin"))
        backups.pauseBackup(session)

        backups.cancelBackup(session)

        assertTrue(partsLeft().isEmpty())
    }

    @Test
    fun `a restart keeps the part of a waiting upload and deletes strays`() = runBlocking {
        val waiting = backUp("a.bin").single()
        keepPart("stray")

        transfers().recoverOrphanedTransfers()

        assertEquals(partNames(waiting), partsLeft())
    }

    private suspend fun backUp(vararg names: String): List<String> {
        names.forEach { File(media, it).writeText(it) }
        backups(exclude = null).startBackup(BackupTrigger.MANUAL)

        return names.map { idOf(it) }.onEach(::keepPart)
    }

    private suspend fun idOf(name: String): String =
        database.fileDao().byLocalPath(File(media, name).absolutePath, TEST_CHAT)!!.id

    private suspend fun transferOf(fileId: String): String =
        database.transferDao().unfinishedIdsForFiles(listOf(fileId)).single()

    private fun keepPart(fileId: String) {
        partsDir.mkdirs()
        partNames(fileId).forEach { File(partsDir, it).writeText("part") }
    }

    private fun partNames(fileId: String): Set<String> = setOf("$fileId.0.part", "$fileId.0.part.sha256")

    private fun partsLeft(): Set<String> = partsDir.list().orEmpty().toSet()
}
