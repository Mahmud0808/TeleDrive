package com.drdisagree.teledrive.presentation

import com.drdisagree.teledrive.domain.model.AppTheme
import com.drdisagree.teledrive.domain.model.AppLanguage
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle

data class AppUiState(
    val loading: Boolean = true,
    val onboardingComplete: Boolean = false,
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeColor: ThemeColor? = null,
    val themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    val pureBlack: Boolean = false,
    val liquidGlass: Boolean = false,
    val compactLayout: Boolean = false,
    val showFullNames: Boolean = false,
    val folderSizeBelowCount: Boolean = false,
    val locked: Boolean = false,
    val hiddenLocked: Boolean = false
)
