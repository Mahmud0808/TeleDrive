package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.min

internal class LiquidGlassNode(
    private var backdrop: GlassBackdrop,
    private var style: GlassStyle
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var glassLayer: GraphicsLayer? = null
    private var shadowLayer: GraphicsLayer? = null
    private var positionOnScreen = Offset.Zero
    private var effectSpec: GlassEffectSpec? = null
    private var effect: RenderEffect? = null
    private var shapeKey: Any? = null
    private var outline = Path()
    private var rimTop = Path()
    private var rimBottom = Path()
    private var shadowRadius = -1f
    private var shadowEffect: RenderEffect? = null

    override fun onAttach() {
        val context = requireGraphicsContext()
        glassLayer = context.createGraphicsLayer()
        shadowLayer = context.createGraphicsLayer()
    }

    override fun onDetach() {
        val context = requireGraphicsContext()
        glassLayer?.let(context::releaseGraphicsLayer)
        shadowLayer?.let(context::releaseGraphicsLayer)
        glassLayer = null
        shadowLayer = null
    }

    fun update(backdrop: GlassBackdrop, style: GlassStyle) {
        this.backdrop = backdrop
        this.style = style
        shapeKey = null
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
        if (size.minDimension <= 0f) return drawContent()

        val corner = (style.cornerRadius?.toPx() ?: (size.height / 2)).coerceAtMost(size.minDimension / 2)

        updateShape(corner)
        drawShadow(corner)
        drawGlass(corner)
        drawPath(rimTop, style.rimTopColor)
        drawPath(rimBottom, style.rimBottomColor)
        drawContent()
    }

    private fun DrawScope.updateShape(corner: Float) {
        val key = Triple(size, corner, style)
        if (key == shapeKey) return

        shapeKey = key
        outline = roundedPath(Offset.Zero, corner)
        val topRim = style.rimTopWidth.toPx().coerceAtLeast(MIN_RIM_PX)
        val bottomRim = style.rimBottomWidth.toPx().coerceAtLeast(MIN_RIM_PX)

        rimTop = Path().apply {
            op(outline, roundedPath(Offset(0f, topRim), corner), PathOperation.Difference)
        }

        rimBottom = Path().apply {
            op(outline, roundedPath(Offset(0f, -bottomRim), corner), PathOperation.Difference)
        }
    }

    private fun DrawScope.roundedPath(offset: Offset, corner: Float): Path = Path().apply {
        addRoundRect(
            RoundRect(
                left = offset.x,
                top = offset.y,
                right = offset.x + size.width,
                bottom = offset.y + size.height,
                cornerRadius = CornerRadius(corner)
            )
        )
    }

    private fun DrawScope.drawShadow(corner: Float) {
        val layer = shadowLayer ?: return
        if (style.shadowColor.alpha <= 0f) return

        val radius = style.shadowRadius.toPx()
        val margin = ceil(radius * 3).toInt()
        if (radius != shadowRadius) {
            shadowRadius = radius
            shadowEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
        }

        layer.renderEffect = shadowEffect

        val color = style.shadowColor
        val shapeSize = size
        val topLeft = Offset(margin.toFloat(), margin + style.shadowOffsetY.toPx())
        layer.record(IntSize(size.width.toInt() + margin * 2, size.height.toInt() + margin * 2)) {
            drawRoundRect(
                color = color,
                topLeft = topLeft,
                size = shapeSize,
                cornerRadius = CornerRadius(corner)
            )
        }

        translate(-margin.toFloat(), -margin.toFloat()) { drawLayer(layer) }
    }

    private fun DrawScope.drawGlass(corner: Float) {
        val layer = glassLayer ?: return
        val scale = GlassTuning.downsample(density)
        val shift = positionOnScreen - backdrop.origin

        layer.renderEffect = effectFor(corner)
        layer.record(
            IntSize(
                ceil(size.width / scale).toInt().coerceAtLeast(1),
                ceil(size.height / scale).toInt().coerceAtLeast(1)
            )
        ) {
            scale(1f / scale, pivot = Offset.Zero) {
                translate(-shift.x, -shift.y) { drawLayer(backdrop.layer) }
            }
        }

        clipPath(outline) {
            scale(scale, pivot = Offset.Zero) { drawLayer(layer) }
        }
    }

    private fun DrawScope.effectFor(corner: Float): RenderEffect? {
        val scale = GlassTuning.downsample(density)
        val thickness = min(
            GlassTuning.MAX_THICKNESS.toPx(),
            size.minDimension / GlassTuning.THICKNESS_DIVISOR
        ).coerceAtLeast(1f)

        val tint = style.tint
        val spec = GlassEffectSpec(
            centerX = size.width / 2 / scale,
            centerY = size.height / 2 / scale,
            halfWidth = size.width / 2 / scale,
            halfHeight = size.height / 2 / scale,
            cornerRadius = corner / scale,
            thickness = thickness / scale,
            tintRed = tint.red * tint.alpha,
            tintGreen = tint.green * tint.alpha,
            tintBlue = tint.blue * tint.alpha,
            tintAlpha = tint.alpha,
            blurSigma = GlassTuning.blurSigma(GlassTuning.BLUR_RADIUS.toPx()) / scale,
            saturation = GlassTuning.SATURATION
        )

        if (spec != effectSpec) {
            effectSpec = spec
            effect = liquidGlassEffect(spec)
        }

        return effect
    }

}

private const val MIN_RIM_PX = 1f
