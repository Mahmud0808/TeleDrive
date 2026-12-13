package com.drdisagree.teledrive.presentation.preview.documentview

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.drdisagree.teledrive.presentation.preview.document.TextRun

@Composable
internal fun RunsText(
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
