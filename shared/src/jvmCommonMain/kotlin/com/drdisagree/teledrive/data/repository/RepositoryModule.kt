package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.telegram.TelegramSession
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.domain.repository.BackupRepository
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.ExclusionRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.KeyBackupRepository
import com.drdisagree.teledrive.domain.repository.PlaybackPositionRepository
import com.drdisagree.teledrive.domain.repository.ProxyRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.SyncRepository
import com.drdisagree.teledrive.domain.repository.TelegramAuthRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.core.files.MergedFolders
import com.drdisagree.teledrive.domain.repository.DriveSharingRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::DriveKeys)
    singleOf(::ManifestCodec)
    singleOf(::ActiveChannel)
    singleOf(::ChannelOwnership)
    singleOf(::FolderOwnershipRepair)
    singleOf(::FileTypeRepair)
    singleOf(::FileManifestPublisher)
    singleOf(::FolderPathResolver)
    singleOf(::EmptyBackupFolders)
    singleOf(::MergedFolders)
    singleOf(::FolderMerger)
    singleOf(::IndexSnapshot)
    singleOf(::FolderStateSynchronizer)
    singleOf(::SettingsRepositoryImpl) bind SettingsRepository::class
    singleOf(::DriveEditGuard)
    singleOf(::FileRepositoryImpl)
    singleOf(::GuardedFileRepository) bind FileRepository::class
    singleOf(::TrashRepositoryImpl)
    singleOf(::GuardedTrashRepository) bind TrashRepository::class
    singleOf(::TransferRepositoryImpl)
    singleOf(::GuardedTransferRepository) bind TransferRepository::class
    singleOf(::BackupRepositoryImpl) bind BackupRepository::class
    singleOf(::ExclusionRepositoryImpl) bind ExclusionRepository::class
    singleOf(::TelegramAuthRepositoryImpl) bind TelegramAuthRepository::class
    singleOf(::TelegramSession)
    singleOf(::ProxyRepositoryImpl) bind ProxyRepository::class
    singleOf(::SyncRepositoryImpl) bind SyncRepository::class
    singleOf(::DriveDataCleaner)
    singleOf(::ChannelRepositoryImpl) bind ChannelRepository::class
    singleOf(::DriveSharingRepositoryImpl) bind DriveSharingRepository::class
    singleOf(::CacheRepositoryImpl) bind CacheRepository::class
    singleOf(::KeyBackupFinder)
    singleOf(::KeyBackupRepositoryImpl) bind KeyBackupRepository::class
    singleOf(::PlaybackPositionRepositoryImpl) bind PlaybackPositionRepository::class
}
