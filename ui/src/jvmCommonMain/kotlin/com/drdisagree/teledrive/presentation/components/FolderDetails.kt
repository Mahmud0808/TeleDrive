package com.drdisagree.teledrive.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import com.drdisagree.teledrive.domain.model.DriveFolder
import com.drdisagree.teledrive.presentation.common.Formatters

@Composable
internal fun FolderDetails(folder: DriveFolder) {
    val sizeBelow = LocalFolderSizeBelowCount.current
    val contents = folder.contentsLabel()
    val size = Formatters.bytes(folder.sizeBytes)
    val isEmpty = folder.fileCount + folder.folderCount == 0

    FolderDetailLine(if (sizeBelow || isEmpty) contents else "$contents · $size")
    if (sizeBelow) FolderDetailLine(size)
}

@Composable
private fun FolderDetailLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = nameMaxLines(),
        overflow = TextOverflow.Ellipsis
    )
}
