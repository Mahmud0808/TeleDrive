package com.drdisagree.teledrive.core.update

import com.drdisagree.teledrive.BuildConfig
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val updateModule = module {
    single { UpdateChecker(BuildConfig.VERSION_NAME) }
    singleOf(::UpdateNotices)
    singleOf(::ReleaseAssetSelector)
    single { ReleaseAssetDownloader(get()) }
    singleOf(::AndroidUpdateInstaller) bind UpdateInstaller::class
    singleOf(::AppUpdater)
    workerOf(::UpdateCheckWorker)
}
