package com.drdisagree.teledrive.presentation.preview.document

internal object DocumentLimits {
    const val MAX_BLOCKS = 5000
    const val MAX_ROWS = 5000
    const val MAX_COLUMNS = 200
    const val MAX_CELL_CHARS = 2000
    const val MAX_PART_BYTES = 48L * 1024 * 1024
    const val MAX_IMAGE_BYTES = 8L * 1024 * 1024
    const val MAX_IMAGE_TOTAL_BYTES = 48L * 1024 * 1024
}
