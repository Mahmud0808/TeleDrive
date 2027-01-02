package com.drdisagree.teledrive.domain.model

data class DriveChannel(
    val chatId: Long,
    val title: String,
    val fileCount: Int,
    val remoteFileCount: Int,
    val storedBytes: Long,
    val backupFolders: Set<String>,
    val pausedBackupFolders: Set<String> = emptySet(),
    val replacingBackupFolders: Set<String> = emptySet(),
    val backupPaused: Boolean = false,
    val ownKey: Boolean = false,
    val keyReady: Boolean = false,
    val encryptUploads: Boolean = false,
    val photoPath: String?,
    val isActive: Boolean,
    val isIndexed: Boolean,
    val lastOpenedAt: Long,
    val lockedFiles: Int = 0,
    val access: DriveAccess = DriveAccess.OWNER,
    val canEdit: Boolean = true
) {

    /** The part the user chose, empty for a drive that was never named. */
    val label: String
        get() = title.removePrefix(DRIVE_PREFIX).trim()

    val owned: Boolean
        get() = access == DriveAccess.OWNER

    val activeBackupFolders: Set<String>
        get() = backupFolders - pausedBackupFolders

    val backingUpFolders: Set<String>
        get() = if (backupPaused || !canEdit) emptySet() else activeBackupFolders

    val displayName: String
        get() = displayNameOf(title)

    companion object {
        const val DRIVE_PREFIX = "TeleDrive"

        fun displayNameOf(title: String): String =
            title.removePrefix(DRIVE_PREFIX).trim().ifEmpty { DRIVE_PREFIX }
    }
}
