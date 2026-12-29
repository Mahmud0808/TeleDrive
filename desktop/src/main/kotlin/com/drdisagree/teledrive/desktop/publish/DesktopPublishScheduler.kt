package com.drdisagree.teledrive.desktop.publish

import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.core.publish.PublishScheduler
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DesktopPublishScheduler(
    private val drainer: PublishOutboxDrainer,
    dispatchers: DispatcherProvider
) : PublishScheduler {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val requested = AtomicBoolean(false)
    private val draining = MutableStateFlow(false)

    val publishing: StateFlow<Boolean> = draining.asStateFlow()

    override fun kick() {
        requested.set(true)
        if (!draining.compareAndSet(expect = false, update = true)) return

        scope.launch {
            try {
                while (requested.getAndSet(false)) drainWithRetries()
            } finally {
                draining.value = false
            }

            if (requested.get()) kick()
        }
    }

    private suspend fun drainWithRetries() {
        var attempts = 0
        while (!drainer.drain(isStopped = { false }) && attempts++ < MAX_ATTEMPTS) {
            delay(RETRY_DELAY_SECONDS.seconds)
        }
    }

    private companion object {
        const val RETRY_DELAY_SECONDS = 30
        const val MAX_ATTEMPTS = 10
    }
}
