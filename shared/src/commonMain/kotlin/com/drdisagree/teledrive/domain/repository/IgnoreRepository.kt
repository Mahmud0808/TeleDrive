package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.domain.model.IgnoredFile
import kotlinx.coroutines.flow.Flow

interface IgnoreRepository {

    fun observeAll(): Flow<List<IgnoredFile>>

    /** One snapshot for the whole backup scan; per-file lookups would be too slow. */
    suspend fun snapshot(): List<IgnoredFile>

    /** Every change is pushed to the channel right after, so other devices follow it. */
    suspend fun add(path: String?, name: String, sizeBytes: Long, contentHash: String?)

    suspend fun removeMatching(path: String?, name: String, sizeBytes: Long)

    /**
     * Ignores exactly this path and nothing else, so another file with the same name and size
     * (for example the copy kept by the duplicate cleanup) still backs up normally.
     */
    suspend fun addPathOnly(path: String, name: String, contentHash: String?)

    /** Drops the path-only entry for [path], if any. Regular ignore entries are left alone. */
    suspend fun removePathOnly(path: String)

    /** Replaces the chat's local list with the one carried in the remote folder state. */
    suspend fun restore(chatId: Long, entries: List<IgnoredFile>)

    /** The single check every upload path goes through. */
    suspend fun isIgnored(path: String?, name: String, sizeBytes: Long): Boolean

    /**
     * Pulls ignores made on other devices when the local copy has not been refreshed for a while.
     * Failures are swallowed: the local list still applies, and so does the check right before
     * each upload.
     */
    suspend fun refreshFromCloud()
}
