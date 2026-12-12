package com.drdisagree.teledrive.presentation.preview.documentview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.presentation.preview.document.DocBlock
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_slide
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DocBlockView(block: DocBlock, textScale: Float, onOpenUrl: (String) -> Unit) {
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
