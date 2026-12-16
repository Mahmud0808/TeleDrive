package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.file_count
import org.jetbrains.compose.resources.pluralStringResource

@Composable
internal fun StorageLegend(
    slices: List<StorageSlice>,
    onOpenCategory: (FileCategory) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        slices.forEach { slice ->
            val color = slice.category.chartColor()
            val count = pluralStringResource(Res.plurals.file_count, slice.fileCount, slice.fileCount)
            CollectionRow(
                icon = iconFor(slice.category),
                tint = color,
                title = slice.category.label(),
                subtitle = "$count · ${Formatters.bytes(slice.totalBytes)}",
                onClick = { onOpenCategory(slice.category) }
            )
        }
    }
}
