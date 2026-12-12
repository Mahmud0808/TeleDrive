package com.drdisagree.teledrive.presentation.common.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.scaledBy

/** Block markers nest, so what follows an outer marker is rendered by recursion. */
@Composable
internal fun MarkdownBlock(
    line: String,
    textScale: Float,
    linkColor: Color,
    quoteColor: Color,
    onOpenUrl: (String) -> Unit,
    quoted: Boolean = false,
    depth: Int = 0
) {
    val trimmed = line.trimStart()
    val body = MaterialTheme.typography.bodyMedium.let {
        if (quoted) it.copy(fontStyle = FontStyle.Italic, color = quoteColor) else it
    }

    when {
        depth >= MAX_BLOCK_DEPTH ->
            MarkdownLine(line, body.scaledBy(textScale), linkColor, onOpenUrl)

        trimmed.startsWith("> ") -> Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .width(QUOTE_BAR_WIDTH)
                    .heightIn(min = QUOTE_BAR_MIN_HEIGHT)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(10.dp))
            MarkdownBlock(
                line = trimmed.removePrefix("> "),
                textScale = textScale,
                linkColor = linkColor,
                quoteColor = quoteColor,
                onOpenUrl = onOpenUrl,
                quoted = true,
                depth = depth + 1
            )
        }

        trimmed.isBullet() -> Row(
            modifier = Modifier.padding(start = 8.dp + NESTED_INDENT * line.indentDepth())
        ) {
            Text(
                text = bulletFor(line.indentDepth()),
                style = body.scaledBy(textScale),
                color = if (quoted) quoteColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 2.dp)
            )
            Spacer(Modifier.width(8.dp))
            MarkdownBlock(
                line = trimmed.drop(2),
                textScale = textScale,
                linkColor = linkColor,
                quoteColor = quoteColor,
                onOpenUrl = onOpenUrl,
                quoted = quoted,
                depth = depth + 1
            )
        }

        else -> {
            val heading = HEADING_PATTERN.find(trimmed)
            if (heading != null) {
                val level = heading.groupValues[1].length
                val style = when (level) {
                    1 -> MaterialTheme.typography.titleLarge
                    2 -> MaterialTheme.typography.titleMedium
                    else -> MaterialTheme.typography.titleSmall
                }
                MarkdownLine(
                    trimmed.removeRange(heading.range),
                    style.scaledBy(textScale),
                    linkColor,
                    onOpenUrl
                )
            } else {
                MarkdownLine(trimmed, body.scaledBy(textScale), linkColor, onOpenUrl)
            }
        }
    }
}

private val HEADING_PATTERN = Regex("""^(#{1,6})\s+""")

private fun String.isBullet(): Boolean =
    trimStart().let { it.startsWith("- ") || it.startsWith("* ") }

/** Leading spaces decide how deep a list item sits, two spaces per level. */
private fun String.indentDepth(): Int =
    (takeWhile { it == ' ' }.length / INDENT_UNIT).coerceAtMost(MAX_NESTING)

private fun bulletFor(depth: Int): String = when (depth % 3) {
    0 -> "•"
    1 -> "◦"
    else -> "▪"
}

private const val MAX_BLOCK_DEPTH = 6
private const val INDENT_UNIT = 2
private val NESTED_INDENT = 16.dp
private val QUOTE_BAR_WIDTH = 3.dp
private val QUOTE_BAR_MIN_HEIGHT = 20.dp
