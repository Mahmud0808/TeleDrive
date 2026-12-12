package com.drdisagree.teledrive.presentation.preview.documentview

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.preview.document.DocBlock
import com.drdisagree.teledrive.presentation.preview.keepHorizontalScroll

@Composable
internal fun TableView(block: DocBlock.Table, textScale: Float, onOpenUrl: (String) -> Unit) {
    val columns = block.rows.maxOfOrNull { it.size } ?: 0
    if (columns == 0) return
    val widths = remember(block) { tableColumnWidths(block, columns) }
    val border = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .keepHorizontalScroll()
            .horizontalScroll(rememberScrollState())
            .border(1.dp, border, RoundedCornerShape(6.dp))
    ) {
        block.rows.forEach { row ->
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                for (column in 0 until columns) {
                    Box(
                        modifier = Modifier
                            .width(widths[column])
                            .fillMaxHeight()
                            .border(0.5.dp, border)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        RunsText(
                            runs = row.getOrNull(column).orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            textScale = textScale,
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }
        }
    }
}

private fun tableColumnWidths(block: DocBlock.Table, columns: Int): List<Dp> =
    (0 until columns).map { column ->
        val longest = block.rows.maxOfOrNull { row ->
            row.getOrNull(column).orEmpty().joinToString("") { it.text }
                .lineSequence().maxOfOrNull { it.length } ?: 0
        } ?: 0
        (longest * 7 + 16).coerceIn(64, 280).dp
    }
