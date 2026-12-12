package com.drdisagree.teledrive.presentation.common.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.drdisagree.teledrive.core.files.Urls
import com.drdisagree.teledrive.presentation.common.URL_TAG

private val INLINE_PATTERN = Regex(
    """\[([^\]]+)\]\(([^)]+)\)|\*\*(.+?)\*\*|~~(.+?)~~|`([^`]+)`|_(.+?)_|\*([^*]+)\*"""
)

internal fun inlineMarkdown(line: String, linkColor: Color): AnnotatedString =
    buildAnnotatedString { appendMarkdown(line, linkColor, 0) }

/**
 * Styles nest, so wrapped text is parsed again; code is the exception, since Markdown inside it
 * stays as written.
 */
private fun AnnotatedString.Builder.appendMarkdown(
    line: String,
    linkColor: Color,
    depth: Int
) {
    if (depth >= MAX_NESTING) {
        appendPlain(line, linkColor)
        return
    }
    var cursor = 0
    INLINE_PATTERN.findAll(line).forEach { match ->
        appendPlain(line.substring(cursor, match.range.first), linkColor)
        val (label, url, bold, strike, code, italic) = match.destructured
        val starred = match.groupValues[7]
        when {
            url.isNotEmpty() -> {
                pushStringAnnotation(URL_TAG, Urls.normalize(url))
                withLinkStyle(linkColor) { appendMarkdown(label, linkColor, depth + 1) }
                pop()
            }

            bold.isNotEmpty() ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendMarkdown(bold, linkColor, depth + 1)
                }

            strike.isNotEmpty() ->
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    appendMarkdown(strike, linkColor, depth + 1)
                }

            code.isNotEmpty() ->
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(code) }

            italic.isNotEmpty() ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendMarkdown(italic, linkColor, depth + 1)
                }

            starred.isNotEmpty() ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendMarkdown(starred, linkColor, depth + 1)
                }
        }
        cursor = match.range.last + 1
    }
    appendPlain(line.substring(cursor), linkColor)
}

private fun AnnotatedString.Builder.appendPlain(
    segment: String,
    linkColor: Color
) {
    var cursor = 0
    Urls.PATTERN.findAll(segment).forEach { match ->
        append(segment.substring(cursor, match.range.first))
        val url = match.value.trimEnd('.', ',', ';', ':')
        pushStringAnnotation(URL_TAG, Urls.normalize(url))
        withLinkStyle(linkColor) { append(url) }
        pop()
        cursor = match.range.first + url.length
    }
    append(segment.substring(cursor))
}

private inline fun AnnotatedString.Builder.withLinkStyle(
    linkColor: Color,
    block: () -> Unit
) {
    withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) { block() }
}

private inline fun AnnotatedString.Builder.withStyle(
    style: SpanStyle,
    block: () -> Unit
) {
    val index = pushStyle(style)
    block()
    pop(index)
}
