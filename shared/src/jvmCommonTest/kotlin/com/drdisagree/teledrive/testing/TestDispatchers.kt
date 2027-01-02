package com.drdisagree.teledrive.testing

import com.drdisagree.teledrive.core.dispatchers.DispatcherProvider
import kotlinx.coroutines.Dispatchers

internal object TestDispatchers : DispatcherProvider {
    override val main = Dispatchers.Unconfined
    override val io = Dispatchers.IO
    override val default = Dispatchers.Default
}
