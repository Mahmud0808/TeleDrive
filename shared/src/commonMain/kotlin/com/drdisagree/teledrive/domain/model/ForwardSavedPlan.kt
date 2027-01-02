package com.drdisagree.teledrive.domain.model

data class ForwardSavedPlan(
    val fileIds: List<String>,
    val eligible: Int,
    val skippedEncrypted: Int = 0,
    val skippedNotUploaded: Int = 0
)
