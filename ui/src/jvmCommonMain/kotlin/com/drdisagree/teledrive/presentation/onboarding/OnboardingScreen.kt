package com.drdisagree.teledrive.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.onboarding_step
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import com.drdisagree.teledrive.presentation.onboarding.steps.ChannelSelectStep
import com.drdisagree.teledrive.presentation.onboarding.steps.WelcomeStep
import com.drdisagree.teledrive.presentation.onboarding.steps.CredentialsStep
import com.drdisagree.teledrive.presentation.onboarding.steps.QrStep
import com.drdisagree.teledrive.presentation.onboarding.steps.PhoneStep
import com.drdisagree.teledrive.presentation.onboarding.steps.EmailAddressStep
import com.drdisagree.teledrive.presentation.onboarding.steps.EmailCodeStep
import com.drdisagree.teledrive.presentation.onboarding.steps.CodeStep
import com.drdisagree.teledrive.presentation.onboarding.steps.PasswordStep
import com.drdisagree.teledrive.presentation.onboarding.steps.PermissionsStep
import com.drdisagree.teledrive.presentation.onboarding.steps.BackupSetupStep
import com.drdisagree.teledrive.presentation.onboarding.components.StepHeader

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    onOpenProxy: () -> Unit,
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.step == OnboardingStep.DONE) {
        onFinished()
        return
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .imePadding()
        ) {
            Spacer(Modifier.height(20.dp))
            StepHeader(
                step = state.step,
                modifier = Modifier.padding(horizontal = PAGE_PADDING)
            )

            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val availableHeight = maxHeight

                Box {
                    val pageScroll = rememberScrollState()
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

                    Column(
                        modifier = Modifier
                            .verticalScroll(pageScroll)
                            .heightIn(min = availableHeight),
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                            targetState = state.step,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val spec = tween<IntOffset>(
                                    durationMillis = STEP_SLIDE_MS,
                                    easing = EmphasizedEasing
                                )

                                slideInHorizontally(spec) { width ->
                                    if (forward != rtl) width else -width
                                }.togetherWith(
                                    slideOutHorizontally(spec) { width ->
                                        if (forward != rtl) -width else width
                                    }
                                ).using(SizeTransform(clip = true) { _, _ -> snap() })
                            },
                            label = stringResource(Res.string.onboarding_step)
                        ) { step ->
                            when (step) {
                                OnboardingStep.WELCOME -> WelcomeStep(onContinue = viewModel::start)
                                OnboardingStep.API_CREDENTIALS -> CredentialsStep(
                                    working = state.working,
                                    error = state.error,
                                    onSubmit = viewModel::submitCredentials
                                )

                                OnboardingStep.EMAIL_ADDRESS -> EmailAddressStep(
                                    working = state.working,
                                    error = state.error,
                                    onSubmit = viewModel::submitEmailAddress
                                )

                                OnboardingStep.EMAIL_CODE -> EmailCodeStep(
                                    working = state.working,
                                    error = state.error,
                                    emailPattern = state.codePhoneNumber,
                                    codeLength = state.codeLength,
                                    onSubmit = viewModel::submitEmailCode
                                )

                                OnboardingStep.PHONE -> if (state.qrMode) {
                                    QrStep(
                                        working = state.working,
                                        error = state.error,
                                        link = state.qrLink,
                                        onCancel = viewModel::cancelQrLogin
                                    )
                                } else PhoneStep(
                                    countries = state.countries,
                                    selectedCountry = state.selectedCountry,
                                    countryLoadState = state.countryLoadState,
                                    onLoadCountries = viewModel::loadCountries,
                                    onSelectCountry = viewModel::selectCountry,
                                    onUseQrCode = viewModel::startQrLogin,
                                    onOpenProxy = onOpenProxy,
                                    working = state.working,
                                    error = state.error,
                                    registrationRequired = state.registrationRequired,
                                    onSubmit = viewModel::submitPhone
                                )

                                OnboardingStep.CODE -> CodeStep(
                                    working = state.working,
                                    error = state.error,
                                    phoneNumber = state.codePhoneNumber,
                                    channel = state.codeChannel,
                                    codeLength = state.codeLength,
                                    onSubmit = viewModel::submitCode,
                                    onResend = viewModel::resendCode
                                )

                                OnboardingStep.PASSWORD -> PasswordStep(
                                    working = state.working,
                                    error = state.error,
                                    hint = state.passwordHint,
                                    onSubmit = viewModel::submitPassword
                                )

                                OnboardingStep.PERMISSIONS -> PermissionsStep(
                                    working = state.working,
                                    onResolved = viewModel::onPermissionsResolved
                                )

                                OnboardingStep.CHANNEL_SELECT -> ChannelSelectStep(
                                    channels = state.channels,
                                    selectedChatId = state.selectedChatId,
                                    justCreated = state.channelCreated,
                                    working = state.working,
                                    error = state.error,
                                    onSelect = viewModel::selectChannel,
                                    onRetry = viewModel::retryDriveSetup,
                                    onContinue = viewModel::confirmChannel
                                )

                                OnboardingStep.BACKUP_SETUP -> BackupSetupStep(
                                    state = state,
                                    onDcim = viewModel::setBackupDcim,
                                    onPictures = viewModel::setBackupPictures,
                                    onMovies = viewModel::setBackupMovies,
                                    onAutoBackup = viewModel::setAutoBackup,
                                    onWifiOnly = viewModel::setWifiOnly,
                                    onFinish = viewModel::finishSetup,
                                    finishing = state.finishing
                                )

                                OnboardingStep.DONE -> Unit
                            }
                        }

                        Spacer(Modifier.height(32.dp + padding.calculateBottomPadding()))
                    }

                    VerticalScrollbar(pageScroll)
                }
            }
        }
    }
}

private val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val STEP_SLIDE_MS = 420
