package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.preview.document.SheetContent
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_document_truncated
import org.jetbrains.compose.resources.stringResource

@Composable
fun SpreadsheetPreview(
    sheets: List<SheetContent>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var selected by rememberSaveable(sheets) { mutableIntStateOf(0) }
    val direction = LocalLayoutDirection.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(direction),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(direction)
            )
    ) {
        if (sheets.size > 1) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selected.coerceIn(sheets.indices),
                edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                sheets.forEachIndexed { index, sheet ->
                    Tab(
                        selected = index == selected,
                        onClick = { selected = index },
                        text = { Text(sheet.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
        val sheet = sheets.getOrNull(selected) ?: return@Column
        SheetGrid(
            sheet = sheet,
            bottomPadding = contentPadding.calculateBottomPadding(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SheetGrid(sheet: SheetContent, bottomPadding: Dp, modifier: Modifier) {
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

@Composable
private fun GridRow(
    rowLabel: String,
    cells: List<String>,
    widths: List<Dp>,
    rowHeaderWidth: Dp,
    horizontal: ScrollState,
    header: Boolean
) {
    val border = MaterialTheme.colorScheme.outlineVariant
    val headerBackground = MaterialTheme.colorScheme.surfaceContainerHigh
    val headerStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .width(rowHeaderWidth)
                .fillMaxHeight()
                .background(headerBackground)
                .border(0.5.dp, border)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rowLabel,
                style = headerStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Row(modifier = Modifier.horizontalScroll(horizontal).height(IntrinsicSize.Min)) {
            widths.forEachIndexed { column, width ->
                Box(
                    modifier = Modifier
                        .width(width)
                        .fillMaxHeight()
                        .then(if (header) Modifier.background(headerBackground) else Modifier)
                        .border(0.5.dp, border)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = if (header) Alignment.Center else Alignment.CenterStart
                ) {
                    Text(
                        text = cells.getOrNull(column).orEmpty(),
                        style = if (header) headerStyle else MaterialTheme.typography.bodySmall,
                        color = if (header) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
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
