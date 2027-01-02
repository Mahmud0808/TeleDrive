package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection

/** Files and folders carry the owning chatId, so several drives share one database. */
@Entity(tableName = "storage_channels")
data class StorageChannelEntity(
    @PrimaryKey val chatId: Long,
    val title: String,
    val backupFolders: String = "",
    val pausedBackupFolders: String = "",
    val replacingBackupFolders: String = "",
    val backupPaused: Boolean = false,
    val ownKey: Boolean = false,
    val sharedKey: Boolean = false,
    val encryptUploads: Boolean? = null,
    val photoPath: String? = null,
    /** Set once the starting exclusions were added, so removals stay removed. */
    val defaultsSeeded: Boolean = false,
    val remoteFileCount: Int = 0,
    val fileSortField: FileSortField? = null,
    val fileSortDirection: SortDirection? = null,
    val folderSortField: FileSortField? = null,
    val folderSortDirection: SortDirection? = null,
    val access: DriveAccess = DriveAccess.OWNER,
    val addedAt: Long,
    val lastOpenedAt: Long
)
