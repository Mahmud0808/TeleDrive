package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

val LocalFullNames = compositionLocalOf { false }

@Composable
internal fun nameMaxLines(): Int = if (LocalFullNames.current) Int.MAX_VALUE else 1
