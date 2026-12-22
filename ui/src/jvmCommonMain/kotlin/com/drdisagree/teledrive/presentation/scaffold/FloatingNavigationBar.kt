package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.navigation.TopLevelDestination
import com.drdisagree.teledrive.presentation.DpRect

/** A single pill slides between items instead of each item drawing its own indicator. */
@Composable
internal fun FloatingNavigationBar(
    backdrop: GlassBackdrop?,
    selectedIndex: Int,
    onNavigate: (TopLevelDestination) -> Unit,
    slots: Map<Int, DpRect>,
    onSlotMeasured: (Int, DpRect) -> Unit
) {
    val entries = TopLevelDestination.entries

    val density = LocalDensity.current
    val selectedSlot = slots[selectedIndex]

    val pillX by animateDpAsState(
        targetValue = selectedSlot?.left ?: 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "pillX"
    )

    val pillWidth by animateDpAsState(
        targetValue = selectedSlot?.width ?: 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "pillWidth"
    )

    NavigationBarContainer(backdrop) {
        Box(
            modifier = Modifier
                .height(BAR_HEIGHT)
                .padding(horizontal = BAR_PADDING),
            contentAlignment = AbsoluteAlignment.CenterLeft
        ) {
            if (selectedSlot != null) {
                Box(
                    modifier = Modifier
                        .absoluteOffset(x = pillX)
                        .width(pillWidth)
                        .height(PILL_HEIGHT)
                        .then(
                            if (backdrop != null) {
                                Modifier.liquidGlass(
                                    backdrop,
                                    GlassStyles.indicator(MaterialTheme.colorScheme.secondaryContainer)
                                )
                            } else {
                                Modifier.background(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = CircleShape
                                )
                            }
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(ITEM_SPACING),
                verticalAlignment = Alignment.CenterVertically
            ) {
                entries.forEachIndexed { index, destination ->
                    NavigationPillItem(
                        destination = destination,
                        selected = index == selectedIndex,
                        onClick = { if (index != selectedIndex) onNavigate(destination) },
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            val left = with(density) {
                                coordinates.positionInParent().x.toDp()
                            }
                            val width = with(density) { coordinates.size.width.toDp() }

                            onSlotMeasured(index, DpRect(left, width))
                        }
                    )
                }
            }
        }
    }
}

private val BAR_HEIGHT = 64.dp
private val PILL_HEIGHT = 44.dp
private val BAR_PADDING = (BAR_HEIGHT - PILL_HEIGHT) / 2
private val ITEM_SPACING = 4.dp
