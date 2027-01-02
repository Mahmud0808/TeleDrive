package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.ForwardSavedPlan
import com.drdisagree.teledrive.domain.model.ForwardSavedResult
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.forward_in_progress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Coordinates eligibility planning, confirmation, double-tap guarding and non-cancellable
 * forwarding to Saved Messages so every screen behaves identically.
 */
class SavedMessagesForwardController(
    private val scope: CoroutineScope,
    private val fileRepository: FileRepository,
    private val notices: UserNotices,
    private val show: (UiText) -> Unit = notices::post,
    private val onStarted: () -> Unit = {}
) {

    private val _confirm = MutableStateFlow<ForwardSavedPlan?>(null)
    val confirm: StateFlow<ForwardSavedPlan?> = _confirm.asStateFlow()

    private val _working = MutableStateFlow<UiText?>(null)
    val working: StateFlow<UiText?> = _working.asStateFlow()

    private val busy = MutableStateFlow(false)

    fun request(fileIds: List<String>, folderIds: List<String> = emptyList()) {
        if (_confirm.value != null || !busy.compareAndSet(false, true)) return

        scope.launch {
            var sending = false
            try {
                val ids = (fileIds + folderIds.flatMap { fileRepository.fileIdsInTree(it) }).distinct()
                val plan = fileRepository.planForwardToSavedMessages(ids)

                when {
                    plan.eligible == 0 -> {
                        onStarted()
                        postResult(
                            ForwardSavedResult(
                                forwarded = 0,
                                skippedEncrypted = plan.skippedEncrypted,
                                skippedNotUploaded = plan.skippedNotUploaded
                            )
                        )
                    }

                    folderIds.isNotEmpty() || plan.eligible > 1 -> _confirm.value = plan
                    else -> {
                        sending = true
                        onStarted()
                        execute(plan.fileIds)
                    }
                }
            } finally {
                if (!sending) busy.value = false
            }
        }
    }

    fun confirm() {
        val plan = _confirm.getAndUpdate { null } ?: return
        if (!busy.compareAndSet(false, true)) return
        onStarted()
        scope.launch { execute(plan.fileIds) }
    }

    fun dismiss() {
        _confirm.value = null
    }

    private suspend fun execute(ids: List<String>) {
        _working.value = UiText.Resource(Res.string.forward_in_progress)
        try {
            withContext(NonCancellable) {
                when (val outcome = fileRepository.forwardToSavedMessages(ids)) {
                    is AppResult.Success -> postResult(outcome.value)
                    is AppResult.Failure -> showMessage(outcome.error.toUiText())
                }
            }
        } finally {
            _working.value = null
            busy.value = false
        }
    }

    private suspend fun postResult(result: ForwardSavedResult) {
        val text = result.toUiTextParts().map { it.load() }.joinToString("\n")
        showMessage(UiText.Plain(text))
    }

    private fun showMessage(message: UiText) {
        if (scope.isActive) show(message) else notices.post(message)
    }
}
