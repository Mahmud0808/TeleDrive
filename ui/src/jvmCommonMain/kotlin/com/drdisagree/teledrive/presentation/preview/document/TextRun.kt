package com.drdisagree.teledrive.presentation.preview.document

data class TextRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val monospace: Boolean = false,
    val url: String? = null
)
