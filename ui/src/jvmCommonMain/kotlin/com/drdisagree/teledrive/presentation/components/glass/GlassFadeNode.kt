package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

internal class GlassFadeNode(
    private var backdrop: GlassBackdrop,
    private var background: Color
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var blurLayer: GraphicsLayer? = null
    private var fadeLayer: GraphicsLayer? = null
    private var positionOnScreen = Offset.Zero
    private var blurSigma = -1f
    private var blurEffect: RenderEffect? = null

    override fun onAttach() {
        val context = requireGraphicsContext()
        blurLayer = context.createGraphicsLayer()
        fadeLayer = context.createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }

    override fun onDetach() {
        val context = requireGraphicsContext()
        blurLayer?.let(context::releaseGraphicsLayer)
        fadeLayer?.let(context::releaseGraphicsLayer)
        blurLayer = null
        fadeLayer = null
    }

    fun update(backdrop: GlassBackdrop, background: Color) {
        this.backdrop = backdrop
        this.background = background
        invalidateDraw()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val position = coordinates.positionOnScreen()
        if (position != positionOnScreen) {
            positionOnScreen = position
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val blur = blurLayer
        val fade = fadeLayer
        if (blur == null || fade == null || size.minDimension <= 0f) return drawContent()

        val scale = GlassTuning.downsample(density)
        val shift = positionOnScreen - backdrop.origin
        val sigma = GlassTuning.blurSigma(GlassTuning.BLUR_RADIUS.toPx()) / scale
        if (sigma != blurSigma) {
            blurSigma = sigma
            blurEffect = glassBlurEffect(sigma)
        }

        blur.renderEffect = blurEffect
        blur.record(
            IntSize(
                ceil(size.width / scale).toInt().coerceAtLeast(1),
                ceil(size.height / scale).toInt().coerceAtLeast(1)
            )
        ) {
            scale(1f / scale, pivot = Offset.Zero) {
                translate(-shift.x, -shift.y) { drawLayer(backdrop.layer) }
            }
        }

        val height = size.height
        val mask = fadeBrush(1f, height, MASK_FADE.toPx())
        fade.record {
            drawRect(background.copy(alpha = 1f))
            scale(scale, pivot = Offset.Zero) { drawLayer(blur) }
            drawRect(mask, blendMode = BlendMode.DstIn)
        }

        drawLayer(fade)
        drawRect(fadeBrush(OVERLAY_ALPHA, height, OVERLAY_FADE.toPx()))
        drawContent()
    }

    private fun fadeBrush(alpha: Float, height: Float, fadeLength: Float): Brush {
        val start = ((height - fadeLength) / height).coerceIn(0f, 1f)
        val stops = buildList {
            add(0f to background.copy(alpha = alpha))
            for (i in 0 until FADE_STOPS) {
                val x = i / (FADE_STOPS - 1f)
                val remaining = 1f - EASING.transform(x)
                add(start + x * (1f - start) to background.copy(alpha = alpha * remaining))
            }
        }

        return Brush.verticalGradient(*stops.toTypedArray(), startY = 0f, endY = height)
    }

    private companion object {
        val EASING = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
        const val FADE_STOPS = 8
        const val OVERLAY_ALPHA = 160f / 255f
        val MASK_FADE = 32.dp
        val OVERLAY_FADE = 56.dp
    }
}
