package com.drdisagree.teledrive.data.repository

internal data class PreparedForward(
    val fileIds: List<String>,
    val targets: List<List<Pair<Long, Long>>>,
    val skippedEncrypted: Int,
    val skippedNotUploaded: Int
)
