package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.node.ModifierNodeElement

internal data class LiquidGlassElement(
    val backdrop: GlassBackdrop,
    val style: GlassStyle
) : ModifierNodeElement<LiquidGlassNode>() {

    override fun create() = LiquidGlassNode(backdrop, style)

    override fun update(node: LiquidGlassNode) {
        node.update(backdrop, style)
    }
}
