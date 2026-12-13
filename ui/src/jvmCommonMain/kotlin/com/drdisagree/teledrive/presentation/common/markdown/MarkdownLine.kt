package com.drdisagree.teledrive.presentation.common.markdown

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.URL_TAG

@Composable
internal fun MarkdownLine(
    line: String,
    style: TextStyle,
    linkColor: Color,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val annotated = inlineMarkdown(line, linkColor)
    val onSurface = MaterialTheme.colorScheme.onSurface
    @Suppress("DEPRECATION")
    ClickableText(
        text = annotated,
        style = style.copy(color = style.color.takeOrElse { onSurface }),
        modifier = modifier.padding(vertical = 2.dp),
        onClick = { offset ->
            annotated.getStringAnnotations(URL_TAG, offset, offset)
                .firstOrNull()
                ?.let { onOpenUrl(it.item) }
        }
    )
}

private fun Color.takeOrElse(fallback: () -> Color): Color =
    if (this == Color.Unspecified) fallback() else this
