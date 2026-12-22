package com.drdisagree.teledrive.presentation.search.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass

@Composable
internal fun SearchFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    leadingIcon: ImageVector? = null
) {
    val backdrop = LocalGlassBackdrop.current
    val icon: (@Composable () -> Unit)? = leadingIcon?.let { vector ->
        { Icon(vector, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
    }

    if (backdrop == null) {
        FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, leadingIcon = icon)
        return
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(label) },
            leadingIcon = icon,
            shape = CircleShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = Color.Transparent,
                selectedContainerColor = Color.Transparent
            ),
            modifier = Modifier.liquidGlass(
                backdrop,
                if (selected) {
                    GlassStyles.indicator(MaterialTheme.colorScheme.secondaryContainer)
                } else {
                    GlassStyles.toolbarButton()
                }
            )
        )
    }
}
