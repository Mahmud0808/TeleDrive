package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_search
import com.drdisagree.teledrive.resources.preview_pdf_close_search
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FolderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .height(BAR_HEIGHT)
            .background(searchFill(), CircleShape)
            .padding(end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchTextField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(Res.string.files_search),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChange(it.isFocused) }
        )

        IconButton(onClick = onClose, modifier = Modifier.size(CLOSE_SIZE)) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(Res.string.preview_pdf_close_search),
                modifier = Modifier.size(SEARCH_ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun searchFill(): Color = if (LocalLiquidGlass.current) {
    MaterialTheme.colorScheme.onSurface.copy(alpha = GLASS_FILL_ALPHA)
} else {
    MaterialTheme.colorScheme.surfaceContainerHighest
}

private val BAR_HEIGHT = 44.dp
private val CLOSE_SIZE = 40.dp
private const val GLASS_FILL_ALPHA = 0.06f
