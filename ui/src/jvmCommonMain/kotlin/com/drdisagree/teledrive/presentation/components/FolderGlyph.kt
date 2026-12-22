package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun FolderGlyph(icon: String?, modifier: Modifier = Modifier) {
    val style = FolderIcons.styleOf(icon)

    Icon(
        imageVector = style?.icon ?: Icons.Filled.Folder,
        contentDescription = null,
        tint = style?.color ?: MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}
