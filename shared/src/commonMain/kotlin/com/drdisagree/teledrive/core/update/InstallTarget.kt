package com.drdisagree.teledrive.core.update

sealed interface InstallTarget {
    data class Android(val abis: List<String>) : InstallTarget
    data object WindowsMsi : InstallTarget
    data object MacDmg : InstallTarget
    data object LinuxDeb : InstallTarget
    data object LinuxRpm : InstallTarget
    data class LinuxAppImage(val currentPath: String) : InstallTarget
    data object Unsupported : InstallTarget
}
