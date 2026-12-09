package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle
import com.materialkolor.rememberDynamicColorScheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeleDriveTheme(
    darkTheme: Boolean = systemDarkTheme(),
    themeColor: ThemeColor? = null,
    themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val useSystem = themeColor == null || themeColor == ThemeColor.AUTO
    val baseScheme = (if (useSystem) platformColorScheme(darkTheme) else null)
        ?: rememberDynamicColorScheme(
            seedColor = (themeColor ?: ThemeColor.BLUE).seedColor,
            isDark = darkTheme,
            style = themeStyle.paletteStyle
        )
    val colorScheme = if (darkTheme && pureBlack) baseScheme.toPureBlack() else baseScheme

    PlatformThemeSideEffects(darkTheme)

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = TeleDriveTypography,
        shapes = TeleDriveShapes,
        content = content
    )
}
