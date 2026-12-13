package com.drdisagree.teledrive.domain.model

data class TransferProgress(
    val count: Int = 0,
    val totalBytes: Long = 0,
    val doneBytes: Long = 0
) {
    val fraction: Float
        get() = if (totalBytes <= 0L) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}
