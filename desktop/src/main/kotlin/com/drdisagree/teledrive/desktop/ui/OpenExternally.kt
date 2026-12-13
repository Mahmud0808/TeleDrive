package com.drdisagree.teledrive.desktop.ui

import java.awt.Desktop
import java.io.File

internal fun openExternally(path: String): Boolean = runCatching {
    val target = File(path)
    check(target.exists())
    Desktop.getDesktop().open(target)
}.isSuccess
