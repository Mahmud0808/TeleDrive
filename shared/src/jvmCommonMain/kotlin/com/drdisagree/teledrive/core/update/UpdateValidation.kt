package com.drdisagree.teledrive.core.update

import java.net.URI

internal object UpdateValidation {

    const val DOWNLOAD_PATH_PREFIX = "/Mahmud0808/TeleDrive/releases/download/"
    const val REPOSITORY_PREFIX = "/Mahmud0808/TeleDrive/"
    private const val SHA256_PREFIX = "sha256:"
    private const val DEFAULT_PORT = -1
    private const val HTTPS_PORT = 443
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")

    fun parseSha256(digest: String?): String? = digest
        ?.trim()
        ?.takeIf { it.startsWith(SHA256_PREFIX, ignoreCase = true) }
        ?.substring(SHA256_PREFIX.length)
        ?.let(::normalizeSha256)

    fun normalizeSha256(hash: String?): String? = hash
        ?.takeIf(SHA256_REGEX::matches)
        ?.lowercase()

    fun safePageUrl(url: String): String =
        if (isValidHttpsGithubUrl(url, REPOSITORY_PREFIX)) url else AppLinks.RELEASES

    fun isAllowedDownloadUrl(url: String, initial: Boolean): Boolean = if (initial) {
        isValidHttpsGithubUrl(url, DOWNLOAD_PATH_PREFIX)
    } else {
        isAllowedRedirectUrl(url)
    }

    private fun isValidHttpsGithubUrl(url: String, pathPrefix: String): Boolean {
        val uri = parseHttpsUri(url)
        val rawPath = uri?.rawPath.orEmpty()
        val decodedPath = uri?.path.orEmpty()
        return uri != null &&
            uri.host?.lowercase() == "github.com" &&
            isSafePath(rawPath, pathPrefix) &&
            isSafePath(decodedPath, pathPrefix)
    }

    private fun isAllowedRedirectUrl(url: String): Boolean {
        val uri = parseHttpsUri(url)
        val host = uri?.host?.lowercase()
        val rawPath = uri?.rawPath.orEmpty()
        val decodedPath = uri?.path.orEmpty()
        return uri != null &&
            (host == "github.com" || host?.endsWith(".githubusercontent.com") == true) &&
            !hasTraversal(rawPath) &&
            !hasTraversal(decodedPath)
    }

    private fun parseHttpsUri(url: String): URI? = runCatching { URI(url) }.getOrNull()
        ?.takeIf { uri ->
            uri.scheme?.lowercase() == "https" &&
                uri.rawUserInfo == null &&
                (uri.port == DEFAULT_PORT || uri.port == HTTPS_PORT)
        }

    private fun isSafePath(path: String, prefix: String): Boolean =
        path.startsWith(prefix) && !hasTraversal(path)

    private fun hasTraversal(path: String): Boolean =
        path.contains("..") ||
            path.contains('\\') ||
            path.contains("%2e%2e", ignoreCase = true) ||
            path.contains("%5c", ignoreCase = true)
}
