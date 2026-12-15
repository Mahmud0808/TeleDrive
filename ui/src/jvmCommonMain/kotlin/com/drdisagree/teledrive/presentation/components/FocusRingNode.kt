package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode

internal class FocusRingNode(var revision: MutableIntState) : DelegatingNode(), DrawModifierNode {

    private val target = delegate(FocusTargetModifierNode(focusability = Focusability.Never))

    override fun ContentDrawScope.draw() {
        revision.intValue
        drawContent()
        target.getFocusedRect()?.let { drawFocusRing(it) }
    }
}
