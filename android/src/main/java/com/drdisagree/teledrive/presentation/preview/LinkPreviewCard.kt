package com.drdisagree.teledrive.presentation.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.LinkMetadata
import com.drdisagree.teledrive.presentation.preview.link.ArticleCard
import com.drdisagree.teledrive.presentation.preview.link.BareLink

/** A link with nothing to show stays a plain open action rather than an empty card. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SavedLink(
    url: String,
    onOpen: () -> Unit,
    loadMetadata: suspend (String) -> LinkMetadata?,
    modifier: Modifier = Modifier,
    textScale: Float = 1f
) {
    val state by produceState<LinkState>(initialValue = LinkState.Loading, url) {
        val metadata = loadMetadata(url)
        value = when {
            metadata == null -> LinkState.Bare
            metadata.title == null &&
                    metadata.description == null &&
                    metadata.imagePath == null -> LinkState.Bare

            else -> LinkState.Article(metadata)
        }
    }

    when (val current = state) {
        LinkState.Loading -> Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(SPINNER_SIZE),
                strokeWidth = SPINNER_STROKE
            )
        }

        LinkState.Bare -> BareLink(url, onOpen, textScale, modifier)
        is LinkState.Article -> ArticleCard(url, current.metadata, onOpen, textScale, modifier)
    }
}

private val SPINNER_SIZE = 22.dp
private val SPINNER_STROKE = 2.dp
