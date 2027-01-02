package com.drdisagree.teledrive.core.update

data class UpdateSession(
    val release: AppRelease,
    val target: SelectedAsset?,
    val state: UpdateState,
    val dialogVisible: Boolean,
    val activeTransferCount: Int = 0,
    val quitsOnInstall: Boolean = false,
    val installTarget: InstallTarget = InstallTarget.Unsupported
)
