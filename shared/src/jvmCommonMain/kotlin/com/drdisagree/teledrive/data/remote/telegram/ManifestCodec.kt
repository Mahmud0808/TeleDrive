package com.drdisagree.teledrive.data.remote.telegram

import kotlin.io.encoding.Base64
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Captions are "td1:" plus JSON, or "tde1:" plus base64 AES-GCM of it, so a leak reveals nothing
 * about encrypted files. "tdk1:" is the same, sealed with a drive's own key.
 */
class ManifestCodec(
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(manifest: RemoteFileManifest, encrypt: Boolean, chatId: Long?): String {
        val fields = json.encodeToJsonElement(RemoteFileManifest.serializer(), manifest).jsonObject
        val payload = json.encodeToString(
            JsonObject.serializer(),
            ExtraFields.appendTo(fields, manifest.extra)
        )

        return if (encrypt) {
            val key = driveKeys.forEncryption(chatId)
            val prefix = if (driveKeys.usesOwnKey(chatId)) PREFIX_DRIVE_KEY else PREFIX_ENCRYPTED
            prefix + Base64.encode(
                streamCrypto.encryptBytes(key, payload.toByteArray(Charsets.UTF_8))
            )
        } else {
            PREFIX_PLAIN + payload
        }
    }

    fun decode(caption: String, chatId: Long?): RemoteFileManifest? = runCatching {
        when {
            caption.startsWith(PREFIX_PLAIN) -> parse(caption.removePrefix(PREFIX_PLAIN))

            caption.startsWith(PREFIX_ENCRYPTED) || caption.startsWith(PREFIX_DRIVE_KEY) -> {
                val key = keyFor(caption, chatId) ?: return null
                val plaintext = streamCrypto.decryptBytes(
                    key,
                    Base64.decode(caption.substringAfter(':'))
                )
                parse(String(plaintext, Charsets.UTF_8))
            }

            else -> null
        }
    }.getOrNull()

    private fun keyFor(caption: String, chatId: Long?): ByteArray? =
        if (caption.startsWith(PREFIX_DRIVE_KEY)) {
            chatId?.let(driveKeys::ownKey)
        } else {
            driveKeys.sharedKey(chatId)
        }

    private fun parse(payload: String): RemoteFileManifest {
        val fields = json.parseToJsonElement(payload).jsonObject
        return json.decodeFromJsonElement(RemoteFileManifest.serializer(), fields).copy(
            extra = ExtraFields.unknownIn(fields, RemoteFileManifest.serializer().descriptor)
        )
    }

    fun isEncryptedManifest(caption: String): Boolean =
        caption.startsWith(PREFIX_ENCRYPTED) || caption.startsWith(PREFIX_DRIVE_KEY)

    fun usesDriveKey(caption: String): Boolean = caption.startsWith(PREFIX_DRIVE_KEY)

    fun usesSharedKey(caption: String): Boolean = caption.startsWith(PREFIX_ENCRYPTED)

    /** True when the caption is encrypted and the key backup has not been restored yet. */
    fun isLocked(caption: String, chatId: Long?): Boolean = when {
        caption.startsWith(PREFIX_DRIVE_KEY) -> chatId == null || !driveKeys.hasOwnKey(chatId)
        caption.startsWith(PREFIX_ENCRYPTED) -> !driveKeys.hasSharedKey(chatId)
        else -> false
    }

    companion object {
        private const val PREFIX_PLAIN = "td1:"
        private const val PREFIX_ENCRYPTED = "tde1:"
        private const val PREFIX_DRIVE_KEY = "tdk1:"
    }
}
