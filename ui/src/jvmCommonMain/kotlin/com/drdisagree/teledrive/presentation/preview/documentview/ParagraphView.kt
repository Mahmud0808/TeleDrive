package com.drdisagree.teledrive.presentation.preview.documentview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.preview.document.DocBlock

@Composable
internal fun ParagraphView(block: DocBlock.Paragraph, textScale: Float, onOpenUrl: (String) -> Unit) {
    val style = if (block.preformatted) {
        MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    } else {
        MaterialTheme.typography.bodyMedium
    }
    val quoteColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = (block.indent.coerceIn(0, 8) * 20).dp)
            .then(
                if (block.preformatted) {
                    Modifier
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                } else {
                    Modifier
                }
            )
    ) {
        if (block.quote) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(quoteColor, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(12.dp))
        }
        block.listMarker?.let { marker ->
            Text(
                text = marker,
                style = style.scaled(textScale),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(min = 24.dp).padding(end = 6.dp)
            )
        }
        RunsText(
            runs = block.runs,
            style = style,
            textScale = textScale,
            onOpenUrl = onOpenUrl,
            modifier = Modifier.weight(1f)
        )
    }
}
