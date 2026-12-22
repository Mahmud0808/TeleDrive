package com.drdisagree.teledrive.presentation.onboarding.steps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.presentation.components.QrCode
import com.drdisagree.teledrive.presentation.platform.LocalTelegramLinkOpener
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.onboarding_qr_code_description
import com.drdisagree.teledrive.resources.onboarding_qr_confirm_instead
import com.drdisagree.teledrive.resources.onboarding_qr_description
import com.drdisagree.teledrive.resources.onboarding_qr_open_failed
import com.drdisagree.teledrive.resources.onboarding_qr_open_telegram
import com.drdisagree.teledrive.resources.onboarding_qr_same_device_description
import com.drdisagree.teledrive.resources.onboarding_qr_scan_instead
import com.drdisagree.teledrive.resources.onboarding_qr_step_1
import com.drdisagree.teledrive.resources.onboarding_qr_step_2
import com.drdisagree.teledrive.resources.onboarding_qr_step_3
import com.drdisagree.teledrive.resources.onboarding_qr_title
import com.drdisagree.teledrive.resources.onboarding_qr_use_phone
import com.drdisagree.teledrive.resources.onboarding_qr_waiting
import org.jetbrains.compose.resources.stringResource
import com.drdisagree.teledrive.presentation.onboarding.SPINNER_SIZE
import com.drdisagree.teledrive.presentation.onboarding.SPINNER_STROKE
import com.drdisagree.teledrive.presentation.onboarding.components.OnboardingPage
import com.drdisagree.teledrive.presentation.onboarding.components.QrInstruction
import com.drdisagree.teledrive.presentation.onboarding.components.BigButton
import androidx.compose.material.icons.filled.QrCode2

@Composable
internal fun QrStep(
    working: Boolean,
    error: UiText?,
    link: String?,
    onCancel: () -> Unit
) {
    var openFailed by remember { mutableStateOf(false) }

    // The QR payload is a tg: link, so Telegram on this device can confirm directly.
    val telegramLinkOpener = LocalTelegramLinkOpener.current
    val canConfirmHere = telegramLinkOpener.canOpenTelegram
    // One route at a time: both at once reads like two required steps.
    var scanning by rememberSaveable(canConfirmHere) { mutableStateOf(!canConfirmHere) }

    OnboardingPage(
        icon = Icons.Filled.QrCode2,
        title = stringResource(Res.string.onboarding_qr_title),
        description = if (scanning) {
            stringResource(Res.string.onboarding_qr_description)
        } else {
            stringResource(Res.string.onboarding_qr_same_device_description)
        }
    ) {
        if (scanning) {
            Surface(
                color = QR_SURFACE,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth(QR_WIDTH_FRACTION)
                    .align(Alignment.CenterHorizontally)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(QR_PADDING)) {
                    if (link == null) {
                        CircularProgressIndicator(modifier = Modifier.padding(QR_PADDING))
                    } else {
                        QrCode(
                            content = link,
                            contentDescription = stringResource(
                                Res.string.onboarding_qr_code_description
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            QrInstruction(1, stringResource(Res.string.onboarding_qr_step_1))
            QrInstruction(2, stringResource(Res.string.onboarding_qr_step_2))
            QrInstruction(3, stringResource(Res.string.onboarding_qr_step_3))
        } else {
            BigButton(
                label = stringResource(Res.string.onboarding_qr_open_telegram),
                enabled = !working && link != null,
                onClick = {
                    openFailed = link == null || !telegramLinkOpener.open(link)
                }
            )

            if (openFailed) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.onboarding_qr_open_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        if (error != null) {
            Text(
                text = error.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(SPINNER_SIZE),
                    strokeWidth = SPINNER_STROKE
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.onboarding_qr_waiting),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
        }

        if (canConfirmHere) {
            TextButton(
                onClick = { scanning = !scanning },
                enabled = !working,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    stringResource(
                        if (scanning) {
                            Res.string.onboarding_qr_confirm_instead
                        } else {
                            Res.string.onboarding_qr_scan_instead
                        }
                    )
                )
            }
        }

        TextButton(
            onClick = onCancel,
            enabled = !working,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text(stringResource(Res.string.onboarding_qr_use_phone)) }
    }
}

// Scanners expect dark modules on light.
private val QR_SURFACE = Color.White
private const val QR_WIDTH_FRACTION = 0.8f
private val QR_PADDING = 16.dp
private const val TELEGRAM_PROBE_URI = "tg://login"
