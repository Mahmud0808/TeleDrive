package com.drdisagree.teledrive.presentation.preview.document

internal class BlockCollector {

    private val blocks = mutableListOf<DocBlock>()
    private var imageBytes = 0L

    var truncated = false
        private set

    val isFull: Boolean
        get() = blocks.size >= DocumentLimits.MAX_BLOCKS

    fun add(block: DocBlock) {
        if (isFull) {
            truncated = true
            return
        }
        when (block) {
            is DocBlock.Paragraph -> if (block.runs.all { it.text.isBlank() } && block.listMarker == null) return
            is DocBlock.Heading -> if (block.runs.all { it.text.isBlank() }) return
            is DocBlock.Image -> {
                if (imageBytes + block.bytes.size > DocumentLimits.MAX_IMAGE_TOTAL_BYTES) return
                imageBytes += block.bytes.size
            }
            else -> Unit
        }
        blocks += block
    }

    fun markTruncated() {
        truncated = true
    }

    fun build(): DocumentContent = DocumentContent(blocks.toList(), truncated)
}
