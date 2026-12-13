package com.drdisagree.teledrive.core.files

internal data class ProviderMetadata(
    val name: String,
    val size: Long,
    val modifiedAt: Long?
)
