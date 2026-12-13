package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.skeleton.SkeletonBlock

@Composable
internal fun SectionHeaderSkeleton(brush: Brush) {
    SkeletonBlock(brush, Modifier.width(96.dp).height(18.dp))
}
