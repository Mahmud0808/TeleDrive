package com.drdisagree.teledrive.presentation.components.glass

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassStyles {

    @Composable
    @ReadOnlyComposable
    fun bar(cornerRadius: Dp?, color: Color): GlassStyle = if (isDark()) {
        GlassStyle(
            cornerRadius = cornerRadius,
            tint = color.copy(alpha = TINT_ALPHA),
            rimTopWidth = 0.4.dp,
            rimBottomWidth = 0.4.dp,
            rimTopColor = Color(0x06FFFFFF),
            rimBottomColor = Color(0x11FFFFFF),
            shadowColor = Color(0x04FFFFFF),
            shadowRadius = 2.667.dp,
            shadowOffsetY = 0.85.dp
        )
    } else {
        GlassStyle(
            cornerRadius = cornerRadius,
            tint = color.copy(alpha = TINT_ALPHA),
            rimTopWidth = 0.4.dp,
            rimBottomWidth = 0.4.dp,
            rimTopColor = Color(0x11000000),
            rimBottomColor = Color(0x20000000),
            shadowColor = Color(0x20000000),
            shadowRadius = 2.667.dp,
            shadowOffsetY = 0.85.dp
        )
    }

    @Composable
    @ReadOnlyComposable
    fun indicator(color: Color): GlassStyle = bar(null, color).copy(
        shadowColor = Color.Transparent
    )

    @Composable
    @ReadOnlyComposable
    fun toolbarButton(): GlassStyle {
        val tint = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = TINT_ALPHA)

        return if (isDark()) {
            GlassStyle(
                cornerRadius = null,
                tint = tint,
                rimTopWidth = 0.55.dp,
                rimBottomWidth = 0.55.dp,
                rimTopColor = Color(0x20FFFFFF),
                rimBottomColor = Color(0x14FFFFFF),
                shadowColor = Color.Transparent,
                shadowRadius = 0.dp,
                shadowOffsetY = 0.dp
            )
        } else {
            GlassStyle(
                cornerRadius = null,
                tint = tint,
                rimTopWidth = 0.55.dp,
                rimBottomWidth = 0.55.dp,
                rimTopColor = Color(0xFFFFFFFF),
                rimBottomColor = Color(0xFFFFFFFF),
                shadowColor = Color(0x16333333),
                shadowRadius = 8.dp,
                shadowOffsetY = 2.33.dp
            )
        }
    }

    @Composable
    @ReadOnlyComposable
    fun menu(cornerRadius: Dp): GlassStyle = toolbarButton().copy(cornerRadius = cornerRadius)

    @Composable
    @ReadOnlyComposable
    fun dialog(cornerRadius: Dp, color: Color): GlassStyle =
        menu(cornerRadius).copy(tint = color.copy(alpha = TINT_ALPHA))

    @Composable
    @ReadOnlyComposable
    private fun isDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    private const val TINT_ALPHA = 0.85f
}
