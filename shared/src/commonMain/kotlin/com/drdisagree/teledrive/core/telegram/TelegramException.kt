package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError

/** [retryAfterSeconds] is set for FLOOD_WAIT (429) errors. */
class TelegramException(
    val code: Int,
    override val message: String,
    val retryAfterSeconds: Int? = null
) : Exception(message) {

    val isRateLimit: Boolean get() = code == RATE_LIMIT_CODE

    val isTimeout: Boolean get() = code == TIMEOUT_CODE

    val isNotFound: Boolean get() = code == NOT_FOUND_CODE

    val meansInaccessible: Boolean get() = code in inaccessibleCodes

    val isChannelLimit: Boolean
        get() = message.contains("CHANNELS_TOO_MUCH", ignoreCase = true) ||
                message.contains("too many chats", ignoreCase = true) ||
                message.contains("Too much chats", ignoreCase = true)

    val isNetworkFailure: Boolean
        get() = code == 500 && message.contains(
            "network",
            ignoreCase = true
        )

    fun toAppError(): AppError = when {
        isRateLimit -> AppError.RateLimited(retryAfterSeconds ?: 0)
        isTimeout -> AppError.Timeout()
        isNetworkFailure -> AppError.NetworkUnavailable
        else -> AppError.TelegramError(code, message)
    }

    companion object {
        const val TIMEOUT_CODE = 408
        private const val NOT_FOUND_CODE = 404
        private const val RATE_LIMIT_CODE = 429
        private const val RATE_LIMIT_MESSAGE = "Too Many Requests"
        private val inaccessibleCodes = setOf(400, 403, NOT_FOUND_CODE, 406)
        private val floodWaitRegex = Regex("retry after (\\d+)", RegexOption.IGNORE_CASE)

        fun from(code: Int, message: String): TelegramException {
            val rateLimited = code == RATE_LIMIT_CODE ||
                    message.startsWith(RATE_LIMIT_MESSAGE, ignoreCase = true)
            if (!rateLimited) return TelegramException(code, message)

            val retryAfter = floodWaitRegex.find(message)?.groupValues?.get(1)?.toIntOrNull()

            return TelegramException(RATE_LIMIT_CODE, message, retryAfter)
        }
    }
}
