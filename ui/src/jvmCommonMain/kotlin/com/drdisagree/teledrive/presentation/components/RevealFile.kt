package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.drdisagree.teledrive.presentation.platform.LocalFileRevealer
import java.io.File

@Composable
internal fun revealFile(path: String?): (() -> Unit)? {
    val revealer = LocalFileRevealer.current
    val existing = path?.takeIf { remember(it) { File(it).exists() } }

    return if (revealer != null && existing != null) ({ revealer.reveal(existing) }) else null
}
