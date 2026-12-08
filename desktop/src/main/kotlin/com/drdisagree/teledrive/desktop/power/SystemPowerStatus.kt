package com.drdisagree.teledrive.desktop.power

import com.sun.jna.Structure

@Structure.FieldOrder(
    "acLineStatus",
    "batteryFlag",
    "batteryLifePercent",
    "systemStatusFlag",
    "batteryLifeTime",
    "batteryFullLifeTime"
)
internal class SystemPowerStatus : Structure() {
    @JvmField var acLineStatus: Byte = 0
    @JvmField var batteryFlag: Byte = 0
    @JvmField var batteryLifePercent: Byte = 0
    @JvmField var systemStatusFlag: Byte = 0
    @JvmField var batteryLifeTime: Int = 0
    @JvmField var batteryFullLifeTime: Int = 0
}
