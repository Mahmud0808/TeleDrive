package com.drdisagree.teledrive.core.transfer

import java.io.File

internal fun isInDeletedFolder(source: File, mainStorage: File?): Boolean {
    val folder = source.parentFile?.takeUnless { it.exists() } ?: return false
    val onMainStorage = mainStorage != null && source.startsWith(mainStorage)

    return onMainStorage || isOnConnectedDrive(folder)
}

private fun isOnConnectedDrive(folder: File): Boolean {
    val root = folder.toPath().root?.toFile() ?: return false
    val remaining = generateSequence(folder) { it.parentFile }.firstOrNull { it.exists() }

    return root.path != "/" && remaining != null && remaining != root
}
