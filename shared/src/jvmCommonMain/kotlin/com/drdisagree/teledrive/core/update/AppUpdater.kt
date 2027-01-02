package com.drdisagree.teledrive.core.update

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AppUpdater(
    private val updateChecker: UpdateChecker,
    private val selector: ReleaseAssetSelector,
    private val downloader: ReleaseAssetDownloader,
    private val installer: UpdateInstaller,
    private val networkMonitor: NetworkMonitor,
    private val transferRepository: TransferRepository,
    private val dispatchers: DispatcherProvider
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val offerMutex = Mutex()
    private val downloadMutex = Mutex()
    private val downloadToken = AtomicLong(0L)
    private val installing = AtomicBoolean(false)

    @Volatile
    private var downloadJob: Job? = null

    private val _session = MutableStateFlow<UpdateSession?>(null)
    val session: StateFlow<UpdateSession?> = _session.asStateFlow()

    suspend fun offer(release: AppRelease) = offerMutex.withLock {
        val current = _session.value
        val busyOther = current != null &&
            current.release.version != release.version &&
            (current.state is UpdateState.Downloading || installing.get())
        if (busyOther) return@withLock

        if (current != null && current.release.version == release.version) {
            _session.update { it?.copy(dialogVisible = true) }
            return@withLock
        }

        val (installTarget, selected, existing) = withContext(dispatchers.io) {
            val target = installer.detectTarget()
            val picked = selector.select(release, target)
            val verified = picked?.let { downloader.findVerified(it) }
            Triple(target, picked, verified)
        }
        val activeCount = if (existing != null) transferRepository.activeCount() else 0

        _session.value = UpdateSession(
            release = release,
            target = selected,
            state = if (existing != null) UpdateState.Ready(existing) else UpdateState.Available,
            dialogVisible = true,
            activeTransferCount = activeCount,
            quitsOnInstall = installer.quitsOnInstall,
            installTarget = installTarget
        )
    }

    fun showDialog() {
        _session.update { it?.copy(dialogVisible = true) }
    }

    fun hideDialog() {
        _session.update { it?.copy(dialogVisible = false) }
    }

    fun startDownload() {
        val current = _session.value
        val selected = current?.target
        val canStart = current != null &&
            selected != null &&
            current.state !is UpdateState.Downloading &&
            current.state !is UpdateState.Ready
        if (!canStart) return

        if (networkMonitor.currentStatus() == NetworkStatus.UNAVAILABLE) {
            _session.update {
                it?.copy(state = UpdateState.Failed(UpdateFailure.Offline), dialogVisible = true)
            }
        } else {
            launchDownload(current.release.version, selected)
        }
    }

    private fun launchDownload(version: String, selected: SelectedAsset) {
        val previous = downloadJob
        val token = downloadToken.incrementAndGet()
        previous?.cancel()
        _session.update {
            it?.copy(state = UpdateState.Downloading(0L, selected.asset.sizeBytes))
        }

        downloadJob = scope.launch {
            try {
                downloadMutex.withLock {
                    if (downloadToken.get() != token) return@launch
                    val result = downloader.download(selected) { done, total ->
                        if (downloadToken.get() == token) {
                            _session.update { it.withProgress(version, done, total) }
                        }
                    }
                    if (downloadToken.get() != token) return@launch
                    applyOutcome(token, version, result)
                }
            } catch (_: CancellationException) {
                if (downloadToken.get() == token) {
                    _session.update { it.withCancelled(version) }
                }
            } finally {
                if (downloadToken.get() == token) downloadJob = null
            }
        }
    }

    private suspend fun applyOutcome(token: Long, version: String, result: UpdateDownloadResult) {
        when (result) {
            is UpdateDownloadResult.Success -> {
                val activeCount = transferRepository.activeCount()
                if (downloadToken.get() != token) return
                _session.update { it.withReady(version, result.filePath, activeCount) }
            }

            is UpdateDownloadResult.Failure -> _session.update {
                if (it?.release?.version == version) {
                    it.copy(state = UpdateState.Failed(result.reason), dialogVisible = true)
                } else {
                    it
                }
            }
        }
    }

    fun cancelDownload() {
        downloadToken.incrementAndGet()
        downloadJob?.cancel()
        _session.update { session ->
            if (session != null && session.state is UpdateState.Downloading) {
                session.copy(state = UpdateState.Available)
            } else {
                session
            }
        }
    }

    fun install() {
        val current = _session.value
        val selected = current?.target
        val ready = current?.state as? UpdateState.Ready
        if (selected != null && ready != null && installing.compareAndSet(false, true)) {
            launchInstall(current.release.version, ready.filePath, selected, current.installTarget)
        }
    }

    private fun launchInstall(
        version: String,
        filePath: String,
        selected: SelectedAsset,
        installTarget: InstallTarget
    ) {
        scope.launch {
            try {
                val verifiedPath = downloader.verifyForInstall(filePath, selected)
                if (verifiedPath == null) {
                    _session.update {
                        it.withFailure(version, UpdateFailure.VerificationFailed)
                    }
                    return@launch
                }

                val installResult = installer.install(verifiedPath, installTarget)
                if (installResult.isFailure) {
                    SafeLog.w(TAG, "Installer failed to launch", installResult.exceptionOrNull())
                    _session.update { it.withFailure(version, UpdateFailure.InstallFailed) }
                } else {
                    _session.update {
                        if (it?.release?.version == version) it.copy(dialogVisible = false) else it
                    }
                }
            } finally {
                installing.set(false)
            }
        }
    }

    fun cleanupOnStart() {
        scope.launch {
            downloadMutex.withLock {
                downloader.cleanupStale { updateChecker.isNewer(it) }
            }
        }
    }

    fun cleanupAll() {
        scope.launch {
            downloadMutex.withLock {
                val state = _session.value?.state
                if (state !is UpdateState.Downloading && state !is UpdateState.Ready) {
                    downloader.cleanupAll()
                }
            }
        }
    }

    private companion object {
        const val TAG = "AppUpdater"
    }
}

private fun UpdateSession?.withProgress(
    version: String,
    done: Long,
    total: Long
): UpdateSession? = if (this != null && release.version == version && state is UpdateState.Downloading) {
    copy(state = UpdateState.Downloading(done, total))
} else {
    this
}

private fun UpdateSession?.withReady(
    version: String,
    filePath: String,
    activeCount: Int
): UpdateSession? = if (this != null && release.version == version) {
    copy(state = UpdateState.Ready(filePath), activeTransferCount = activeCount, dialogVisible = true)
} else {
    this
}

private fun UpdateSession?.withCancelled(version: String): UpdateSession? =
    if (this != null && release.version == version && state is UpdateState.Downloading) {
        copy(state = UpdateState.Available)
    } else {
        this
    }

private suspend fun TransferRepository.activeCount(): Int = runCatching {
    observeActiveCount().first()
}.getOrDefault(0)

private fun UpdateSession?.withFailure(version: String, reason: UpdateFailure): UpdateSession? =
    if (this != null && release.version == version) {
        copy(state = UpdateState.Failed(reason), dialogVisible = true)
    } else {
        this
    }
