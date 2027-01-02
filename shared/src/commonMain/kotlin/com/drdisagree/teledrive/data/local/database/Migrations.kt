package com.drdisagree.teledrive.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.data.local.NameSortKey
import com.drdisagree.teledrive.domain.model.FileCategory

val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `access` TEXT NOT NULL DEFAULT 'OWNER'")
    }
}

val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `fileSortField` TEXT")
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `fileSortDirection` TEXT")
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `folderSortField` TEXT")
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `folderSortDirection` TEXT")
    }
}

val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """DELETE FROM `thumbnails` WHERE `fileId` IN (
                   SELECT `id` FROM `files`
                    WHERE `localPath` IS NOT NULL
                      AND (`mimeType` = 'application/vnd.android.package-archive' OR `name` LIKE '%.apk')
               )"""
        )
    }
}

val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `backup_sessions` ADD COLUMN `chatId` INTEGER")

        val unfinished = "SELECT id FROM backup_sessions WHERE chatId IS NULL AND status IN ('RUNNING', 'PAUSED')"

        connection.execSQL(
            """INSERT INTO `backup_sessions` (`id`, `trigger`, `status`, `totalFiles`, `completedFiles`,
                   `failedFiles`, `skippedFiles`, `totalBytes`, `transferredBytes`, `startedAt`, `chatId`)
               SELECT s.`id` || ':' || t.`chatId`, s.`trigger`, s.`status`,
                      SUM(t.`state` != 'CANCELLED'),
                      SUM(t.`state` = 'COMPLETED'),
                      SUM(t.`state` = 'FAILED'),
                      0,
                      SUM(CASE WHEN t.`state` != 'CANCELLED' THEN t.`sizeBytes` ELSE 0 END),
                      SUM(CASE WHEN t.`state` = 'COMPLETED' THEN t.`sizeBytes` ELSE 0 END),
                      s.`startedAt`, t.`chatId`
                 FROM `backup_sessions` s JOIN `transfers` t ON t.`backupSessionId` = s.`id`
                WHERE s.`id` IN ($unfinished) AND t.`chatId` IS NOT NULL
                GROUP BY s.`id`, t.`chatId`"""
        )

        connection.execSQL(
            """UPDATE `transfers` SET `backupSessionId` = `backupSessionId` || ':' || `chatId`
                WHERE `chatId` IS NOT NULL AND `backupSessionId` IN ($unfinished)"""
        )

        connection.execSQL(
            """UPDATE `backup_sessions` SET `status` = 'CANCELLED'
                WHERE `id` IN ($unfinished)
                  AND `id` NOT IN (
                      SELECT `backupSessionId` FROM `transfers` WHERE `backupSessionId` IS NOT NULL
                  )"""
        )
    }
}

val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `caption_overrides` (`chatId` INTEGER NOT NULL, " +
                    "`messageId` INTEGER NOT NULL, `caption` TEXT NOT NULL, `clock` INTEGER NOT NULL, " +
                    "`pendingPublish` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`chatId`, `messageId`))"
        )
    }
}

