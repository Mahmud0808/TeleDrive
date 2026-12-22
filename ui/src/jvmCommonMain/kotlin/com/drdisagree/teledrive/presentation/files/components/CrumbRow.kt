package com.drdisagree.teledrive.presentation.files.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import com.drdisagree.teledrive.presentation.files.FolderCrumb

@Composable
internal fun CrumbRow(
    collapsed: List<FolderCrumb>,
    inline: List<FolderCrumb>,
    showCollapsed: Boolean,
    onShowCollapsed: (Boolean) -> Unit,
    onOpen: (String?) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (collapsed.isNotEmpty()) {
            Box {
                CrumbLabel(
                    text = "…",
                    current = false,
                    onClick = { onShowCollapsed(true) }
                )

                GlassDropdownMenu(
                    expanded = showCollapsed,
                    onDismissRequest = { onShowCollapsed(false) }
                ) {
                    FocusRingHost {
                        collapsed.forEach { crumb ->
                            DropdownMenuItem(
                                text = { Text(crumb.name.resolve()) },
                                onClick = {
                                    onShowCollapsed(false)
                                    onOpen(crumb.id)
                                }
                            )
                        }
                    }
                }
            }
            CrumbSeparator()
        }

        inline.forEachIndexed { index, crumb ->
            if (index > 0) CrumbSeparator()
            CrumbLabel(
                text = crumb.name.resolve(),
                current = index == inline.lastIndex,
                onClick = { onOpen(crumb.id) },
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
