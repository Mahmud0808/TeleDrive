package com.drdisagree.teledrive.presentation.preview.pdf

import java.io.ByteArrayOutputStream
import java.io.File

internal object TestPdf {

    fun write(pages: List<String>): File {
        val objects = mutableListOf<String>()
        val pageIds = pages.indices.map { 4 + it * 2 }
        objects += "<< /Type /Catalog /Pages 2 0 R >>"
        objects += "<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count ${pages.size} >>"
        objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"

        pages.forEachIndexed { index, text ->
            val contentId = pageIds[index] + 1
            objects += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 200] " +
                "/Resources << /Font << /F1 3 0 R >> >> /Contents $contentId 0 R >>"
            val stream = "BT /F1 18 Tf 20 100 Td ($text) Tj ET"
            objects += "<< /Length ${stream.length} >>\nstream\n$stream\nendstream"
        }

        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray())
        val offsets = objects.mapIndexed { index, body ->
            val offset = out.size()
            out.write("${index + 1} 0 obj\n$body\nendobj\n".toByteArray())
            offset
        }

        val xref = out.size()
        val table = StringBuilder("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { table.append(String.format("%010d 00000 n \n", it)) }
        table.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        out.write(table.toString().toByteArray())

        return File.createTempFile("teledrive", ".pdf").apply {
            writeBytes(out.toByteArray())
            deleteOnExit()
        }
    }
}
