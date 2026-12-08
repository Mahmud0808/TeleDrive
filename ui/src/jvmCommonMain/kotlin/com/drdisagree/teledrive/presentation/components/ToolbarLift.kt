package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop

@Composable
fun rememberToolbarLift(scrollState: ScrollableState): State<Boolean> = remember(scrollState) {
    derivedStateOf { scrollState.canScrollBackward }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassAwareTopAppBarColors(): TopAppBarColors = when {
    LocalGlassBackdrop.current != null -> TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent
    )

    else -> TopAppBarDefaults.topAppBarColors()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun liftedTopAppBarColors(lifted: Boolean): TopAppBarColors = when {
    LocalGlassBackdrop.current != null -> TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent
    )

    else -> TopAppBarDefaults.topAppBarColors(
        containerColor = if (lifted) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        }
    )
}
