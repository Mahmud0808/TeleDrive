package com.drdisagree.teledrive.core.update

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.Hashing
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReleaseAssetDownloader(
    private val storagePaths: AppStoragePaths,
    private val httpClient: UpdateHttpClient = defaultHttpClient()
) {

    fun updatesDir(): File = File(storagePaths.cacheDir, UPDATES_DIR).apply { mkdirs() }

    suspend fun findVerified(selected: SelectedAsset): String? = withContext(Dispatchers.IO) {
        val file = safeTargetFile(updatesDir(), selected.localFileName) ?: return@withContext null
        when {
            !file.exists() -> null
            verifyFile(file, selected) -> file.absolutePath
            else -> {
                runCatching { file.delete() }
                null
            }
        }
    }

    suspend fun download(
        selected: SelectedAsset,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        val expectedHash = UpdateValidation.normalizeSha256(selected.asset.sha256)
        val dir = updatesDir()
        val target = safeTargetFile(dir, selected.localFileName)
        val part = safeTargetFile(dir, "${selected.localFileName}.part")

        when {
            expectedHash == null || selected.asset.sizeBytes <= 0L ->
                UpdateDownloadResult.Failure(UpdateFailure.VerificationFailed)
            target == null || part == null ->
                UpdateDownloadResult.Failure(UpdateFailure.DownloadFailed)
            else -> performDownload(dir, target, part, selected, expectedHash, onProgress)
        }
    }

    suspend fun verifyForInstall(filePath: String, selected: SelectedAsset): String? =
        withContext(Dispatchers.IO) {
            val expected = safeTargetFile(updatesDir(), selected.localFileName)
            val candidate = File(filePath)
            val valid = expected != null &&
                runCatching { candidate.canonicalFile == expected.canonicalFile }.getOrDefault(false) &&
                verifyFile(expected, selected)
            if (valid) {
                expected.canonicalPath
            } else {
                SafeLog.w(TAG, "Update verification failed before install")
                expected?.let { runCatching { it.delete() } }
                null
            }
        }

    fun cleanupAll() {
        val dir = File(storagePaths.cacheDir, UPDATES_DIR)
        if (!dir.isDirectory) return
        dir.listFiles().orEmpty().forEach { runCatching { it.deleteRecursively() } }
    }

    fun cleanupStale(isNewer: (String) -> Boolean) {
        val dir = File(storagePaths.cacheDir, UPDATES_DIR)
        if (!dir.isDirectory) return
        dir.listFiles().orEmpty().forEach { file ->
            val version = UPDATE_FILE_VERSION.matchEntire(file.name)?.groupValues?.get(1)
            val keep = file.isFile &&
                version != null &&
                isNewer(version)
            if (!keep) runCatching { file.deleteRecursively() }
        }
    }

    private suspend fun performDownload(
        dir: File,
        target: File,
        part: File,
        selected: SelectedAsset,
        expectedHash: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): UpdateDownloadResult {
        dir.listFiles().orEmpty()
            .filter { it.name != target.name && it.name != part.name }
            .forEach { runCatching { it.deleteRecursively() } }
        if (target.exists() && verifyFile(target, selected)) {
            onProgress(selected.asset.sizeBytes, selected.asset.sizeBytes)
            return UpdateDownloadResult.Success(target.absolutePath)
        }
        runCatching { target.delete() }

        val required = selected.asset.sizeBytes + SPACE_MARGIN_BYTES
        val available = dir.usableSpace
        return if (available < required) {
            SafeLog.w(TAG, "Not enough space for update: need=$required free=$available")
            UpdateDownloadResult.Failure(UpdateFailure.InsufficientSpace(required, available))
        } else {
            fetchAndCommit(httpClient, target, part, selected, expectedHash, onProgress)
        }
    }

    companion object {
        internal const val MAX_REDIRECTS = 5
        internal const val BUFFER_BYTES = 64 * 1024
        internal const val PROGRESS_INTERVAL_MS = 100L
        internal val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private const val TAG = "ReleaseAssetDownloader"
        private const val UPDATES_DIR = "updates"
        private val UPDATE_FILE_VERSION = Regex("^teledrive-update-([0-9]+(?:\\.[0-9]+){1,3})\\.[A-Za-z]+$")
        private const val SPACE_MARGIN_BYTES = 32L * 1024 * 1024
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val USER_AGENT = "TeleDrive"

        fun defaultHttpClient(): UpdateHttpClient = UpdateHttpClient { url ->
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = connection.responseCode
            val stream = if (code == HttpURLConnection.HTTP_OK) {
                connection.inputStream
            } else {
                ByteArrayInputStream(ByteArray(0))
            }
            UpdateHttpResponse(
                statusCode = code,
                location = connection.getHeaderField("Location"),
                contentLength = connection.contentLengthLong,
                body = stream,
                onClose = { connection.disconnect() }
            )
        }
    }
}

