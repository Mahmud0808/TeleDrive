package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.forward_confirm_files
import com.drdisagree.teledrive.resources.forward_confirm_message
import com.drdisagree.teledrive.resources.forward_count_failed
import com.drdisagree.teledrive.resources.forward_count_forwarded
import com.drdisagree.teledrive.resources.forward_count_skipped_encrypted
import com.drdisagree.teledrive.resources.forward_count_skipped_not_uploaded
import com.drdisagree.teledrive.resources.forward_count_unconfirmed
import com.drdisagree.teledrive.resources.forward_nothing_eligible

fun ForwardSavedResult.toUiTextParts(): List<UiText> {
    val parts = buildList {
        if (forwarded > 0) add(UiText.Resource(Res.string.forward_count_forwarded, forwarded))
        if (unconfirmed > 0) add(UiText.Resource(Res.string.forward_count_unconfirmed, unconfirmed))
        if (failed > 0) add(UiText.Resource(Res.string.forward_count_failed, failed))
        if (skippedEncrypted > 0) {
            add(UiText.Resource(Res.string.forward_count_skipped_encrypted, skippedEncrypted))
        }
        if (skippedNotUploaded > 0) {
            add(UiText.Resource(Res.string.forward_count_skipped_not_uploaded, skippedNotUploaded))
        }
        error?.let { add(it.toUiText()) }
    }

    return parts.ifEmpty { listOf(UiText.Resource(Res.string.forward_nothing_eligible)) }
}

fun ForwardSavedPlan.confirmMessageParts(): List<UiText> = buildList {
    add(UiText.Resource(Res.string.forward_confirm_files, eligible))
    if (skippedEncrypted > 0) {
        add(UiText.Resource(Res.string.forward_count_skipped_encrypted, skippedEncrypted))
    }
    if (skippedNotUploaded > 0) {
        add(UiText.Resource(Res.string.forward_count_skipped_not_uploaded, skippedNotUploaded))
    }
    add(UiText.Resource(Res.string.forward_confirm_message))
}
