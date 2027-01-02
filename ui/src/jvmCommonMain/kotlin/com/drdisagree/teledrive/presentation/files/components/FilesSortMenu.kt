package com.drdisagree.teledrive.presentation.files.components

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveSort
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.presentation.components.FILE_SORT_FIELDS
import com.drdisagree.teledrive.presentation.components.FOLDER_SORT_FIELDS
import com.drdisagree.teledrive.presentation.components.SortMenu
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.search_section_files
import com.drdisagree.teledrive.resources.search_section_folders
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FilesSortMenu(
    expanded: Boolean,
    sort: DriveSort,
    onDismiss: () -> Unit,
    onSortFiles: (FileSortField, SortDirection) -> Unit,
    onSortFolders: (FileSortField, SortDirection) -> Unit
) {
    var foldersShown by remember { mutableStateOf(false) }

    SortMenu(
        expanded = expanded,
        current = if (foldersShown) sort.folderField else sort.fileField,
        direction = if (foldersShown) sort.folderDirection else sort.fileDirection,
        onDismiss = onDismiss,
        onSelect = if (foldersShown) onSortFolders else onSortFiles,
        fields = if (foldersShown) FOLDER_SORT_FIELDS else FILE_SORT_FIELDS,
        header = {
            val options = listOf(
                false to stringResource(Res.string.search_section_files),
                true to stringResource(Res.string.search_section_folders)
            )

            SingleChoiceSegmentedButtonRow(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                options.forEachIndexed { position, (folders, label) ->
                    SegmentedButton(
                        selected = foldersShown == folders,
                        onClick = { foldersShown = folders },
                        shape = SegmentedButtonDefaults.itemShape(position, options.size),
                        icon = {},
                        label = {
                            Text(
                                label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium,
                                // The row fits the longest word, which cuts a label of two words.
                                modifier = Modifier.width(IntrinsicSize.Max)
                            )
                        }
                    )
                }
            }
        }
    )
}