private suspend fun fetchAndCommit(
    httpClient: UpdateHttpClient,
    target: File,
    part: File,
    selected: SelectedAsset,
    expectedHash: String,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
): UpdateDownloadResult = try {
    val response = openWithRedirects(httpClient, selected.asset.downloadUrl)
    val failure = if (response == null) {
        SafeLog.w("ReleaseAssetDownloader", "Update request rejected or failed redirect validation")
        UpdateFailure.DownloadFailed
    } else {
        readCancellable(response, part, selected.asset.sizeBytes, expectedHash, onProgress)
    }
    if (failure != null) {
        runCatching { part.delete() }
        UpdateDownloadResult.Failure(failure)
    } else {
        moveAtomically(part, target)
        UpdateDownloadResult.Success(target.absolutePath)
    }
} catch (e: CancellationException) {
    runCatching { part.delete() }
    throw e
} catch (e: IOException) {
    runCatching { part.delete() }
    currentCoroutineContext().ensureActive()
    SafeLog.w("ReleaseAssetDownloader", "Update download failed", e)
    UpdateDownloadResult.Failure(UpdateFailure.DownloadFailed)
}

private suspend fun readCancellable(
    response: UpdateHttpResponse,
    part: File,
    expectedSize: Long,
    expectedHash: String,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
): UpdateFailure? = coroutineScope {
    val closer = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            runCatching { response.close() }
        }
    }
    try {
        when {
            response.statusCode != HttpURLConnection.HTTP_OK -> {
                SafeLog.w("ReleaseAssetDownloader", "Update download returned HTTP ${response.statusCode}")
                UpdateFailure.DownloadFailed
            }
            response.contentLength > 0L && response.contentLength != expectedSize -> {
                SafeLog.w("ReleaseAssetDownloader", "Update content-length mismatch")
                UpdateFailure.VerificationFailed
            }
            else -> streamAndHash(response, part, expectedSize, expectedHash, onProgress)
        }
    } finally {
        closer.cancel()
    }
}

private fun openWithRedirects(httpClient: UpdateHttpClient, initialUrl: String): UpdateHttpResponse? {
    var currentUrl: String? = initialUrl
    var result: UpdateHttpResponse? = null
    var hop = 0
    while (result == null && currentUrl != null && hop <= ReleaseAssetDownloader.MAX_REDIRECTS) {
        if (!UpdateValidation.isAllowedDownloadUrl(currentUrl, initial = hop == 0)) {
            currentUrl = null
        } else {
            val response = httpClient.get(currentUrl)
            if (response.statusCode !in ReleaseAssetDownloader.REDIRECT_CODES) {
                result = response
            } else {
                val location = response.location
                response.close()
                currentUrl = if (location.isNullOrBlank() || hop == ReleaseAssetDownloader.MAX_REDIRECTS) {
                    null
                } else {
                    runCatching { URI(currentUrl).resolve(location).toString() }.getOrNull()
                }
            }
        }
        hop++
    }
    return result
}

private suspend fun streamAndHash(
    response: UpdateHttpResponse,
    partFile: File,
    expectedSize: Long,
    expectedHash: String,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
): UpdateFailure? {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(ReleaseAssetDownloader.BUFFER_BYTES)
    var totalRead = 0L
    var overflow = false
    var lastReportAt = 0L
    runCatching { partFile.delete() }
    val input = response.body
    partFile.outputStream().use { out ->
        var done = false
        while (!done) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read == -1) {
                done = true
            } else if (totalRead + read > expectedSize) {
                overflow = true
                done = true
            } else {
                totalRead += read
                digest.update(buffer, 0, read)
                out.write(buffer, 0, read)
                val now = System.currentTimeMillis()
                if (now - lastReportAt >= ReleaseAssetDownloader.PROGRESS_INTERVAL_MS ||
                    totalRead == expectedSize
                ) {
                    lastReportAt = now
                    onProgress(totalRead, expectedSize)
                }
            }
        }
    }
    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
    val ok = !overflow && totalRead == expectedSize && actualHash == expectedHash
    if (!ok) SafeLog.w("ReleaseAssetDownloader", "Update size or digest mismatch")
    return if (ok) null else UpdateFailure.VerificationFailed
}

private fun verifyFile(file: File, selected: SelectedAsset): Boolean = runCatching {
    val expectedHash = UpdateValidation.normalizeSha256(selected.asset.sha256)
    val path = file.toPath()
    val validMeta = expectedHash != null &&
        Files.isRegularFile(path) &&
        !Files.isSymbolicLink(path) &&
        file.length() == selected.asset.sizeBytes
    validMeta && Hashing.sha256(file)?.lowercase() == expectedHash
}.getOrDefault(false)

private fun safeTargetFile(dir: File, fileName: String): File? = runCatching {
    File(dir, fileName).takeIf { it.canonicalFile.parentFile == dir.canonicalFile }
}.getOrNull()

private fun moveAtomically(source: File, target: File) {
    try {
        Files.move(
            source.toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE
        )
    } catch (_: AtomicMoveNotSupportedException) {
        Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
