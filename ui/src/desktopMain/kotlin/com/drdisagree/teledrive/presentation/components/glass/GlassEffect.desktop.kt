package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val lensRuntimeEffect: RuntimeEffect? by lazy {
    runCatching { RuntimeEffect.makeForShader(LIQUID_GLASS_SHADER) }.getOrNull()
}

internal actual val liquidGlassSupported: Boolean = true

internal actual fun liquidGlassEffect(spec: GlassEffectSpec): RenderEffect? {
    val effect = lensRuntimeEffect ?: return null
    val builder = RuntimeShaderBuilder(effect).apply {
        uniform("center", spec.centerX, spec.centerY)
        uniform("halfSize", spec.halfWidth, spec.halfHeight)
        uniform("radius", spec.cornerRadius)
        uniform("thickness", spec.thickness)
        uniform("intensity", GlassTuning.REFRACT_INTENSITY)
        uniform("index", GlassTuning.REFRACT_INDEX)
        uniform("tint", spec.tintRed, spec.tintGreen, spec.tintBlue, spec.tintAlpha)
    }

    val saturated = ImageFilter.makeColorFilter(
        ColorFilter.makeMatrix(saturationMatrix(spec.saturation)),
        blur(spec.blurSigma),
        null
    )

    return ImageFilter.makeRuntimeShader(builder, "content", saturated).asComposeRenderEffect()
}

internal actual fun glassBlurEffect(sigma: Float): RenderEffect? =
    blur(sigma).asComposeRenderEffect()

private fun blur(sigma: Float): ImageFilter =
    ImageFilter.makeBlur(sigma, sigma, FilterTileMode.CLAMP, null, null)

private fun saturationMatrix(saturation: Float): ColorMatrix {
    val inverse = 1f - saturation
    val r = 0.213f * inverse
    val g = 0.715f * inverse
    val b = 0.072f * inverse

    return ColorMatrix(
        r + saturation, g, b, 0f, 0f,
        r, g + saturation, b, 0f, 0f,
        r, g, b + saturation, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}
