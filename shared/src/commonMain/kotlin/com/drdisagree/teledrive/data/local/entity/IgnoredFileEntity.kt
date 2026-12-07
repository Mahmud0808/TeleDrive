package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One ignore-list entry. Removed entries stay as tombstones ([removedAt] set) for a while, so a
 * merge with an older cloud copy cannot quietly re-ignore a file the user un-ignored, and so a
 * stale copy cannot drop one the user just ignored.
 */
@Entity(
    tableName = "ignored_files",
    indices = [
        Index("chatId"),
        Index("name", "sizeBytes")
    ]
)
data class IgnoredFileEntity(
    @PrimaryKey val id: String,
    val chatId: Long?,
    val path: String?,
    val name: String,
    val sizeBytes: Long,
    val contentHash: String?,
    val createdAt: Long,
    /** Path below the storage root, e.g. `DCIM/Camera/a.jpg`, so other devices match it too. */
    val relativePath: String? = null,
    /** Last local or remote change; the newer side wins when two copies are merged. */
    val updatedAt: Long = 0,
    /** Set when the user removed the entry; such rows never ignore anything. */
    val removedAt: Long? = null,
    /** True until the change has been published to the channel's folder-state document. */
    val pendingPublish: Boolean = false
)
