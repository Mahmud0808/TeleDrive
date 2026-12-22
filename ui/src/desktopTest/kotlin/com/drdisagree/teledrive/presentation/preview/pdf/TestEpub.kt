package com.drdisagree.teledrive.presentation.preview.pdf

import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal object TestEpub {

    fun write(chapters: List<String>): File {
        val file = File.createTempFile("teledrive", ".epub").apply { deleteOnExit() }

        ZipOutputStream(file.outputStream()).use { zip ->
            val mimetype = "application/epub+zip".toByteArray()
            zip.putNextEntry(
                ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mimetype.size.toLong()
                    crc = CRC32().apply { update(mimetype) }.value
                }
            )
            zip.write(mimetype)

            fun entry(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }

            entry(
                "META-INF/container.xml",
                """
                    <?xml version="1.0"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                """.trimIndent()
            )

            val items = chapters.indices.joinToString("") {
                """<item id="c$it" href="c$it.xhtml" media-type="application/xhtml+xml"/>"""
            }
            val spine = chapters.indices.joinToString("") { """<itemref idref="c$it"/>""" }

            entry(
                "OEBPS/content.opf",
                """
                    <?xml version="1.0" encoding="utf-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="id">test</dc:identifier>
                        <dc:title>Test</dc:title>
                        <dc:language>en</dc:language>
                      </metadata>
                      <manifest>$items</manifest>
                      <spine>$spine</spine>
                    </package>
                """.trimIndent()
            )

            chapters.forEachIndexed { index, text ->
                entry(
                    "OEBPS/c$index.xhtml",
                    """
                        <?xml version="1.0" encoding="utf-8"?>
                        <html xmlns="http://www.w3.org/1999/xhtml">
                          <head><title>c$index</title></head>
                          <body><p>$text</p></body>
                        </html>
                    """.trimIndent()
                )
            }
        }

        return file
    }
}
