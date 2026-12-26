package com.drdisagree.teledrive.core.telegram

/** [retryAfterSeconds] is set for FLOOD_WAIT (429) errors. */
class TelegramException(
    val code: Int,
    override val message: String,
    val retryAfterSeconds: Int? = null
) : Exception(message) {

    val isRateLimit: Boolean get() = code == 429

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

    companion object {
        const val TIMEOUT_CODE = 408
        private const val NOT_FOUND_CODE = 404
        private val inaccessibleCodes = setOf(400, 403, NOT_FOUND_CODE, 406)
        private val floodWaitRegex = Regex("retry after (\\d+)", RegexOption.IGNORE_CASE)

        fun from(code: Int, message: String): TelegramException {
            val retryAfter = if (code == 429) {
                floodWaitRegex.find(message)?.groupValues?.get(1)?.toIntOrNull()
            } else null

            return TelegramException(code, message, retryAfter)
        }
    }
}
