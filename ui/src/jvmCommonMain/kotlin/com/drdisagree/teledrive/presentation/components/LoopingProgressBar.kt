package com.drdisagree.teledrive.presentation.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoopingProgressBar(modifier: Modifier = Modifier) {
    val instance = remember { Any() }

    key(instance) {
        LinearWavyProgressIndicator(modifier = modifier)
    }
}
