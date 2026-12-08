package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.ModifierNodeElement

internal data class GlassFadeElement(
    val backdrop: GlassBackdrop,
    val background: Color
) : ModifierNodeElement<GlassFadeNode>() {

    override fun create() = GlassFadeNode(backdrop, background)

    override fun update(node: GlassFadeNode) {
        node.update(backdrop, background)
    }
}
