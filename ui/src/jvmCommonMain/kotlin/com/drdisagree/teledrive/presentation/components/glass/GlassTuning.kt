package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.unit.dp

internal object GlassTuning {
    val BLUR_RADIUS = 7.dp
    const val SATURATION = 3f
    const val REFRACT_INTENSITY = 0.75f
    const val REFRACT_INDEX = 1.5f
    val MAX_THICKNESS = 11.dp
    const val THICKNESS_DIVISOR = 5f

    fun downsample(density: Float): Float = (density * DOWNSAMPLE_PER_DENSITY).coerceIn(1f, MAX_DOWNSAMPLE)

    fun blurSigma(radius: Float): Float = radius * 0.57735f + 0.5f

    private const val DOWNSAMPLE_PER_DENSITY = 1.8f
    private const val MAX_DOWNSAMPLE = 5f
}
