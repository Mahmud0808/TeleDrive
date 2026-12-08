package com.drdisagree.teledrive.presentation.theme

import androidx.compose.ui.graphics.Color
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle
import com.materialkolor.PaletteStyle

val ThemeColor.seedColor: Color
    get() = when (this) {
        ThemeColor.AUTO, ThemeColor.BLUE -> Color(0xFF2397FB)
        ThemeColor.TEAL -> Color(0xFF009688)
        ThemeColor.GREEN -> Color(0xFF4CAF50)
        ThemeColor.YELLOW -> Color(0xFFFFC107)
        ThemeColor.ORANGE -> Color(0xFFF57C00)
        ThemeColor.RED -> Color(0xFFE53935)
        ThemeColor.PINK -> Color(0xFFEC407A)
        ThemeColor.PURPLE -> Color(0xFF673AB7)
        ThemeColor.INDIGO -> Color(0xFF3F51B5)
        ThemeColor.BROWN -> Color(0xFF795548)
    }

val ThemeStyle.paletteStyle: PaletteStyle
    get() = when (this) {
        ThemeStyle.TONAL_SPOT -> PaletteStyle.TonalSpot
        ThemeStyle.VIBRANT -> PaletteStyle.Vibrant
        ThemeStyle.EXPRESSIVE -> PaletteStyle.Expressive
        ThemeStyle.NEUTRAL -> PaletteStyle.Neutral
        ThemeStyle.MONOCHROME -> PaletteStyle.Monochrome
        ThemeStyle.FIDELITY -> PaletteStyle.Fidelity
        ThemeStyle.CONTENT -> PaletteStyle.Content
        ThemeStyle.RAINBOW -> PaletteStyle.Rainbow
        ThemeStyle.FRUIT_SALAD -> PaletteStyle.FruitSalad
    }
