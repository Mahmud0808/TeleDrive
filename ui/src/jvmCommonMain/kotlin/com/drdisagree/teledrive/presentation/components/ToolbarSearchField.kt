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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_clear
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ToolbarSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val fill = if (LocalGlassBackdrop.current != null) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }

    GlassToolbarItem {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .background(fill, CircleShape)
                .padding(start = 4.dp, end = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchTextField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = placeholder,
                modifier = modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            if (query.isNotEmpty()) {
                ClearAction { onQueryChange("") }
            }
        }
    }
}

@Composable
private fun ClearAction(onClear: () -> Unit) {
    val label = stringResource(Res.string.common_clear)

    IconTooltip(label = label) {
        IconButton(onClick = onClear, modifier = Modifier.size(CLEAR_SIZE)) {
            Icon(
                Icons.Filled.Close,
                contentDescription = label,
                modifier = Modifier.size(SEARCH_ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val BAR_HEIGHT = 46.dp
private val CLEAR_SIZE = 40.dp
