package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.core.files.CacheTrimmer
import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.media.MediaSourceFactory
import com.drdisagree.teledrive.core.media.StreamedFiles
import com.drdisagree.teledrive.core.media.StreamedFrameSource
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val transferEngineModule = module {
    singleOf(::PreviewUploader)
    singleOf(::PartUploader)
    singleOf(::PartDownloader)
    single { UploadVerifier(get(), get(), get()) }
    singleOf(::DamagedUploads)
    singleOf(::LocalStreamServer)
    single { StreamedFiles(get(), get(), get(), get()) }
    singleOf(::CacheTrimmer)
    singleOf(::MediaSourceFactory)
    singleOf(::StreamedFrameSource)
    singleOf(::MissingSourceCleaner)
    singleOf(::UploadedCopy)
    single {
        TransferExecutor(
            messages = get(),
            storagePaths = get(),
            telegramClient = get(),
            transferDao = get(),
            fileDao = get(),
            backupDao = get(),
            manifestCodec = get(),
            folderPathResolver = get(),
            thumbnailStore = get(),
            streamCrypto = get(),
            driveKeys = get(),
            downloadWriter = get(),
            fileImporter = get(),
            settingsRepository = get(),
            filePartDao = get(),
            partUploader = get(),
            partDownloader = get(),
            previewUploader = get(),
            localCopyDeleter = get(),
            uploadVerifier = get(),
            publishScheduler = get(),
            pacer = get(),
            uploadedCopy = get()
        )
    }
    singleOf(::RateLimitWaits)
    singleOf(::TransferQueueDrainer)
}