val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `folder_tombstones` ADD COLUMN `pendingPublish` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `files` ADD COLUMN `nameKey` TEXT NOT NULL DEFAULT ''")

        val names = connection.prepare("SELECT id, name FROM files").use { statement ->
            buildList { while (statement.step()) add(statement.getText(0) to statement.getText(1)) }
        }

        connection.prepare("UPDATE files SET nameKey = ? WHERE id = ?").use { statement ->
            names.forEach { (id, name) ->
                statement.bindText(1, NameSortKey.of(name))
                statement.bindText(2, id)
                statement.step()
                statement.reset()
            }
        }
    }
}

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `playback_positions` (`fileId` TEXT NOT NULL, " +
                    "`positionMs` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`fileId`))"
        )
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `storage_channels` ADD COLUMN `sharedKey` INTEGER NOT NULL DEFAULT 0"
        )

        connection.execSQL(
            "UPDATE `storage_channels` SET `sharedKey` = 1 WHERE `ownKey` = 0 AND `chatId` IN " +
                    "(SELECT `chatId` FROM `files` WHERE `isEncrypted` = 1)"
        )
    }
}

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `storage_channels` ADD COLUMN `ownKey` INTEGER NOT NULL DEFAULT 0"
        )
        connection.execSQL("ALTER TABLE `storage_channels` ADD COLUMN `encryptUploads` INTEGER")
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(connection: SQLiteConnection) {
        val changes = mutableListOf<Pair<String, String>>()
        connection.prepare("SELECT `id`, `name`, `mimeType`, `category` FROM `files`").use { rows ->
            while (rows.step()) {
                val category = FileCategory.fromMimeType(rows.getText(2), rows.getText(1)).name
                if (category != rows.getText(3)) changes += rows.getText(0) to category
            }
        }

        connection.prepare("UPDATE `files` SET `category` = ? WHERE `id` = ?").use { update ->
            changes.forEach { (id, category) ->
                update.bindText(1, category)
                update.bindText(2, id)
                update.step()
                update.reset()
            }
        }
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `folders` ADD COLUMN `icon` TEXT")
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `storage_channels` ADD COLUMN `backupPaused` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `folder_tombstones` ADD COLUMN `mergedInto` TEXT")
    }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `storage_channels` ADD COLUMN `replacingBackupFolders` TEXT NOT NULL DEFAULT ''"
        )
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(connection: SQLiteConnection) {
        MimeTypes.byExtension.forEach { (extension, mimeType) ->
            connection.execSQL(
                "UPDATE `files` SET `mimeType` = '$mimeType', " +
                        "`category` = '${FileCategory.fromMimeType(mimeType).name}' " +
                        "WHERE `mimeType` IN ('${MimeTypes.GENERIC}', " +
                        "'application/x-troff-msvideo') " +
                        "AND LOWER(`name`) LIKE '%.$extension'"
            )
        }
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `storage_channels` ADD COLUMN `pausedBackupFolders` TEXT NOT NULL DEFAULT ''"
        )
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `files` ADD COLUMN `remoteBase` TEXT")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `files` ADD COLUMN `manifestExtra` TEXT")
        connection.execSQL("ALTER TABLE `folders` ADD COLUMN `extra` TEXT")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `backup_records` ADD COLUMN `chatId` INTEGER")
        connection.execSQL(
            "UPDATE `backup_records` SET `chatId` = " +
                    "(SELECT `chatId` FROM `files` WHERE `files`.`id` = `backup_records`.`fileId`)"
        )

        connection.execSQL("DROP INDEX IF EXISTS `index_backup_records_sourcePath`")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_backup_records_sourcePath_chatId` " +
                    "ON `backup_records` (`sourcePath`, `chatId`)"
        )
    }
}

/**
 * Rebuilds the tables since SQLite has RENAME COLUMN only from 3.25 (API 30). Room turns
 * foreign keys on after migrating, so dropping the old tables cascades nothing.
 */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `folders_new` (`id` TEXT NOT NULL, `chatId` " +
                    "INTEGER, `parentId` TEXT, `name` TEXT NOT NULL, `isHidden` INTEGER NOT " +
                    "NULL, `isArchived` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, " +
                    "`isAvailableOffline` INTEGER NOT NULL, `trashedAt` INTEGER, " +
                    "`preTrashParentId` TEXT, `pendingPublish` INTEGER NOT NULL, `createdAt` " +
                    "INTEGER NOT NULL, `modifiedAt` INTEGER NOT NULL, `changedAt` INTEGER NOT " +
                    "NULL, PRIMARY KEY(`id`), FOREIGN KEY(`parentId`) REFERENCES " +
                    "`folders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "INSERT INTO `folders_new` (`id`, `chatId`, `parentId`, `name`, " +
                    "`isHidden`, `isArchived`, `isFavorite`, `isAvailableOffline`, " +
                    "`trashedAt`, `preTrashParentId`, `pendingPublish`, `createdAt`, " +
                    "`modifiedAt`, `changedAt`) SELECT `id`, `chatId`, `parentId`, `name`, " +
                    "`isHidden`, `isArchived`, `isFavorite`, `isPinned`, `trashedAt`, " +
                    "`preTrashParentId`, `pendingPublish`, `createdAt`, `modifiedAt`, " +
                    "`changedAt` FROM `folders`"
        )

        connection.execSQL("DROP TABLE `folders`")
        connection.execSQL("ALTER TABLE `folders_new` RENAME TO `folders`")

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_folders_parentId` ON `folders` " +
                    "(`parentId`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_folders_name` ON `folders` (`name`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_folders_chatId` ON `folders` " +
                    "(`chatId`)"
        )

        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `files_new` (`id` TEXT NOT NULL, `folderId` " +
                    "TEXT, `name` TEXT NOT NULL, `sizeBytes` INTEGER NOT NULL, `mimeType` " +
                    "TEXT NOT NULL, `category` TEXT NOT NULL, `localPath` TEXT, `contentHash` " +
                    "TEXT, `chatId` INTEGER, `messageId` INTEGER, `remoteFileId` TEXT, " +
                    "`remoteUniqueId` TEXT, `backupState` TEXT NOT NULL, `isHidden` INTEGER " +
                    "NOT NULL, `isArchived` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, " +
                    "`isAvailableOffline` INTEGER NOT NULL, `isEncrypted` INTEGER NOT NULL, " +
                    "`width` INTEGER, `height` INTEGER, `durationMs` INTEGER, `trashedAt` " +
                    "INTEGER, `preTrashFolderId` TEXT, `pendingPublish` INTEGER NOT NULL, " +
                    "`partCount` INTEGER NOT NULL, `iconFileId` TEXT, `createdAt` INTEGER NOT " +
                    "NULL, `modifiedAt` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY " +
                    "KEY(`id`), FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE " +
                    "NO ACTION ON DELETE SET NULL )"
        )
        connection.execSQL(
            "INSERT INTO `files_new` (`id`, `folderId`, `name`, `sizeBytes`, " +
                    "`mimeType`, `category`, `localPath`, `contentHash`, `chatId`, " +
                    "`messageId`, `remoteFileId`, `remoteUniqueId`, `backupState`, " +
                    "`isHidden`, `isArchived`, `isFavorite`, `isAvailableOffline`, " +
                    "`isEncrypted`, `width`, `height`, `durationMs`, `trashedAt`, " +
                    "`preTrashFolderId`, `pendingPublish`, `partCount`, `iconFileId`, " +
                    "`createdAt`, `modifiedAt`, `addedAt`) SELECT `id`, `folderId`, `name`, " +
                    "`sizeBytes`, `mimeType`, `category`, `localPath`, `contentHash`, " +
                    "`chatId`, `messageId`, `remoteFileId`, `remoteUniqueId`, `backupState`, " +
                    "`isHidden`, `isArchived`, `isFavorite`, `isPinned`, `isEncrypted`, " +
                    "`width`, `height`, `durationMs`, `trashedAt`, `preTrashFolderId`, " +
                    "`pendingPublish`, `partCount`, `iconFileId`, `createdAt`, `modifiedAt`, " +
                    "`addedAt` FROM `files`"
        )

        connection.execSQL("DROP TABLE `files`")
        connection.execSQL("ALTER TABLE `files_new` RENAME TO `files`")

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_folderId` ON `files` " +
                    "(`folderId`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_name` ON `files` (`name`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_category` ON `files` " +
                    "(`category`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_backupState` ON `files` " +
                    "(`backupState`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_trashedAt` ON `files` " +
                    "(`trashedAt`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_remoteUniqueId` ON `files` " +
                    "(`remoteUniqueId`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_localPath` ON `files` " +
                    "(`localPath`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_contentHash` ON `files` " +
                    "(`contentHash`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_files_pendingPublish` ON `files` " +
                    "(`pendingPublish`)"
        )
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `folder_tombstones` (`id` TEXT NOT NULL, " +
                    "`chatId` INTEGER, `deletedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

/** modifiedAt only moves on a rename or a move, so it cannot order flag and trash changes. */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE folders ADD COLUMN changedAt INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("UPDATE folders SET changedAt = modifiedAt")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE files ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE folders ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE files ADD COLUMN iconFileId TEXT")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS proxies (" +
                    "id TEXT NOT NULL PRIMARY KEY, " +
                    "label TEXT NOT NULL, " +
                    "type TEXT NOT NULL, " +
                    "host TEXT NOT NULL, " +
                    "port INTEGER NOT NULL, " +
                    "username TEXT, " +
                    "password TEXT, " +
                    "secret TEXT, " +
                    "addedAt INTEGER NOT NULL)"
        )
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE transfers ADD COLUMN stage TEXT")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS file_parts (" +
                    "fileId TEXT NOT NULL, " +
                    "partIndex INTEGER NOT NULL, " +
                    "chatId INTEGER, " +
                    "messageId INTEGER, " +
                    "remoteFileId TEXT, " +
                    "remoteUniqueId TEXT, " +
                    "plainOffset INTEGER NOT NULL, " +
                    "plainSize INTEGER NOT NULL, " +
                    "storedSize INTEGER NOT NULL, " +
                    "uploadedAt INTEGER NOT NULL, " +
                    "PRIMARY KEY(fileId, partIndex))"
        )

        connection.execSQL("CREATE INDEX IF NOT EXISTS index_file_parts_fileId ON file_parts(fileId)")
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_file_parts_remoteUniqueId " +
                    "ON file_parts(remoteUniqueId)"
        )

        connection.execSQL("ALTER TABLE files ADD COLUMN partCount INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS pending_deletes (" +
                    "chatId INTEGER NOT NULL, " +
                    "messageId INTEGER NOT NULL, " +
                    "fileId TEXT NOT NULL, " +
                    "PRIMARY KEY(chatId, messageId))"
        )
    }
}

