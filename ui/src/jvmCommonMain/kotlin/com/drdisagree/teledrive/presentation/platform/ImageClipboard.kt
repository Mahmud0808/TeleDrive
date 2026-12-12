package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

interface ImageClipboard {

    val confirmsCopy: Boolean

    suspend fun copy(path: String, mimeType: String): Boolean
}

val LocalImageClipboard = staticCompositionLocalOf<ImageClipboard> {
    error("ImageClipboard is not provided")
}
