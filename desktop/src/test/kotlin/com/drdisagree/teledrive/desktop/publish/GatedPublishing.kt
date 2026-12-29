package com.drdisagree.teledrive.desktop.publish

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.MergedFolders
import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.data.local.dao.PendingDeleteDao
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.entity.PendingDeleteEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.data.repository.FileManifestPublisher
import com.drdisagree.teledrive.data.repository.FolderMerger
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.data.repository.FolderStateSynchronizer
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import java.io.File
import java.lang.reflect.Proxy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class GatedPublishing : AutoCloseable {

    val started = Channel<Unit>(Channel.UNLIMITED)
    val release = Channel<Unit>(Channel.UNLIMITED)

    val settings = object : SettingsRepository by unused() {
        override val preferences: Flow<UserPreferences> = flowOf(UserPreferences())
    }

    private val dbFile = File.createTempFile("teledrive-publish", ".db")
    private val database = Room.databaseBuilder<TeleDriveDatabase>(name = dbFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    private val gatedDeletes = object : PendingDeleteDao by unused() {
        override suspend fun oldest(limit: Int): List<PendingDeleteEntity> {
            started.send(Unit)
            release.receive()
            return emptyList()
        }
    }

    val scheduler = DesktopPublishScheduler(drainer(), dispatchers())

    override fun close() {
        database.close()
        dbFile.delete()
    }

    private fun drainer(): PublishOutboxDrainer {
        val folderDao = database.folderDao()
        val tombstones = database.folderTombstoneDao()
        val crypto = StreamCrypto()
        val keys = DriveKeys(unused(), unused(), settings)

        return PublishOutboxDrainer(
            fileDao = database.fileDao(),
            folderDao = folderDao,
            pendingDeleteDao = gatedDeletes,
            telegramClient = unused(),
            manifestPublisher = FileManifestPublisher(
                unused(),
                ManifestCodec(crypto, keys),
                FolderPathResolver(folderDao, ActiveChannel(settings), tombstones),
                database.filePartDao(),
                database.captionOverrideDao()
            ),
            folderStateSynchronizer = FolderStateSynchronizer(
                unused(),
                unused(),
                folderDao,
                tombstones,
                settings,
                crypto,
                keys,
                FolderMerger(folderDao, database.fileDao(), tombstones, database, MergedFolders()),
                database.captionOverrideDao()
            ),
            tombstoneDao = tombstones,
            database = database
        )
    }

    private fun dispatchers() = object : DispatcherProvider by unused() {
        override val io: CoroutineDispatcher = Dispatchers.IO
    }
}

internal inline fun <reified T : Any> unused(): T = Proxy.newProxyInstance(
    T::class.java.classLoader,
    arrayOf(T::class.java)
) { _, method, _ -> throw UnsupportedOperationException(method.name) } as T