/** Rows start clean: the captions and folder document already describe what is in Telegram. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE files ADD COLUMN pendingPublish INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE folders ADD COLUMN pendingPublish INTEGER NOT NULL DEFAULT 0")

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_files_pendingPublish " +
                    "ON files(pendingPublish)"
        )
    }
}

/**
 * Existing rows get no owner and are adopted by the first channel that opens, keeping a wiped index
 * in step.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE storage_channels " +
                    "ADD COLUMN defaultsSeeded INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE storage_channels " +
                    "ADD COLUMN remoteFileCount INTEGER NOT NULL DEFAULT 0"
        )
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE folders ADD COLUMN chatId INTEGER")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_folders_chatId ON folders(chatId)")

        connection.execSQL("ALTER TABLE exclusions ADD COLUMN chatId INTEGER")
        connection.execSQL("DROP INDEX IF EXISTS index_exclusions_type_value")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_exclusions_chatId_type_value " +
                    "ON exclusions(chatId, type, value)"
        )

        connection.execSQL(
            """CREATE TABLE IF NOT EXISTS storage_channels (
                   chatId INTEGER NOT NULL PRIMARY KEY,
                   title TEXT NOT NULL,
                   backupFolders TEXT NOT NULL DEFAULT '',
                   photoPath TEXT,
                   defaultsSeeded INTEGER NOT NULL DEFAULT 0,
                   remoteFileCount INTEGER NOT NULL DEFAULT 0,
                   addedAt INTEGER NOT NULL,
                   lastOpenedAt INTEGER NOT NULL
               )"""
        )
    }
}
