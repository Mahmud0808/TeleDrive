package com.drdisagree.teledrive.presentation.onboarding.steps

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.core.telegram.CodeDeliveryChannel
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.onboarding_code_sent
import com.drdisagree.teledrive.resources.onboarding_code_via_call
import com.drdisagree.teledrive.resources.onboarding_code_via_email
import com.drdisagree.teledrive.resources.onboarding_code_via_flash_call
import com.drdisagree.teledrive.resources.onboarding_code_via_fragment
import com.drdisagree.teledrive.resources.onboarding_code_via_missed_call
import com.drdisagree.teledrive.resources.onboarding_code_via_sms
import com.drdisagree.teledrive.resources.onboarding_code_via_sms_phrase
import com.drdisagree.teledrive.resources.onboarding_code_via_sms_word
import com.drdisagree.teledrive.resources.onboarding_code_via_telegram
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun codeDeliveryText(channel: CodeDeliveryChannel, target: String): String =
    when (channel) {
        CodeDeliveryChannel.TELEGRAM_APP -> stringResource(Res.string.onboarding_code_via_telegram)
        CodeDeliveryChannel.SMS -> stringResource(Res.string.onboarding_code_via_sms, target)
        CodeDeliveryChannel.SMS_WORD -> stringResource(
            Res.string.onboarding_code_via_sms_word,
            target
        )

        CodeDeliveryChannel.SMS_PHRASE ->
            stringResource(Res.string.onboarding_code_via_sms_phrase, target)

        CodeDeliveryChannel.CALL -> stringResource(Res.string.onboarding_code_via_call, target)
        CodeDeliveryChannel.FLASH_CALL ->
            stringResource(Res.string.onboarding_code_via_flash_call, target)

        CodeDeliveryChannel.MISSED_CALL ->
            stringResource(Res.string.onboarding_code_via_missed_call, target)

        CodeDeliveryChannel.FRAGMENT -> stringResource(
            Res.string.onboarding_code_via_fragment,
            target
        )

        CodeDeliveryChannel.FIREBASE -> stringResource(Res.string.onboarding_code_via_sms, target)
        CodeDeliveryChannel.EMAIL -> stringResource(Res.string.onboarding_code_via_email, target)
        CodeDeliveryChannel.OTHER -> stringResource(Res.string.onboarding_code_sent)
    }
