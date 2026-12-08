package com.drdisagree.teledrive.presentation.preview.document

sealed interface DocBlock {

    data class Heading(val level: Int, val runs: List<TextRun>) : DocBlock

    data class Paragraph(
        val runs: List<TextRun>,
        val listMarker: String? = null,
        val indent: Int = 0,
        val quote: Boolean = false,
        val preformatted: Boolean = false
    ) : DocBlock

    data class Table(val rows: List<List<List<TextRun>>>) : DocBlock

    class Image(val bytes: ByteArray) : DocBlock

    data class SlideHeader(val number: Int) : DocBlock

    data object Divider : DocBlock
}
