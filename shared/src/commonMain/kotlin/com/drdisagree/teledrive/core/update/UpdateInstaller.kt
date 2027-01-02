package com.drdisagree.teledrive.core.update

interface UpdateInstaller {

    val quitsOnInstall: Boolean

    fun detectTarget(): InstallTarget

    fun install(filePath: String, target: InstallTarget): Result<Unit>
}
