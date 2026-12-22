package com.drdisagree.teledrive.core.media

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EmbeddedPreviewTest {

    private val workDir: File = Files.createTempDirectory("embedded").toFile()
    private val image = byteArrayOf(1, 2, 3, 4)

    @After
    fun tearDown() {
        workDir.deleteRecursively()
    }

    @Test
    fun `epub cover comes from the cover-image item`() {
        val epub = zip(
            "book.epub",
            "META-INF/container.xml" to """
                <container>
                  <rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles>
                </container>
            """.trimIndent(),
            "OEBPS/content.opf" to """
                <package xmlns="http://www.idpf.org/2007/opf">
                  <manifest>
                    <item id="c" href="../images/front%20cover.jpg" media-type="image/jpeg" properties="cover-image"/>
                  </manifest>
                </package>
            """.trimIndent()
        ) { it.putEntry("images/front cover.jpg", image) }

        assertArrayEquals(image, EmbeddedPreview.extract(epub, "book.epub"))
    }

    @Test
    fun `epub2 cover comes from the cover meta`() {
        val epub = zip(
            "book.epub",
            "META-INF/container.xml" to """
                <container>
                  <rootfiles><rootfile full-path="content.opf"/></rootfiles>
                </container>
            """.trimIndent(),
            "content.opf" to """
                <package>
                  <metadata><meta name="cover" content="img"/></metadata>
                  <manifest><item id="img" href="art.png" media-type="image/png"/></manifest>
                </package>
            """.trimIndent()
        ) { it.putEntry("art.png", image) }

        assertArrayEquals(image, EmbeddedPreview.extract(epub, "book.epub"))
    }

    @Test
    fun `odf and office packages use their stored thumbnail`() {
        val odt = zip("a.odt") { it.putEntry("Thumbnails/thumbnail.png", image) }
        val docx = zip("a.docx") { it.putEntry("docProps/thumbnail.jpeg", image) }

        assertArrayEquals(image, EmbeddedPreview.extract(odt, "a.odt"))
        assertArrayEquals(image, EmbeddedPreview.extract(docx, "a.docx"))
    }

    @Test
    fun `packages without a preview give nothing`() {
        val docx = zip("a.docx", "word/document.xml" to "<w/>")

        assertNull(EmbeddedPreview.extract(docx, "a.docx"))
    }

    private fun zip(
        name: String,
        vararg texts: Pair<String, String>,
        extra: (ZipOutputStream) -> Unit = {}
    ): File {
        val file = File(workDir, name)
        ZipOutputStream(file.outputStream()).use { out ->
            texts.forEach { (path, text) -> out.putEntry(path, text.toByteArray()) }
            extra(out)
        }

        return file
    }

    private fun ZipOutputStream.putEntry(path: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(path))
        write(bytes)
        closeEntry()
    }
}
