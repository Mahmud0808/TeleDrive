package com.drdisagree.teledrive.core.update

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class UpdateNotices {

    private val _found = MutableSharedFlow<AppRelease>(extraBufferCapacity = 1)
    val found: SharedFlow<AppRelease> = _found.asSharedFlow()

    fun post(release: AppRelease) {
        _found.tryEmit(release)
    }
}
