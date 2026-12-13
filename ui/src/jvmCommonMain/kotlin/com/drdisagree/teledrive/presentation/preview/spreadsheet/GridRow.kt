package com.drdisagree.teledrive.presentation.preview.spreadsheet

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun GridRow(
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
