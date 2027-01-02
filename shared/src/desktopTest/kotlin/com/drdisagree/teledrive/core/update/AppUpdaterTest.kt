package com.drdisagree.teledrive.core.update

import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.transfer.FakeNetworkMonitor
import com.drdisagree.teledrive.data.repository.FakeStoragePaths
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.testing.TestDispatchers
import com.drdisagree.teledrive.testing.unused
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    private val payload = "update-installer-bytes".toByteArray()
    private val validHash = Hashing.sha256(ByteArrayInputStream(payload))!!

    @Test
    fun `offering does not start download without explicit call`() = runBlocking {
        val requests = AtomicInteger(0)
        val updater = updater(client = {
            requests.incrementAndGet()
            UpdateHttpResponse(200, null, payload.size.toLong(), ByteArrayInputStream(payload)) {}
        })

        updater.offer(release("1.8.2"))
        Thread.sleep(SETTLE_DELAY_MS)

        assertEquals(0, requests.get())
        assertTrue(updater.session.value?.state is UpdateState.Available)
        assertTrue(updater.session.value?.dialogVisible == true)
    }

    @Test
    fun `hiding during download keeps running and reopens when ready`() = runBlocking {
        val gate = CountDownLatch(1)
        val updater = updater(client = {
            UpdateHttpResponse(
                200,
                null,
                payload.size.toLong(),
                object : InputStream() {
                    private var idx = 0
                    override fun read(): Int {
                        if (idx == 0) gate.await(5, TimeUnit.SECONDS)
                        return if (idx < payload.size) payload[idx++].toInt() and 0xFF else -1
                    }
                }
            ) {}
        })

        updater.offer(release("1.8.2"))
        updater.startDownload()
        withTimeout(WAIT_TIMEOUT_MS) {
            updater.session.first { it?.state is UpdateState.Downloading }
        }

        updater.hideDialog()
        assertFalse(updater.session.value!!.dialogVisible)

        // Offer for another release while downloading must be ignored.
        updater.offer(release("1.8.3"))
        assertEquals("1.8.2", updater.session.value?.release?.version)

        gate.countDown()
        val ready = withTimeout(3_000) {
            updater.session.first { it?.state is UpdateState.Ready }
        }!!
        assertTrue(ready.dialogVisible)
    }

    @Test
    fun `cancel resets to available and retry succeeds after failure`() = runBlocking {
        val attempt = AtomicInteger(0)
        val updater = updater(client = {
            if (attempt.incrementAndGet() == 1) {
                UpdateHttpResponse(500, null, -1L, ByteArrayInputStream(ByteArray(0))) {}
            } else {
                UpdateHttpResponse(200, null, payload.size.toLong(), ByteArrayInputStream(payload)) {}
            }
        })

        updater.offer(release("1.8.2"))
        updater.startDownload()
        val failed = withTimeout(WAIT_TIMEOUT_MS) {
            updater.session.first { it?.state is UpdateState.Failed }
        }!!
        assertEquals(UpdateFailure.DownloadFailed, (failed.state as UpdateState.Failed).reason)

        updater.startDownload()
        val ready = withTimeout(WAIT_TIMEOUT_MS) {
            updater.session.first { it?.state is UpdateState.Ready }
        }!!
        assertTrue(ready.state is UpdateState.Ready)
    }

    @Test
    fun `cancel stops an active download and returns to available`() = runBlocking {
        val updater = updater(client = {
            UpdateHttpResponse(
                200,
                null,
                payload.size.toLong(),
                object : InputStream() {
                    override fun read(): Int = 'x'.code

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        Thread.sleep(20)
                        b[off] = 'x'.code.toByte()
                        return 1
                    }
                }
            ) {}
        })

        updater.offer(release("1.8.2"))
        updater.startDownload()
        withTimeout(WAIT_TIMEOUT_MS) { updater.session.first { it?.state is UpdateState.Downloading } }

        updater.cancelDownload()
        val back = withTimeout(WAIT_TIMEOUT_MS) { updater.session.first { it?.state is UpdateState.Available } }
        assertTrue(back?.state is UpdateState.Available)
    }

    @Test
    fun `a new download waits until the canceled one has stopped`() = runBlocking {
        val attempt = AtomicInteger(0)
        val firstInsideRead = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val updater = updater(client = {
            if (attempt.incrementAndGet() == 1) {
                UpdateHttpResponse(
                    200,
                    null,
                    payload.size.toLong(),
                    object : InputStream() {
                        override fun read(): Int = 'a'.code

                        override fun read(b: ByteArray, off: Int, len: Int): Int {
                            firstInsideRead.countDown()
                            releaseFirst.await(WAIT_SECONDS, TimeUnit.SECONDS)
                            b[off] = 'a'.code.toByte()
                            return 1
                        }
                    }
                ) {}
            } else {
                UpdateHttpResponse(200, null, payload.size.toLong(), ByteArrayInputStream(payload)) {}
            }
        })

        updater.offer(release("1.8.2"))
        updater.startDownload()
        assertTrue(firstInsideRead.await(WAIT_SECONDS, TimeUnit.SECONDS))

        updater.cancelDownload()
        updater.startDownload()
        delay(WIND_DOWN_MS)
        assertEquals(1, attempt.get())

        releaseFirst.countDown()
        val ready = withTimeout(WAIT_TIMEOUT_MS) {
            updater.session.first { it?.state is UpdateState.Ready }
        }!!
        val readyPath = (ready.state as UpdateState.Ready).filePath

        assertTrue("Expected downloaded file to remain", File(readyPath).exists())
    }

    @Test
    fun `triple cancel and download never overlaps two downloads on disk`() = runBlocking {
        val attempt = AtomicInteger(0)
        val active = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val firstEntered = CountDownLatch(1)
        val secondEntered = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val releaseSecond = CountDownLatch(1)
        val updater = updater(client = {
            val n = attempt.incrementAndGet()
            val now = active.incrementAndGet()
            maxConcurrent.accumulateAndGet(now, ::maxOf)
            val body = object : InputStream() {
                private var sent = 0
                override fun read(): Int = 'a'.code

                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (n == 1 && sent == 0) {
                        firstEntered.countDown()
                        releaseFirst.await(WAIT_SECONDS, TimeUnit.SECONDS)
                    } else if (n == 2 && sent == 0) {
                        secondEntered.countDown()
                        releaseSecond.await(WAIT_SECONDS, TimeUnit.SECONDS)
                    }
                    if (sent >= payload.size) return -1
                    b[off] = payload[sent++]
                    return 1
                }
            }
            UpdateHttpResponse(200, null, payload.size.toLong(), body) { active.decrementAndGet() }
        })

        updater.offer(release("1.8.2"))
        // Tap 1: start job 1 (blocks on releaseFirst)
        updater.startDownload()
        assertTrue(firstEntered.await(WAIT_SECONDS, TimeUnit.SECONDS))

        // Tap 2: cancel job 1, start job 2 (waits on job 1 via cancelAndJoin)
        updater.cancelDownload()
        updater.startDownload()
        delay(SETTLE_DELAY_MS)

        // Tap 3: cancel job 2 (cancels its wait on job 1!), start job 3 (only waits on job 2!)
        updater.cancelDownload()
        updater.startDownload()
        delay(WIND_DOWN_MS)

        val concurrentWhileFirstRunning = maxConcurrent.get()
        releaseFirst.countDown()
        releaseSecond.countDown()
        withTimeout(WAIT_TIMEOUT_MS) { updater.session.first { it?.state is UpdateState.Ready } }

        assertEquals(
            "Expected at most 1 concurrent download, saw $concurrentWhileFirstRunning (max=$maxConcurrent)",
            1,
            maxConcurrent.get()
        )
    }

    @Test
    fun `late progress callback after cancel does not switch back to downloading`() = runBlocking {
        val insideRead = CountDownLatch(1)
        val resumeRead = CountDownLatch(1)
        val seenAfterCancel = mutableListOf<UpdateState?>()
        val updater = updater(client = {
            UpdateHttpResponse(
                200,
                null,
                payload.size.toLong(),
                object : InputStream() {
                    private var emitted = false
                    override fun read(): Int = 'a'.code

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        if (!emitted) {
                            emitted = true
                            insideRead.countDown()
                            resumeRead.await(WAIT_SECONDS, TimeUnit.SECONDS)
                            b[off] = 'a'.code.toByte()
                            return 1
                        }
                        throw IOException("done")
                    }
                }
            ) {}
        })

        updater.offer(release("1.8.2"))
        updater.startDownload()
        assertTrue(insideRead.await(WAIT_SECONDS, TimeUnit.SECONDS))

        updater.cancelDownload()
        val observer = launch(Dispatchers.Unconfined) {
            updater.session.collect { seenAfterCancel += it?.state }
        }
        try {
            assertTrue(updater.session.value?.state is UpdateState.Available)
            resumeRead.countDown()
            delay(WIND_DOWN_MS)

            assertFalse(
                "Late progress must not restore Downloading, saw $seenAfterCancel",
                seenAfterCancel.any { it is UpdateState.Downloading }
            )
            assertTrue(updater.session.value?.state is UpdateState.Available)
        } finally {
            observer.cancel()
        }
    }

    @Test
    fun `double tapping install launches installer only once`() = runBlocking {
        val installCalls = AtomicInteger(0)
        val enteredInstall = CountDownLatch(1)
        val releaseInstall = CountDownLatch(1)
        val paths = FakeStoragePaths()
        val active = MutableStateFlow(0)
        val transfers = object : TransferRepository by unused() {
            override fun observeActiveCount(chatId: Long?) = active
        }
        val installer = object : UpdateInstaller {
            override val quitsOnInstall: Boolean = true
            override fun detectTarget() = InstallTarget.WindowsMsi
            override fun install(filePath: String, target: InstallTarget): Result<Unit> {
                installCalls.incrementAndGet()
                enteredInstall.countDown()
                releaseInstall.await(WAIT_SECONDS, TimeUnit.SECONDS)
                return Result.success(Unit)
            }
        }
        val updater = AppUpdater(
            updateChecker = UpdateChecker("1.8.1"),
            selector = ReleaseAssetSelector(),
            downloader = ReleaseAssetDownloader(paths) {
                UpdateHttpResponse(200, null, payload.size.toLong(), ByteArrayInputStream(payload)) {}
            },
            installer = installer,
            networkMonitor = FakeNetworkMonitor(NetworkStatus.UNMETERED),
            transferRepository = transfers,
            dispatchers = TestDispatchers
        )

        updater.offer(release("1.8.2"))
        updater.startDownload()
        withTimeout(WAIT_TIMEOUT_MS) { updater.session.first { it?.state is UpdateState.Ready } }

        updater.install()
        updater.install()
        assertTrue(enteredInstall.await(WAIT_SECONDS, TimeUnit.SECONDS))
        releaseInstall.countDown()
        delay(SETTLE_DELAY_MS)

        assertEquals(1, installCalls.get())
    }

    private companion object {
        const val SETTLE_DELAY_MS = 50L
        const val WIND_DOWN_MS = 150L
        const val WAIT_TIMEOUT_MS = 3_000L
        const val WAIT_SECONDS = 5L
    }

    @Test
    fun `offline download and install failure surface Failed state`() = runBlocking {
        val offlineUpdater = updater(
            network = NetworkStatus.UNAVAILABLE,
            client = { error("Must not hit network when offline") }
        )
        offlineUpdater.offer(release("1.8.2"))
        offlineUpdater.startDownload()
        assertEquals(
            UpdateFailure.Offline,
            (offlineUpdater.session.value?.state as UpdateState.Failed).reason
        )

        val failingInstaller = object : UpdateInstaller {
            override val quitsOnInstall: Boolean = true
            override fun detectTarget() = InstallTarget.WindowsMsi
            override fun install(filePath: String, target: InstallTarget) =
                Result.failure<Unit>(IllegalStateException("boom"))
        }
        val installFailUpdater = updater(
            installer = failingInstaller,
            client = {
                UpdateHttpResponse(200, null, payload.size.toLong(), ByteArrayInputStream(payload)) {}
            }
        )
        installFailUpdater.offer(release("1.8.2"))
        installFailUpdater.startDownload()
        withTimeout(WAIT_TIMEOUT_MS) {
            installFailUpdater.session.first { it?.state is UpdateState.Ready }
        }
        installFailUpdater.install()
        val failed = withTimeout(WAIT_TIMEOUT_MS) {
            installFailUpdater.session.first { it?.state is UpdateState.Failed }
        }!!
        assertEquals(UpdateFailure.InstallFailed, (failed.state as UpdateState.Failed).reason)
    }

    private fun updater(
        client: UpdateHttpClient,
        network: NetworkStatus = NetworkStatus.UNMETERED,
        installer: UpdateInstaller = object : UpdateInstaller {
            override val quitsOnInstall: Boolean = true
            override fun detectTarget() = InstallTarget.WindowsMsi
            override fun install(filePath: String, target: InstallTarget) = Result.success(Unit)
        }
    ): AppUpdater {
        val paths = FakeStoragePaths()
        val active = MutableStateFlow(2)
        val transfers = object : TransferRepository by unused() {
            override fun observeActiveCount(chatId: Long?) = active
        }
        return AppUpdater(
            updateChecker = UpdateChecker("1.8.1"),
            selector = ReleaseAssetSelector(),
            downloader = ReleaseAssetDownloader(paths, client),
            installer = installer,
            networkMonitor = FakeNetworkMonitor(network),
            transferRepository = transfers,
            dispatchers = TestDispatchers
        )
    }

    private fun release(version: String) = AppRelease(
        version = version,
        notes = "notes",
        pageUrl = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v$version",
        assets = listOf(
            ReleaseAsset(
                name = "TeleDrive-$version.msi",
                downloadUrl =
                    "https://github.com/Mahmud0808/TeleDrive/releases/download/v$version/TeleDrive-$version.msi",
                sizeBytes = payload.size.toLong(),
                sha256 = validHash
            )
        )
    )
}
