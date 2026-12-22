package com.drdisagree.teledrive.presentation.gallery.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.gallery.GalleryTab
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GalleryTabSelector(
    selected: GalleryTab,
    onSelect: (GalleryTab) -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    val compact = LocalPlatformCapabilities.current.usesPointerSelection

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (backdrop != null) {
            GlassToolbarItem(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                TabButtons(selected, onSelect, backdrop, compact)
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                TabButtons(selected, onSelect, null, compact)
            }
        }
    }
}
