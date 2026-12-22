package com.drdisagree.teledrive.presentation.channels

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

internal object DrivePictureRenderer {

    private const val ICON_FRACTION = 0.5f

    fun render(icon: Painter, background: Color, size: Int): IntArray {
        val bitmap = ImageBitmap(size, size)
        val side = size.toFloat()
        val iconSide = side * ICON_FRACTION
        val inset = (side - iconSide) / 2

        CanvasDrawScope().draw(
            Density(1f),
            LayoutDirection.Ltr,
            Canvas(bitmap),
            Size(side, side)
        ) {
            drawRect(background)
            translate(inset, inset) {
                with(icon) {
                    draw(Size(iconSide, iconSide), colorFilter = ColorFilter.tint(Color.White))
                }
            }
        }

        val pixels = IntArray(size * size)
        bitmap.readPixels(pixels)
        return pixels
    }
}
