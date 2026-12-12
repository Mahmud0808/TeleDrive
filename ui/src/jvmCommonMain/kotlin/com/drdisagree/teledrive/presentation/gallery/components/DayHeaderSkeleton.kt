package com.drdisagree.teledrive.presentation.gallery.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.skeleton.SkeletonBlock

@Composable
internal fun DayHeaderSkeleton(brush: Brush) {
    Box(
        modifier = Modifier
            .padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
            .height(20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        SkeletonBlock(brush, Modifier.width(96.dp).height(14.dp))
    }
}
