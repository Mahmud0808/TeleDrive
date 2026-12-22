package com.drdisagree.teledrive.presentation.preview

import java.io.File
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveListingTest {

    @Test
    fun `lists a zip`() {
        val zip = File.createTempFile("listing", ".zip").apply { deleteOnExit() }

        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("docs/"))
            out.putNextEntry(ZipEntry("docs/readme.txt"))
            out.write("hello world".toByteArray())
        }

        val listing = ArchiveListing.read(zip.absolutePath)
        assertEquals("ZIP", listing.format)
        val file = listing.entries.single { it.name == "docs/readme.txt" }
        assertEquals(11L, file.sizeBytes)
        assertTrue(listing.entries.single { it.name.trimEnd('/') == "docs" }.isDirectory)
    }

    @Test
    fun `lists a gzipped tar`() {
        val tar = File.createTempFile("listing", ".tar.gz").apply { deleteOnExit() }
        GZIPOutputStream(tar.outputStream()).use { it.write(tarOf("a.txt", "alpha".toByteArray())) }

        val listing = ArchiveListing.read(tar.absolutePath)
        assertEquals(listOf("a.txt"), listing.entries.map { it.name })
        assertEquals(5L, listing.entries.single().sizeBytes)
    }

    @Test(expected = Exception::class)
    fun `a non archive fails`() {
        val text = File.createTempFile("listing", ".zip").apply {
            writeText("not an archive")
            deleteOnExit()
        }

        ArchiveListing.read(text.absolutePath)
    }

    private fun tarOf(name: String, data: ByteArray): ByteArray {
        val header = ByteArray(512)
        fun put(offset: Int, value: String) = value.toByteArray().copyInto(header, offset)

        put(0, name)
        put(100, "0000644\u0000")
        put(108, "0000000\u0000")
        put(116, "0000000\u0000")
        put(124, String.format("%011o", data.size) + "\u0000")
        put(136, "00000000000\u0000")
        header[156] = '0'.code.toByte()
        put(257, "ustar\u0000")
        put(263, "00")
        put(148, "        ")

        val sum = header.sumOf { it.toInt() and 0xFF }
        put(148, String.format("%06o", sum) + "\u0000 ")

        val body = ByteArray((data.size + 511) / 512 * 512)
        data.copyInto(body)
        return header + body + ByteArray(1024)
    }
}
