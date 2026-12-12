package com.drdisagree.teledrive.presentation.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.markdown.MarkdownBlock

/** Anything it does not recognize stays as written, so no text is lost to the parser. */
@Composable
fun MarkdownText(
    text: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    textScale: Float = 1f
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val quoteColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        text.lines().forEach { line ->
            if (line.isBlank()) {
                Spacer(Modifier.height(8.dp))
            } else {
                MarkdownBlock(line, textScale, linkColor, quoteColor, onOpenUrl)
            }
        }
    }
}
