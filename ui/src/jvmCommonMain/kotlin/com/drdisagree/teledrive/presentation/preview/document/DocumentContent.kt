package com.drdisagree.teledrive.presentation.preview.document

data class DocumentContent(
    val blocks: List<DocBlock>,
    val truncated: Boolean = false
)
