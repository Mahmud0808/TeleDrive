package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.error_rate_limited
import com.drdisagree.teledrive.resources.forward_confirm_files
import com.drdisagree.teledrive.resources.forward_confirm_message
import com.drdisagree.teledrive.resources.forward_count_failed
import com.drdisagree.teledrive.resources.forward_count_forwarded
import com.drdisagree.teledrive.resources.forward_count_skipped_encrypted
import com.drdisagree.teledrive.resources.forward_count_skipped_not_uploaded
import com.drdisagree.teledrive.resources.forward_count_unconfirmed
import com.drdisagree.teledrive.resources.forward_nothing_eligible
import org.junit.Assert.assertEquals
import org.junit.Test

class ForwardFeedbackTest {

    @Test
    fun `empty result reports nothing to forward`() {
        val parts = ForwardSavedResult(forwarded = 0).toUiTextParts()
        assertResources(listOf(Res.string.forward_nothing_eligible to emptyList()), parts)
    }

    @Test
    fun `includes every non-zero bucket and stop reason`() {
        val result = ForwardSavedResult(
            forwarded = FORWARDED,
            skippedEncrypted = SKIPPED_ENC,
            skippedNotUploaded = SKIPPED_LOCAL,
            failed = FAILED,
            unconfirmed = UNCONFIRMED,
            error = AppError.RateLimited(RETRY_SECONDS)
        )

        assertResources(
            listOf(
                Res.string.forward_count_forwarded to listOf<Any>(FORWARDED),
                Res.string.forward_count_unconfirmed to listOf<Any>(UNCONFIRMED),
                Res.string.forward_count_failed to listOf<Any>(FAILED),
                Res.string.forward_count_skipped_encrypted to listOf<Any>(SKIPPED_ENC),
                Res.string.forward_count_skipped_not_uploaded to listOf<Any>(SKIPPED_LOCAL),
                Res.string.error_rate_limited to listOf<Any>(RETRY_SECONDS)
            ),
            result.toUiTextParts()
        )
    }

    @Test
    fun `zero forwarded omits forwarded line`() {
        val result = ForwardSavedResult(
            forwarded = 0,
            failed = FAILED,
            error = AppError.RateLimited(RETRY_SECONDS)
        )

        assertResources(
            listOf(
                Res.string.forward_count_failed to listOf<Any>(FAILED),
                Res.string.error_rate_limited to listOf<Any>(RETRY_SECONDS)
            ),
            result.toUiTextParts()
        )
    }

    @Test
    fun `confirm message includes eligible and non-zero skips`() {
        val plan = ForwardSavedPlan(
            fileIds = listOf("a", "b"),
            eligible = FORWARDED,
            skippedEncrypted = SKIPPED_ENC,
            skippedNotUploaded = SKIPPED_LOCAL
        )

        assertResources(
            listOf(
                Res.string.forward_confirm_files to listOf<Any>(FORWARDED),
                Res.string.forward_count_skipped_encrypted to listOf<Any>(SKIPPED_ENC),
                Res.string.forward_count_skipped_not_uploaded to listOf<Any>(SKIPPED_LOCAL),
                Res.string.forward_confirm_message to emptyList()
            ),
            plan.confirmMessageParts()
        )
    }

    private fun assertResources(expected: List<Pair<Any, List<Any>>>, actual: List<UiText>) {
        val mapped = actual.map { text ->
            val resource = text as UiText.Resource
            resource.resource to resource.args.toList()
        }
        assertEquals(expected, mapped)
    }

    private companion object {
        const val FORWARDED = 3
        const val UNCONFIRMED = 4
        const val FAILED = 5
        const val SKIPPED_ENC = 6
        const val SKIPPED_LOCAL = 7
        const val RETRY_SECONDS = 12
    }
}
