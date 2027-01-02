package com.drdisagree.teledrive.core.update

data class AppRelease(
    val version: String,
    val notes: String,
    val pageUrl: String,
    val assets: List<ReleaseAsset> = emptyList()
)
