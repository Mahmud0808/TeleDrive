package com.drdisagree.teledrive.presentation.transfers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.media.ThumbnailModel
import com.drdisagree.teledrive.core.media.ThumbnailSupport
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.presentation.components.ICON_CHIP_ALPHA
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.iconFor

/** The category comes from the file name because a transfer can outlive its file record. */
@Composable
fun TransferThumbnail(
    transfer: TransferTask,
    modifier: Modifier = Modifier
) {
    val category = remember(transfer.displayName) {
        FileCategory.fromMimeType(MimeTypes.fromFileName(transfer.displayName))
    }

    val canHaveThumbnail = transfer.fileId != null &&
            ThumbnailSupport.supports(transfer.displayName, MimeTypes.fromFileName(transfer.displayName))

    var failed by remember(transfer.fileId) { mutableStateOf(false) }
    val fileId = transfer.fileId
    val showsPreview = canHaveThumbnail && fileId != null && !failed
    val tint = category.chartColor()

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (showsPreview) MaterialTheme.colorScheme.surfaceContainerHighest
                else tint.copy(alpha = ICON_CHIP_ALPHA)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showsPreview && fileId != null) {
            AsyncImage(
                model = ThumbnailModel(fileId),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true }
            )
        } else {
            Icon(
                imageVector = iconFor(transfer.displayName),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = tint
            )
        }
    }
}
