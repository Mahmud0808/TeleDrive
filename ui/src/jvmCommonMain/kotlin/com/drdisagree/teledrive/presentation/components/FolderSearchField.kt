package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .height(BAR_HEIGHT)
            .background(searchFill(), CircleShape)
            .padding(start = PICKER_ROW_INSET, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            modifier = Modifier.size(ICON_SIZE),
            tint = colors.onSurfaceVariant
        )

        SearchInput(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .onFocusChanged { onFocusChange(it.isFocused) }
        )

        IconButton(onClick = onClose, modifier = Modifier.size(CLOSE_SIZE)) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(Res.string.preview_pdf_close_search),
                modifier = Modifier.size(ICON_SIZE),
                tint = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val style = MaterialTheme.typography.bodyLarge
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier
            .focusRequester(focusRequester)
            .dpadExit(),
        decorationBox = { input ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.files_search),
                        style = style,
                        color = colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                input()
            }
        }
    )
}

@Composable
private fun searchFill(): Color = if (LocalLiquidGlass.current) {
    MaterialTheme.colorScheme.onSurface.copy(alpha = GLASS_FILL_ALPHA)
} else {
    MaterialTheme.colorScheme.surfaceContainerHighest
}

private val BAR_HEIGHT = 44.dp
private val CLOSE_SIZE = 40.dp
private val ICON_SIZE = 20.dp
private const val GLASS_FILL_ALPHA = 0.06f
