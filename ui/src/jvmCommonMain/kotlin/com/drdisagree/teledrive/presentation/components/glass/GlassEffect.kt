package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.graphics.RenderEffect

internal expect val liquidGlassSupported: Boolean

internal expect fun liquidGlassEffect(spec: GlassEffectSpec): RenderEffect?

internal expect fun glassBlurEffect(sigma: Float): RenderEffect?
