package com.drdisagree.teledrive.desktop.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.core.crypto.FileWrappedKeyRepository
import com.drdisagree.teledrive.core.crypto.KeyBackupCodec
import com.drdisagree.teledrive.core.crypto.PassphraseKdf
import com.drdisagree.teledrive.core.crypto.SecureFileDeleter
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import com.drdisagree.teledrive.core.crypto.TdlibDatabaseKeyProviderImpl
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.dispatchers.DefaultDispatcherProvider
import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.DownloadWriter
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.core.files.LocalCopyDeleter
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.core.files.SpaceCleanupScheduler
import com.drdisagree.teledrive.core.files.sharedFilesModule
import com.drdisagree.teledrive.core.logging.debugLogModule
import com.drdisagree.teledrive.core.media.ChannelPhotoPreparer
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.media.ThumbnailMemoryCache
import com.drdisagree.teledrive.core.media.ThumbnailStore
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.permissions.PermissionChecker
import com.drdisagree.teledrive.core.power.PowerMonitor
import com.drdisagree.teledrive.core.proxy.ProxyProbe
import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.security.AppLockManager
import com.drdisagree.teledrive.core.telegram.DesktopDriveMembersClient
import com.drdisagree.teledrive.core.telegram.DesktopTelegramClient
import com.drdisagree.teledrive.core.telegram.DriveMembersClient
import com.drdisagree.teledrive.core.telegram.TdlibDatabaseKeyProvider
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramPacer
import com.drdisagree.teledrive.core.transfer.BackupIssueNotifier
import com.drdisagree.teledrive.core.transfer.BackupResumeScheduler
import com.drdisagree.teledrive.core.transfer.BackupSessionTracker
import com.drdisagree.teledrive.core.transfer.CountingBackupSessionTracker
import com.drdisagree.teledrive.core.transfer.DamagedUploadNotifier
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.transfer.TransferErrorMessages
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.core.transfer.transferEngineModule
import com.drdisagree.teledrive.core.update.AppUpdater
import com.drdisagree.teledrive.core.update.ReleaseAssetDownloader
import com.drdisagree.teledrive.core.update.ReleaseAssetSelector
import com.drdisagree.teledrive.core.update.UpdateChecker
import com.drdisagree.teledrive.core.update.UpdateInstaller
import com.drdisagree.teledrive.core.update.UpdateNotices
import com.drdisagree.teledrive.data.local.database.MIGRATION_10_11
import com.drdisagree.teledrive.data.local.database.MIGRATION_11_12
import com.drdisagree.teledrive.data.local.database.MIGRATION_12_13
import com.drdisagree.teledrive.data.local.database.MIGRATION_13_14
import com.drdisagree.teledrive.data.local.database.MIGRATION_14_15
import com.drdisagree.teledrive.data.local.database.MIGRATION_15_16
import com.drdisagree.teledrive.data.local.database.MIGRATION_16_17
import com.drdisagree.teledrive.data.local.database.MIGRATION_17_18
import com.drdisagree.teledrive.data.local.database.MIGRATION_18_19
import com.drdisagree.teledrive.data.local.database.MIGRATION_19_20
import com.drdisagree.teledrive.data.local.database.MIGRATION_20_21
import com.drdisagree.teledrive.data.local.database.MIGRATION_21_22
import com.drdisagree.teledrive.data.local.database.MIGRATION_22_23
import com.drdisagree.teledrive.data.local.database.MIGRATION_23_24
import com.drdisagree.teledrive.data.local.database.MIGRATION_24_25
import com.drdisagree.teledrive.data.local.database.MIGRATION_25_26
import com.drdisagree.teledrive.data.local.database.MIGRATION_26_27
import com.drdisagree.teledrive.data.local.database.MIGRATION_27_28
import com.drdisagree.teledrive.data.local.database.MIGRATION_28_29
import com.drdisagree.teledrive.data.local.database.MIGRATION_1_2
import com.drdisagree.teledrive.data.local.database.MIGRATION_29_30
import com.drdisagree.teledrive.data.local.database.MIGRATION_30_31
import com.drdisagree.teledrive.data.local.database.MIGRATION_31_32
import com.drdisagree.teledrive.data.local.database.MIGRATION_32_33
import com.drdisagree.teledrive.data.local.database.MIGRATION_33_34
import com.drdisagree.teledrive.data.local.database.MIGRATION_2_3
import com.drdisagree.teledrive.data.local.database.MIGRATION_3_4
import com.drdisagree.teledrive.data.local.database.MIGRATION_4_5
import com.drdisagree.teledrive.data.local.database.MIGRATION_5_6
import com.drdisagree.teledrive.data.local.database.MIGRATION_6_7
import com.drdisagree.teledrive.data.local.database.MIGRATION_7_8
import com.drdisagree.teledrive.data.local.database.MIGRATION_8_9
import com.drdisagree.teledrive.data.local.database.MIGRATION_9_10
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import com.drdisagree.teledrive.data.local.database.daosModule
import com.drdisagree.teledrive.data.repository.LocalDataWiper
import com.drdisagree.teledrive.data.repository.repositoryModule
import com.drdisagree.teledrive.desktop.BuildInfo
import com.drdisagree.teledrive.desktop.DesktopPlatformCapabilities
import com.drdisagree.teledrive.desktop.power.DesktopPowerSaveMonitor
import com.drdisagree.teledrive.desktop.crypto.DpapiCredentialCipher
import com.drdisagree.teledrive.desktop.crypto.LocalKeyCredentialCipher
import com.drdisagree.teledrive.desktop.data.DesktopLocalDataWiper
import com.drdisagree.teledrive.desktop.files.DesktopDownloadWriter
import com.drdisagree.teledrive.desktop.files.DesktopFileImporter
import com.drdisagree.teledrive.desktop.files.DesktopLocalCopyDeleter
import com.drdisagree.teledrive.desktop.files.DesktopPendingShare
import com.drdisagree.teledrive.desktop.files.DesktopSpaceCleanupScheduler
import com.drdisagree.teledrive.desktop.files.DesktopStandardFolderPaths
import com.drdisagree.teledrive.desktop.files.DesktopStoragePaths
import com.drdisagree.teledrive.desktop.media.DesktopChannelPhotoPreparer
import com.drdisagree.teledrive.desktop.media.DesktopMediaMetadataExtractor
import com.drdisagree.teledrive.desktop.media.DesktopThumbnailStore
import com.drdisagree.teledrive.desktop.media.ExternalMediaPlayer
import com.drdisagree.teledrive.desktop.media.MediaStreamServer
import com.drdisagree.teledrive.desktop.media.NoopThumbnailMemoryCache
import com.drdisagree.teledrive.desktop.network.DesktopNetworkMonitor
import com.drdisagree.teledrive.desktop.permissions.DesktopPermissionChecker
import com.drdisagree.teledrive.desktop.power.DesktopPowerMonitor
import com.drdisagree.teledrive.desktop.publish.DesktopPublishScheduler
import com.drdisagree.teledrive.desktop.startup.DesktopAutoStart
import com.drdisagree.teledrive.desktop.transfer.DesktopBackupIssueNotifier
import com.drdisagree.teledrive.desktop.transfer.DesktopBackupResumeScheduler
import com.drdisagree.teledrive.desktop.transfer.DesktopDamagedUploadNotifier
import com.drdisagree.teledrive.desktop.transfer.DesktopFolderWatcher
import com.drdisagree.teledrive.desktop.transfer.DesktopMaintenanceScheduler
import com.drdisagree.teledrive.desktop.transfer.DesktopTransferErrorMessages
import com.drdisagree.teledrive.desktop.transfer.DesktopTransferScheduler
import com.drdisagree.teledrive.desktop.tray.DesktopBackgroundPolicy
import com.drdisagree.teledrive.desktop.update.DesktopInstallDetector
import com.drdisagree.teledrive.desktop.update.DesktopUpdateInstaller
import com.drdisagree.teledrive.desktop.update.UpdateQuitSignal
import com.drdisagree.teledrive.domain.usecase.useCaseModule
import com.drdisagree.teledrive.presentation.di.sharedUiModule
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PowerSaveMonitor
import com.drdisagree.teledrive.presentation.platform.StandardFolderPaths
import java.io.File
import kotlinx.coroutines.Dispatchers
import okio.Path.Companion.toOkioPath
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val desktopModule = module {
    includes(
        daosModule,
        repositoryModule,
        useCaseModule,
        sharedFilesModule,
        debugLogModule,
        transferEngineModule,
        sharedUiModule
    )

    singleOf(::DesktopStoragePaths) bind AppStoragePaths::class

    single<CredentialCipher> {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (os.contains("win")) DpapiCredentialCipher() else LocalKeyCredentialCipher(get())
    }

    singleOf(::FileWrappedKeyRepository) bind WrappedKeyRepository::class
    singleOf(::TdlibDatabaseKeyProviderImpl) bind TdlibDatabaseKeyProvider::class
    singleOf(::DefaultDispatcherProvider) bind DispatcherProvider::class
    singleOf(::StreamCrypto)
    singleOf(::SecureFileDeleter)
    singleOf(::PassphraseKdf)
    singleOf(::KeyBackupCodec)
    singleOf(::TelegramPacer)
    singleOf(::ProxyProbe)
    singleOf(::AppLockManager)
    single { UpdateChecker(BuildInfo.VERSION) }
    singleOf(::UpdateNotices)
    singleOf(::UpdateQuitSignal)
    singleOf(::ReleaseAssetSelector)
    single { ReleaseAssetDownloader(get()) }
    single { DesktopInstallDetector() }
    singleOf(::DesktopUpdateInstaller) bind UpdateInstaller::class
    singleOf(::AppUpdater)
    singleOf(::DesktopPermissionChecker) bind PermissionChecker::class
    singleOf(::DesktopStandardFolderPaths) bind StandardFolderPaths::class
    singleOf(::DesktopPlatformCapabilities) bind PlatformCapabilities::class
    singleOf(::DesktopPowerSaveMonitor) bind PowerSaveMonitor::class
    singleOf(::PublishOutboxDrainer)
    singleOf(::DesktopNetworkMonitor) bind NetworkMonitor::class
    singleOf(::DesktopPowerMonitor) bind PowerMonitor::class
    singleOf(::DesktopTransferErrorMessages) bind TransferErrorMessages::class
    singleOf(::DesktopBackupIssueNotifier) bind BackupIssueNotifier::class
    singleOf(::DesktopDamagedUploadNotifier) bind DamagedUploadNotifier::class
    singleOf(::DesktopDownloadWriter) bind DownloadWriter::class
    single { MediaStreamServer() }
    singleOf(::ExternalMediaPlayer)
    singleOf(::DesktopFileImporter) bind FileImporter::class
    singleOf(::DesktopPendingShare) bind PendingShare::class
    singleOf(::DesktopLocalCopyDeleter) bind LocalCopyDeleter::class
    singleOf(::DesktopSpaceCleanupScheduler) bind SpaceCleanupScheduler::class
    singleOf(::DesktopMediaMetadataExtractor) bind MediaMetadataExtractor::class
    singleOf(::DesktopThumbnailStore) bind ThumbnailStore::class
    singleOf(::DesktopChannelPhotoPreparer) bind ChannelPhotoPreparer::class
    singleOf(::NoopThumbnailMemoryCache) bind ThumbnailMemoryCache::class
    singleOf(::CountingBackupSessionTracker) bind BackupSessionTracker::class
    singleOf(::DesktopTransferScheduler) bind TransferScheduler::class
    singleOf(::DesktopBackupResumeScheduler) bind BackupResumeScheduler::class
    singleOf(::DesktopMaintenanceScheduler) bind MaintenanceScheduler::class
    singleOf(::DesktopFolderWatcher)
    singleOf(::DesktopAutoStart)
    singleOf(::DesktopBackgroundPolicy)
    singleOf(::DesktopLocalDataWiper) bind LocalDataWiper::class
    singleOf(::DesktopPublishScheduler) bind PublishScheduler::class

    single {
        DesktopTelegramClient(get(), get(), get(), BuildInfo.VERSION)
    } bind TelegramClient::class
    singleOf(::DesktopDriveMembersClient) bind DriveMembersClient::class

    single<DataStore<Preferences>> {
        val storagePaths = get<AppStoragePaths>()
        PreferenceDataStoreFactory.createWithPath {
            File(File(storagePaths.filesDir, "datastore"), "settings.preferences_pb")
                .apply { parentFile?.mkdirs() }
                .toOkioPath()
        }
    }

    single<TeleDriveDatabase> {
        val storagePaths = get<AppStoragePaths>()
        Room.databaseBuilder<TeleDriveDatabase>(
            name = File(storagePaths.filesDir, "teledrive.db").absolutePath
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
                MIGRATION_17_18,
                MIGRATION_18_19,
                MIGRATION_19_20,
                MIGRATION_20_21,
                MIGRATION_21_22,
                MIGRATION_22_23,
                MIGRATION_23_24,
                MIGRATION_24_25,
                MIGRATION_25_26,
                MIGRATION_26_27,
                MIGRATION_27_28,
                MIGRATION_28_29,
                MIGRATION_29_30,
                MIGRATION_30_31,
                MIGRATION_31_32,
                MIGRATION_32_33,
                MIGRATION_33_34
            )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}
