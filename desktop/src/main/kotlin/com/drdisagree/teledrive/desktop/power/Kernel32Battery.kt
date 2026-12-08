package com.drdisagree.teledrive.desktop.power

import com.sun.jna.Library
import com.sun.jna.Native

internal interface Kernel32Battery : Library {
    fun GetSystemPowerStatus(status: SystemPowerStatus): Boolean

    companion object {
        val INSTANCE: Kernel32Battery by lazy {
            Native.load("kernel32", Kernel32Battery::class.java)
        }
    }
}
