package com.drdisagree.teledrive.core.update

import com.drdisagree.teledrive.core.files.Hashing
import com.drdisagree.teledrive.data.repository.FakeStoragePaths
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseAssetDownloaderTest {

    private val payload = "hello-teledrive-update-payload".toByteArray()
    private val validHash = Hashing.sha256(ByteArrayInputStream(payload))!!

    @Test
    fun `downloads through allowed redirect verifies hash and reuses file`() = runBlocking {
        val paths = FakeStoragePaths()
        val calls = AtomicInteger(0)
        val downloader = ReleaseAssetDownloader(paths) { url ->
            calls.incrementAndGet()
            if (url.startsWith("https://github.com/")) {
                redirect("https://objects.githubusercontent.com/bucket/asset.msi")
            } else {
                ok(payload)
            }
        }
        val selected = selected(payload.size.toLong(), validHash)

        val progress = mutableListOf<Long>()
        val first = downloader.download(selected) { done, _ -> progress += done }
        assertTrue(first is UpdateDownloadResult.Success)
        val file = File((first as UpdateDownloadResult.Success).filePath)
        assertArrayEquals(payload, file.readBytes())
        assertTrue(progress.last() == payload.size.toLong())
        assertEquals(2, calls.get())

        val second = downloader.download(selected) { _, _ -> }
        assertTrue(second is UpdateDownloadResult.Success)
        assertEquals(2, calls.get())
    }

    @Test
    fun `wrong digest deletes partial and returns verification failure`() = runBlocking {
        val paths = FakeStoragePaths()
        val downloader = ReleaseAssetDownloader(paths) { ok(payload) }
        val wrongHash = "0".repeat(64)

        val result = downloader.download(selected(payload.size.toLong(), wrongHash)) { _, _ -> }

        assertEquals(UpdateDownloadResult.Failure(UpdateFailure.VerificationFailed), result)
        assertEquals(0, downloader.updatesDir().listFiles().orEmpty().size)
    }

    @Test
    fun `too long response stops reading early and deletes partial`() = runBlocking {
        val paths = FakeStoragePaths()
        val bytesRead = AtomicInteger(0)
        val chunkSize = 64 * 1024
        val expectedSize = 100L
        val downloader = ReleaseAssetDownloader(paths) {
            UpdateHttpResponse(
                200,
                null,
                -1L,
                object : InputStream() {
                    override fun read(): Int = 'a'.code

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        val count = minOf(len, chunkSize)
                        bytesRead.addAndGet(count)
                        return count
                    }
                }
            ) {}
        }

        val result = downloader.download(selected(expectedSize, validHash)) { _, _ -> }

        assertEquals(UpdateDownloadResult.Failure(UpdateFailure.VerificationFailed), result)
        assertEquals(chunkSize, bytesRead.get())
        assertEquals(0, downloader.updatesDir().listFiles().orEmpty().size)
    }

    @Test
    fun `too short response deletes partial`() = runBlocking {
        val paths = FakeStoragePaths()
        val shorter = payload.copyOf(payload.size - 5)
        val downloader = ReleaseAssetDownloader(paths) {
            UpdateHttpResponse(200, null, -1L, ByteArrayInputStream(shorter)) {}
        }

        val result = downloader.download(selected(payload.size.toLong(), validHash)) { _, _ -> }

        assertEquals(UpdateDownloadResult.Failure(UpdateFailure.VerificationFailed), result)
        assertEquals(0, downloader.updatesDir().listFiles().orEmpty().size)
    }

    @Test
    fun `rejects bad redirect host and http downgrade`() = runBlocking {
        val paths = FakeStoragePaths()
        val badTargets = listOf(
            "http://objects.githubusercontent.com/file.msi",
            "https://evil.example/file.msi",
            "https://evilgithubusercontent.com/file.msi"
        )
        for (target in badTargets) {
            val followed = mutableListOf<String>()
            val downloader = ReleaseAssetDownloader(paths) { url ->
                if (url.startsWith("https://github.com/")) {
                    redirect(target)
                } else {
                    followed += url
                    ok(payload)
                }
            }
            val result = downloader.download(selected(payload.size.toLong(), validHash)) { _, _ -> }
            assertTrue("Must not follow redirect to $target", followed.isEmpty())
            assertEquals(UpdateDownloadResult.Failure(UpdateFailure.DownloadFailed), result)
        }
    }

    @Test
    fun `cancellation deletes partial file`() = runBlocking {
        val paths = FakeStoragePaths()
        val started = AtomicBoolean(false)
        val downloader = ReleaseAssetDownloader(paths) {
            UpdateHttpResponse(
                200,
                null,
                payload.size.toLong(),
                object : InputStream() {
                    override fun read(): Int = 'a'.code

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        started.set(true)
                        Thread.sleep(20)
                        b[off] = 'a'.code.toByte()
                        return 1
                    }
                }
            ) {}
        }

        val job = launch(Dispatchers.Default) {
            try {
                downloader.download(selected(payload.size.toLong(), validHash)) { _, _ -> }
            } catch (_: CancellationException) {
            }
        }
        while (!started.get()) Thread.sleep(POLL_MS)
        job.cancelAndJoin()

        val files = downloader.updatesDir().listFiles().orEmpty()
        assertFalse(files.any { it.name.endsWith(".part") })
    }

    @Test
    fun `verifyForInstall deletes tampered file`() = runBlocking {
        val paths = FakeStoragePaths()
        val downloader = ReleaseAssetDownloader(paths) { ok(payload) }
        val selected = selected(payload.size.toLong(), validHash)
        val success = downloader.download(selected) { _, _ -> } as UpdateDownloadResult.Success
        File(success.filePath).writeBytes("tampered".toByteArray())

        val verifiedPath = downloader.verifyForInstall(success.filePath, selected)

        assertNull(verifiedPath)
        assertFalse(File(success.filePath).exists())
    }

    @Test
    fun `verifyForInstall returns null for deleted file`() = runBlocking {
        val paths = FakeStoragePaths()
        val downloader = ReleaseAssetDownloader(paths) { ok(payload) }
        val selected = selected(payload.size.toLong(), validHash)
        val missing = File(downloader.updatesDir(), selected.localFileName)

        assertNull(downloader.verifyForInstall(missing.absolutePath, selected))
    }

    @Test
    fun `rejects more than five redirects and non-200 responses`() = runBlocking {
        val paths = FakeStoragePaths()
        val hops = AtomicInteger(0)
        val tooMany = ReleaseAssetDownloader(paths) {
            hops.incrementAndGet()
            redirect("https://objects.githubusercontent.com/hop-${hops.get()}.msi")
        }
        assertEquals(
            UpdateDownloadResult.Failure(UpdateFailure.DownloadFailed),
            tooMany.download(selected(payload.size.toLong(), validHash)) { _, _ -> }
        )
        assertEquals(ReleaseAssetDownloader.MAX_REDIRECTS + 1, hops.get())

        val notFound = ReleaseAssetDownloader(paths) {
            UpdateHttpResponse(404, null, -1L, ByteArrayInputStream(ByteArray(0))) {}
        }
        assertEquals(
            UpdateDownloadResult.Failure(UpdateFailure.DownloadFailed),
            notFound.download(selected(payload.size.toLong(), validHash)) { _, _ -> }
        )
    }

    @Test
    fun `findVerified deletes tampered file and cleanupStale keeps only newer versions`() = runBlocking {
        val paths = FakeStoragePaths()
        val downloader = ReleaseAssetDownloader(paths) { ok(payload) }
        val selected = selected(payload.size.toLong(), validHash)
        val tampered = File(downloader.updatesDir(), selected.localFileName).apply {
            writeBytes("bad".toByteArray())
        }

        assertNull(downloader.findVerified(selected))
        assertFalse(tampered.exists())

        val dir = downloader.updatesDir()
        val older = File(dir, "teledrive-update-1.8.0.msi").apply { writeText("old") }
        val same = File(dir, "teledrive-update-1.8.1.msi").apply { writeText("same") }
        val partial = File(dir, "teledrive-update-1.8.2.msi.part").apply { writeText("part") }
        val newer = File(dir, "teledrive-update-1.8.2.msi").apply { writeText("new") }
        val stray = File(dir, "notes.txt").apply { writeText("stray") }

        downloader.cleanupStale { UpdateChecker("1.8.1").isNewer(it) }

        assertFalse(older.exists())
        assertFalse(same.exists())
        assertFalse(partial.exists())
        assertFalse(stray.exists())
        assertTrue(newer.exists())
    }

    @Test
    fun `cancelling closes connection and treats IOException as cancellation`() = runBlocking {
        val paths = FakeStoragePaths()
        val insideRead = CountDownLatch(1)
        val closed = CountDownLatch(1)
        val cancelled = AtomicBoolean(false)
        val returnedFailure = AtomicBoolean(false)
        val downloader = ReleaseAssetDownloader(paths) {
            UpdateHttpResponse(
                200,
                null,
                payload.size.toLong(),
                object : InputStream() {
                    override fun read(): Int = -1

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        insideRead.countDown()
                        val wasClosed = closed.await(BLOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        if (wasClosed) throw IOException("Socket closed")
                        return -1
                    }
                },
                onClose = { closed.countDown() }
            )
        }

        val job = launch(Dispatchers.Default) {
            try {
                val res = downloader.download(selected(payload.size.toLong(), validHash)) { _, _ -> }
                if (res is UpdateDownloadResult.Failure) returnedFailure.set(true)
            } catch (_: CancellationException) {
                cancelled.set(true)
            }
        }
        assertTrue(insideRead.await(BLOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS))

        job.cancel()
        withTimeout(CANCEL_TIMEOUT_MS) { job.join() }

        assertEquals(0L, closed.count)
        assertTrue("Expected CancellationException", cancelled.get())
        assertFalse("Must not return Failure on cancel", returnedFailure.get())
        assertEquals(0, downloader.updatesDir().listFiles().orEmpty().size)
    }

    private companion object {
        const val POLL_MS = 10L
        const val BLOCK_TIMEOUT_SECONDS = 5L
        const val CANCEL_TIMEOUT_MS = 2_000L
    }
}

private fun ok(bytes: ByteArray) = UpdateHttpResponse(
    statusCode = 200,
    location = null,
    contentLength = bytes.size.toLong(),
    body = ByteArrayInputStream(bytes),
    onClose = {}
)

private fun redirect(location: String) = UpdateHttpResponse(
    statusCode = 302,
    location = location,
    contentLength = -1L,
    body = ByteArrayInputStream(ByteArray(0)),
    onClose = {}
)

private fun selected(size: Long, sha256: String) = SelectedAsset(
    asset = ReleaseAsset(
        name = "TeleDrive-1.8.2.msi",
        downloadUrl = "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
        sizeBytes = size,
        sha256 = sha256
    ),
    localFileName = "teledrive-update-1.8.2.msi"
)
