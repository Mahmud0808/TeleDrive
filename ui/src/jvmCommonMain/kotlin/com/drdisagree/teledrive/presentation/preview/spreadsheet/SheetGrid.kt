package com.drdisagree.teledrive.presentation.preview.spreadsheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.presentation.preview.keepHorizontalScroll
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_document_truncated
import com.seanproctor.datatable.BasicLazyDataTable
import com.seanproctor.datatable.LazyDataColumn
import com.seanproctor.datatable.LazyTableColumnWidth
import com.seanproctor.datatable.rememberDataTableState
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SheetGrid(sheet: SheetContent, bottomPadding: Dp, modifier: Modifier) {
    val columnCount = remember(sheet) { sheet.rows.maxOfOrNull { it.size } ?: 0 }
    val widths = remember(sheet) { sheetColumnWidths(sheet, columnCount) }
    val rowHeaderWidth = remember(sheet) { (sheet.rows.size.toString().length * 9 + 16).coerceAtLeast(36).dp }
    val state = rememberDataTableState()

    val headerStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
    val headerColor = MaterialTheme.colorScheme.onSurfaceVariant
    val columns = remember(sheet, headerStyle, headerColor) {
        listOf(
            LazyDataColumn(
                alignment = Alignment.Center,
                width = LazyTableColumnWidth.Fixed(rowHeaderWidth),
                header = {}
            )
        ) + widths.mapIndexed { index, width ->
            LazyDataColumn(
                alignment = Alignment.CenterStart,
                width = LazyTableColumnWidth.Fixed(width),
                header = { Text(columnName(index), style = headerStyle, color = headerColor) }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
            .keepHorizontalScroll()
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            SelectionContainer {
                BasicLazyDataTable(
                    columns = columns,
                    state = state,
                    separator = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
                    headerHeight = 32.dp,
                    rowHeight = Dp.Unspecified,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    headerBackgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    footer = if (sheet.truncated) {
                        {
                            Text(
                                text = stringResource(Res.string.preview_document_truncated),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    rows(sheet.rows.size) { index ->
                        val row = sheet.rows[index]

                        cell {
                            Text(
                                text = (index + 1).toString(),
                                style = headerStyle,
                                color = headerColor
                            )
                        }

                        for (column in 0 until columnCount) {
                            cell {
                                Text(
                                    text = row.getOrNull(column).orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            VerticalScrollbar(state.verticalScrollState)
        }

        HorizontalScrollbar(state.horizontalScrollState)
    }
}

private fun sheetColumnWidths(sheet: SheetContent, columns: Int): List<Dp> {
    val sample = sheet.rows.take(300)

    return (0 until columns).map { column ->
        val longest = sample.maxOfOrNull { row ->
            row.getOrNull(column).orEmpty().lineSequence().maxOfOrNull { it.length } ?: 0
        } ?: 0
        (longest * 7 + 14).coerceIn(56, 260).dp
    }
}

private fun columnName(index: Int): String {
    val name = StringBuilder()
    var value = index + 1

    while (value > 0) {
        val remainder = (value - 1) % 26
        name.insert(0, 'A' + remainder)
        value = (value - 1) / 26
    }

    return name.toString()
}
