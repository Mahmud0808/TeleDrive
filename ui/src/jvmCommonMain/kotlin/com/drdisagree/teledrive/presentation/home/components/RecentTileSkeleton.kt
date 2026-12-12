package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.skeleton.SkeletonBlock

@Composable
internal fun RecentTileSkeleton(brush: Brush) {
    Column(
        modifier = Modifier
            .width(112.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(6.dp)
    ) {
        SkeletonBlock(brush, Modifier.size(100.dp), MaterialTheme.shapes.medium)
        Spacer(Modifier.height(6.dp))
        SkeletonBlock(brush, Modifier.fillMaxWidth(0.8f).height(12.dp))
    }
}
