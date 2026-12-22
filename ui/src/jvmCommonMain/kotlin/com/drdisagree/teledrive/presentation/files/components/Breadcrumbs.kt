package com.drdisagree.teledrive.presentation.files.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.files.FolderCrumb

/** Deep trees keep only the last three folders inline, so the row never grows past one line. */
@Composable
internal fun Breadcrumbs(
    crumbs: List<FolderCrumb>,
    onOpen: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCollapsed by remember { mutableStateOf(false) }
    val inlineCount = INLINE_CRUMBS.coerceAtMost(crumbs.size)
    val collapsed = crumbs.dropLast(inlineCount)
    val inline = crumbs.takeLast(inlineCount)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        val row = @Composable {
            CrumbRow(
                collapsed = collapsed,
                inline = inline,
                showCollapsed = showCollapsed,
                onShowCollapsed = { showCollapsed = it },
                onOpen = onOpen
            )
        }

        if (LocalGlassBackdrop.current != null) {
            GlassToolbarItem(
                contentPadding = PaddingValues(horizontal = 6.dp),
                minSize = CRUMB_PILL_HEIGHT,
                content = row
            )
        } else {
            Box(
                modifier = Modifier
                    .heightIn(min = CRUMB_PILL_HEIGHT)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
                content = { row() }
            )
        }
    }
}

private const val INLINE_CRUMBS = 3
private val CRUMB_PILL_HEIGHT = 32.dp
