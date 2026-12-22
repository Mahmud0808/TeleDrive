package com.drdisagree.teledrive.presentation.preview.archive

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.preview.PreviewContent
import com.drdisagree.teledrive.presentation.preview.previewContentPadding
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.folder_count
import com.drdisagree.teledrive.resources.preview_archive_format_title
import com.drdisagree.teledrive.resources.preview_archive_packed_summary
import com.drdisagree.teledrive.resources.preview_archive_packed_summary_saved
import com.drdisagree.teledrive.resources.preview_extraction_supported_yet_download
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ArchiveList(archive: PreviewContent.Archive) {
    val root = remember(archive) { buildArchiveTree(archive.entries) }
    var expanded by remember(archive) { mutableStateOf(emptySet<String>()) }
    val rows = remember(root, expanded) { flattenArchive(root, expanded) }

    val files = remember(archive) { archive.entries.filterNot { it.isDirectory } }
    val folderCount = remember(root) { countFolders(root) }
    val originalBytes = remember(files) { files.sumOf { it.sizeBytes } }
    val storedBytes = remember(files) { files.sumOf { it.compressedBytes } }
    val saved = remember(originalBytes, storedBytes) {
        if (originalBytes <= 0) 0 else (100 - storedBytes * 100 / originalBytes).toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = previewContentPadding(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(
                            Res.string.preview_archive_format_title,
                            archive.format
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = buildString {
                            append(
                                pluralStringResource(
                                    Res.plurals.file_count,
                                    files.size,
                                    files.size
                                )
                            )

                            if (folderCount > 0) {
                                append(", ")
                                append(
                                    pluralStringResource(
                                        Res.plurals.folder_count,
                                        folderCount,
                                        folderCount
                                    )
                                )
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Text(
                        text = if (saved > 0) {
                            stringResource(
                                Res.string.preview_archive_packed_summary_saved,
                                Formatters.bytes(storedBytes),
                                Formatters.bytes(originalBytes),
                                saved
                            )
                        } else {
                            stringResource(
                                Res.string.preview_archive_packed_summary,
                                Formatters.bytes(storedBytes),
                                Formatters.bytes(originalBytes)
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        items(rows, key = { it.node.path }) { row ->
            ArchiveRow(
                row = row,
                onToggle = {
                    expanded = if (row.node.path in expanded) {
                        expanded - row.node.path
                    } else {
                        expanded + row.node.path
                    }
                },
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(ROW_FADE_MS),
                    fadeOutSpec = tween(ROW_FADE_MS),
                    placementSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        visibilityThreshold = IntOffset.VisibilityThreshold
                    )
                )
            )
        }

        item {
            Text(
                text = stringResource(Res.string.preview_extraction_supported_yet_download),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

private const val ROW_FADE_MS = 180
