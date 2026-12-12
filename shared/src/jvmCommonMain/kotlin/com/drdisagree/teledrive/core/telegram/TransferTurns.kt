package com.drdisagree.teledrive.core.telegram

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Equal-priority requests can wait behind the first file for its entire upload or download.
 * Give each active file a brief priority boost in FIFO order. Keep the original requests alive
 * so TDLib can still use spare capacity and a single request needs no extra calls.
 */
internal class TransferTurns(private val intervalMs: Long = 750L) {
    private val active = AtomicInteger()
    private val turn = Semaphore(1)

    suspend fun participate(boost: (Boolean) -> Unit) {
        active.incrementAndGet()
        try {
            while (true) {
                if (active.get() == 1) {
                    delay(intervalMs)
                    continue
                }
                turn.withPermit {
                    if (active.get() > 1) {
                        boost(true)
                        try {
                            delay(intervalMs)
                        } finally {
                            boost(false)
                        }
                    }
                }
            }
        } finally {
            active.decrementAndGet()
        }
    }
}
