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
    singleOf(::TransferExecutor)
    singleOf(::RateLimitWaits)
    singleOf(::TransferQueueDrainer)
}
