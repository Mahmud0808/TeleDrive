package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.collection.CollectionType
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.theme.ChartPalette
import com.drdisagree.teledrive.presentation.theme.harmonizedWithPrimary
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.collection_offline_on_device
import com.drdisagree.teledrive.resources.home_active_transfers
import com.drdisagree.teledrive.resources.home_deleted_files_kept_removal
import com.drdisagree.teledrive.resources.home_transfer_history
import com.drdisagree.teledrive.resources.home_transfer_history_subtitle
import com.drdisagree.teledrive.resources.trash
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CollectionLinks(
    showArchived: Boolean,
    showHidden: Boolean,
    activeTransferCount: Int,
    offlineBytes: Long,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            CollectionType.entries.forEach { collection ->
                val visible = when (collection) {
                    CollectionType.ARCHIVED -> showArchived
                    CollectionType.HIDDEN -> showHidden
                    else -> true
                }
                if (visible) {
                    CollectionRow(
                        icon = collection.icon,
                        tint = when (collection) {
                            CollectionType.FAVORITES -> ChartPalette.Amber
                            CollectionType.AVAILABLE_OFFLINE -> ChartPalette.Green
                            CollectionType.HIDDEN -> ChartPalette.Violet
                            CollectionType.ARCHIVED -> ChartPalette.Teal
                        }.harmonizedWithPrimary(),
                        title = stringResource(collection.titleRes),
                        subtitle = if (
                            collection == CollectionType.AVAILABLE_OFFLINE && offlineBytes > 0
                        ) {
                            stringResource(
                                Res.string.collection_offline_on_device,
                                Formatters.bytes(offlineBytes)
                            )
                        } else {
                            stringResource(collection.subtitleRes)
                        },
                        onClick = { onOpenCollection(collection) }
                    )
                }
            }
            CollectionRow(
                icon = Icons.Filled.SwapVert,
                tint = ChartPalette.Blue.harmonizedWithPrimary(),
                title = stringResource(Res.string.home_transfer_history),
                subtitle = if (activeTransferCount > 0) {
                    pluralStringResource(
                        Res.plurals.home_active_transfers,
                        activeTransferCount,
                        activeTransferCount
                    )
                } else {
                    stringResource(Res.string.home_transfer_history_subtitle)
                },
                onClick = onOpenTransfers
            )
            CollectionRow(
                icon = Icons.Filled.Delete,
                tint = ChartPalette.Rose.harmonizedWithPrimary(),
                title = stringResource(Res.string.trash),
                subtitle = stringResource(Res.string.home_deleted_files_kept_removal),
                onClick = onOpenTrash
            )
        }
    }
}
