package com.drdisagree.teledrive.presentation.preview.spreadsheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.presentation.preview.keepHorizontalScroll
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_document_truncated
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SheetGrid(sheet: SheetContent, bottomPadding: Dp, modifier: Modifier) {
    val columns = remember(sheet) { sheet.rows.maxOfOrNull { it.size } ?: 0 }
    val widths = remember(sheet) { sheetColumnWidths(sheet, columns) }
    val rowHeaderWidth = remember(sheet) { (sheet.rows.size.toString().length * 9 + 16).coerceAtLeast(36).dp }
    val listState = rememberLazyListState()
    val horizontal = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth().keepHorizontalScroll()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            SelectionContainer {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    modifier = Modifier.fillMaxSize()
                ) {
                    stickyHeader {
                        GridRow(
                            rowLabel = "",
                            cells = List(columns) { columnName(it) },
                            widths = widths,
                            rowHeaderWidth = rowHeaderWidth,
                            horizontal = horizontal,
                            header = true
                        )
                    }
                    itemsIndexed(sheet.rows) { index, row ->
                        GridRow(
                            rowLabel = (index + 1).toString(),
                            cells = row,
                            widths = widths,
                            rowHeaderWidth = rowHeaderWidth,
                            horizontal = horizontal,
                            header = false
                        )
                    }
                    if (sheet.truncated) {
                        item {
                            Text(
                                text = stringResource(Res.string.preview_document_truncated),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(listState, PaddingValues(bottom = bottomPadding))
        }
        HorizontalScrollbar(horizontal)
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
