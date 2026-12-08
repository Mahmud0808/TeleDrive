package com.drdisagree.teledrive.presentation.components.glass

import org.jetbrains.skia.RuntimeEffect
import org.junit.Assert.assertNotNull
import org.junit.Test

class LiquidGlassShaderTest {

    @Test
    fun `the lens shader compiles`() {
        RuntimeEffect.makeForShader(LIQUID_GLASS_SHADER)
    }

    @Test
    fun `every uniform the effect sets exists`() {
        val spec = GlassEffectSpec(
            centerX = 40f,
            centerY = 12f,
            halfWidth = 40f,
            halfHeight = 12f,
            cornerRadius = 12f,
            thickness = 4f,
            tintRed = 0.85f,
            tintGreen = 0.85f,
            tintBlue = 0.85f,
            tintAlpha = 0.85f,
            blurSigma = 2f,
            saturation = 3f
        )

        assertNotNull(liquidGlassEffect(spec))
    }
}
