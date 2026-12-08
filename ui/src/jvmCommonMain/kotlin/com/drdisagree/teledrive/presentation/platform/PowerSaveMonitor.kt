package com.drdisagree.teledrive.presentation.platform

import kotlinx.coroutines.flow.Flow

interface PowerSaveMonitor {

    val powerSaving: Flow<Boolean>
}
