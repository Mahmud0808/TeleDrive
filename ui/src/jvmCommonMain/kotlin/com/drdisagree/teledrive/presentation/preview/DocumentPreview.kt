package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.preview.document.DocBlock
import com.drdisagree.teledrive.presentation.preview.document.DocumentContent
import com.drdisagree.teledrive.presentation.preview.document.TextRun
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_document_truncated
import com.drdisagree.teledrive.resources.preview_slide
import org.jetbrains.compose.resources.stringResource

@Composable
fun DocumentPreview(
    content: DocumentContent,
    contentPadding: PaddingValues,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    textScale: Float = 1f
) {
    val listState = rememberLazyListState()
    Box(modifier = modifier.fillMaxSize()) {
        SelectionContainer {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(content.blocks) { index, block ->
                    Box(
                        modifier = Modifier
                            .widthIn(max = MaxReadableWidth)
                            .fillMaxWidth()
                            .padding(top = if (index == 0) 0.dp else block.spacingAbove())
                    ) {
                        DocBlockView(block = block, textScale = textScale, onOpenUrl = onOpenUrl)
                    }
                }
                if (content.truncated) {
                    item {
                        Text(
                            text = stringResource(Res.string.preview_document_truncated),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .widthIn(max = MaxReadableWidth)
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        )
                    }
                }
            }
        }
        VerticalScrollbar(listState, contentPadding)
    }
}

@Composable
private fun DocBlockView(block: DocBlock, textScale: Float, onOpenUrl: (String) -> Unit) {
    val typography = MaterialTheme.typography
    when (block) {
        is DocBlock.Heading -> RunsText(
            runs = block.runs,
            style = when (block.level) {
                1 -> typography.headlineSmall
                2 -> typography.titleLarge
                3 -> typography.titleMedium
                else -> typography.titleSmall
            }.copy(fontWeight = FontWeight.SemiBold),
            textScale = textScale,
            onOpenUrl = onOpenUrl
        )

        is DocBlock.Paragraph -> ParagraphView(block, textScale, onOpenUrl)
        is DocBlock.Table -> TableView(block, textScale, onOpenUrl)
        is DocBlock.Image -> AsyncImage(
            model = block.bytes,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        is DocBlock.SlideHeader -> Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.preview_slide, block.number),
                style = typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        DocBlock.Divider -> HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun ParagraphView(block: DocBlock.Paragraph, textScale: Float, onOpenUrl: (String) -> Unit) {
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

@Composable
private fun TableView(block: DocBlock.Table, textScale: Float, onOpenUrl: (String) -> Unit) {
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

@Composable
private fun RunsText(
    runs: List<TextRun>,
    style: TextStyle,
    textScale: Float,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(runs, linkColor) { runs.toAnnotatedString(linkColor, onOpenUrl) }
    Text(
        text = text,
        style = style.scaled(textScale),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

private fun List<TextRun>.toAnnotatedString(
    linkColor: Color,
    onOpenUrl: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    forEach { run ->
        val style = SpanStyle(
            fontWeight = if (run.bold) FontWeight.Bold else null,
            fontStyle = if (run.italic) FontStyle.Italic else null,
            fontFamily = if (run.monospace) FontFamily.Monospace else null,
            textDecoration = when {
                run.underline && run.strike ->
                    TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                run.underline -> TextDecoration.Underline
                run.strike -> TextDecoration.LineThrough
                else -> null
            }
        )
        val url = run.url
        if (url != null) {
            withLink(
                LinkAnnotation.Clickable(
                    tag = url,
                    styles = TextLinkStyles(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                    ),
                    linkInteractionListener = { onOpenUrl(url) }
                )
            ) {
                withStyle(style) { append(run.text) }
            }
        } else {
            withStyle(style) { append(run.text) }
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

private fun DocBlock.spacingAbove(): Dp = when (this) {
    is DocBlock.Heading -> 16.dp
    is DocBlock.SlideHeader -> 24.dp
    is DocBlock.Paragraph -> if (listMarker != null) 4.dp else 10.dp
    else -> 10.dp
}

private fun TextStyle.scaled(scale: Float): TextStyle =
    if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

private val MaxReadableWidth = 840.dp
