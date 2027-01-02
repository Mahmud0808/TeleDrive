package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.domain.model.FileCategory
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class FileTypeRepairTest {

    private val harness = SyncHarness()
    private val files = harness.database.fileDao()
    private val root: File = Files.createTempDirectory("typescript").toFile()

    @After
    fun tearDown() {
        harness.close()
        root.deleteRecursively()
    }

    @Test
    fun `code listed as video becomes text and stays text after a sync`() = runBlocking {
        sync(name = "index.d.ts", modifiedAt = 1_000)
        assertType(MimeTypes.TRANSPORT_STREAM, FileCategory.VIDEO)

        link(CODE.toByteArray())
        FileTypeRepair(files).run()
        assertType(MimeTypes.PLAIN_TEXT, FileCategory.DOCUMENT)

        sync(name = "renamed.d.ts", modifiedAt = 2_000)
        assertEquals("renamed.d.ts", files.byId(ID)!!.name)
        assertType(MimeTypes.PLAIN_TEXT, FileCategory.DOCUMENT)
    }

    @Test
    fun `a recording stays video`() = runBlocking {
        sync(name = "show.ts", modifiedAt = 1_000)
        link(ByteArray(PACKET_SIZE * PACKETS) { if (it % PACKET_SIZE == 0) SYNC_BYTE else 0 })

        FileTypeRepair(files).run()

        assertType(MimeTypes.TRANSPORT_STREAM, FileCategory.VIDEO)
    }

    @Test
    fun `a file without a local copy is left alone`() = runBlocking {
        sync(name = "index.ts", modifiedAt = 1_000)

        FileTypeRepair(files).run()

        assertType(MimeTypes.TRANSPORT_STREAM, FileCategory.VIDEO)
    }

    @Test
    fun `source code Android listed as media becomes text`() = runBlocking {
        sync(name = "shader.gl", modifiedAt = 1_000)
        files.setType(listOf(ID), "video/gl", FileCategory.VIDEO)

        FileTypeRepair(files).run()
        assertType(MimeTypes.PLAIN_TEXT, FileCategory.DOCUMENT)

        sync(name = "renamed.gl", modifiedAt = 2_000, mimeType = "video/gl")
        assertEquals("renamed.gl", files.byId(ID)!!.name)
        assertType(MimeTypes.PLAIN_TEXT, FileCategory.DOCUMENT)
    }

    private suspend fun sync(
        name: String,
        modifiedAt: Long,
        mimeType: String = MimeTypes.TRANSPORT_STREAM
    ) {
        val manifest = manifest(ID, name, modifiedAt = modifiedAt).copy(mimeType = mimeType)
        harness.telegram.documents = listOf(document(1, harness.caption(manifest)))
        harness.newSync().fullResync()
    }

    private suspend fun link(content: ByteArray) {
        val copy = File(root, "copy.ts").apply { writeBytes(content) }
        files.setLocalPath(ID, copy.absolutePath)
    }

    private suspend fun assertType(mimeType: String, category: FileCategory) {
        val entity = files.byId(ID)!!

        assertEquals(mimeType, entity.mimeType)
        assertEquals(category, entity.category)
    }

    private companion object {
        const val ID = "f1"
        const val CODE = "export declare const answer: number;\n"
        const val PACKET_SIZE = 188
        const val PACKETS = 20
        const val SYNC_BYTE: Byte = 0x47
    }
}
