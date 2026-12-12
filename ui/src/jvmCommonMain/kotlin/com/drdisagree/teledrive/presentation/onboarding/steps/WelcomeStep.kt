package com.drdisagree.teledrive.presentation.onboarding.steps

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_name
import com.drdisagree.teledrive.resources.ic_launcher_monochrome
import com.drdisagree.teledrive.resources.onboarding_files_live_own_private
import com.drdisagree.teledrive.resources.onboarding_get_started
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.drdisagree.teledrive.presentation.onboarding.components.OnboardingPage
import com.drdisagree.teledrive.presentation.onboarding.components.BigButton

@Composable
internal fun WelcomeStep(onContinue: () -> Unit) {
    OnboardingPage(
        iconPainter = painterResource(Res.drawable.ic_launcher_monochrome),
        title = stringResource(Res.string.app_name),
        description = stringResource(Res.string.onboarding_files_live_own_private)
    ) {
        BigButton(label = stringResource(Res.string.onboarding_get_started), onClick = onContinue)
    }
}
