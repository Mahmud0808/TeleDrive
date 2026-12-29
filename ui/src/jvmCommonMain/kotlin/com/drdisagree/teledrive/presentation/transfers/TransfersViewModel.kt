package com.drdisagree.teledrive.presentation.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.core.transfer.RateLimitWaits
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.domain.model.TransferSection
import com.drdisagree.teledrive.domain.model.TransferTask
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TransfersViewModel(
    private val transferRepository: TransferRepository,
    private val activeChannel: ActiveChannel,
    rateLimitWaits: RateLimitWaits
) : ViewModel() {

    private val rows = activeChannel.observe().flatMapLatest { chatId ->
        combine(
            transferRepository.observeSection(TransferSection.ACTIVE, SECTION_LIMIT, chatId),
            transferRepository.observeSection(TransferSection.PAUSED, SECTION_LIMIT, chatId),
            transferRepository.observeSection(TransferSection.FAILED, SECTION_LIMIT, chatId),
            transferRepository.observeSection(TransferSection.COMPLETED, SECTION_LIMIT, chatId)
        ) { active, paused, failed, completed -> sectionsOf(active, paused, failed, completed) }
    }

    private fun sectionsOf(
        active: List<TransferTask>,
        paused: List<TransferTask>,
        failed: List<TransferTask>,
        completed: List<TransferTask>
    ): List<List<TransferTask>> {
        val seen = mutableSetOf<String>()

        return listOf(
            active.sortedWith(TRANSFER_ORDER).filterUnseen(seen),
            paused.sortedWith(TRANSFER_ORDER).filterUnseen(seen),
            failed.sortedWith(TRANSFER_ORDER).filterUnseen(seen),
            completed.sortedWith(FINISHED_ORDER).filterUnseen(seen)
        )
    }

    private fun List<TransferTask>.filterUnseen(seen: MutableSet<String>): List<TransferTask> =
        filter { seen.add(it.id) }

    private val totals = activeChannel.observe().flatMapLatest { chatId ->
        combine(
            transferRepository.observeSectionCount(TransferSection.ACTIVE, chatId),
            transferRepository.observeSectionCount(TransferSection.PAUSED, chatId),
            transferRepository.observeSectionCount(TransferSection.FAILED, chatId),
            transferRepository.observeSectionCount(TransferSection.COMPLETED, chatId)
        ) { counts -> counts.toList() }
    }

    val uiState: StateFlow<TransfersUiState> = combine(
        rows,
        totals,
        rateLimitWaits.resumeTimes
    ) { sections, counts, resumeTimes ->
        TransfersUiState(
            active = sections[0],
            paused = sections[1],
            failed = sections[2],
            completed = sections[3],
            activeTotal = counts[0],
            pausedTotal = counts[1],
            failedTotal = counts[2],
            completedTotal = counts[3],
            resumeTimes = resumeTimes,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransfersUiState())

    fun pause(id: String) = launch { transferRepository.pause(id) }

    fun resume(id: String) = launch { transferRepository.resume(id) }

    fun cancel(id: String) = launch { transferRepository.cancel(id) }

    fun retry(id: String) = launch { transferRepository.retry(id) }

    fun pauseAll() = launch { transferRepository.pauseAll(activeChannel.id()) }

    fun resumeAll() = launch { transferRepository.resumeAll(activeChannel.id()) }

    fun cancelAll() = launch { transferRepository.cancelAll(activeChannel.id()) }

    fun clearFinished() = launch { transferRepository.clearFinished(activeChannel.id()) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private companion object {
        /**
         * Capped: reading tens of thousands of rows into one cursor overflows it while workers
         * write progress to the table.
         */
        const val SECTION_LIMIT = 200

        /**
         * One order for every section, so bulk actions move rows between sections without
         * reshuffling them.
         */
        val TRANSFER_ORDER: Comparator<TransferTask> =
            compareByDescending<TransferTask> { it.progress }.thenBy { it.createdAt }

        val FINISHED_ORDER: Comparator<TransferTask> =
            compareByDescending<TransferTask> { it.completedAt ?: it.updatedAt }
    }
}
