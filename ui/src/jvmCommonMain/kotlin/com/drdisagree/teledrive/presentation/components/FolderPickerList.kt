package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.DriveFolder

@Composable
internal fun FolderPickerList(
    folders: List<DriveFolder>,
    listState: LazyListState,
    onOpen: (String) -> Unit,
    locationOf: (Int) -> String? = { null }
) {
    val keyboard = rememberKeyboardCollection(listState)

    Box {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().keyboardCollection(keyboard, folders.size)
        ) {
            itemsIndexed(folders, key = { _, folder -> folder.id }) { index, folder ->
                Row(
                    modifier = Modifier
                        .keyboardCollectionItem(keyboard, index)
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpen(folder.id) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FolderGlyph(icon = folder.icon)
                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        locationOf(index)?.let { location ->
                            Text(
                                text = location,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.MiddleEllipsis
                            )
                        }
                    }
                }
            }
        }

        VerticalScrollbar(listState)
    }
}
