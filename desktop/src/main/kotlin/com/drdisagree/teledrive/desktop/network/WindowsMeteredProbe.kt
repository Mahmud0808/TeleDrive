package com.drdisagree.teledrive.desktop.network

import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.COM.COMUtils
import com.sun.jna.platform.win32.Guid
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.WTypes
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference

class WindowsMeteredProbe : MeteredProbe {

    override fun isMetered(): Boolean? {
        val initialized = COMUtils.SUCCEEDED(
            Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_MULTITHREADED)
        )

        try {
            val manager = PointerByReference()
            val created = Ole32.INSTANCE.CoCreateInstance(
                Guid.CLSID(CLSID_NETWORK_LIST_MANAGER),
                null,
                WTypes.CLSCTX_ALL,
                Guid.IID(IID_NETWORK_COST_MANAGER),
                manager
            )
            if (COMUtils.FAILED(created)) return null

            val instance = manager.value
            try {
                val cost = IntByReference()
                val result = method(instance, GET_COST).invokeInt(arrayOf(instance, cost, null))
                if (result < 0) return null
                return cost.value and METERED_COSTS != 0
            } finally {
                method(instance, RELEASE).invokeInt(arrayOf(instance))
            }
        } finally {
            if (initialized) Ole32.INSTANCE.CoUninitialize()
        }
    }

    private fun method(instance: Pointer, index: Int): Function {
        val table = instance.getPointer(0)
        return Function.getFunction(
            table.getPointer(index.toLong() * Native.POINTER_SIZE),
            Function.ALT_CONVENTION
        )
    }

    private companion object {
        const val CLSID_NETWORK_LIST_MANAGER = "{DCB00C01-570F-4A9B-8D69-199FDBA5723B}"
        const val IID_NETWORK_COST_MANAGER = "{DCB00008-570F-4A9B-8D69-199FDBA5723B}"
        const val RELEASE = 2
        const val GET_COST = 3
        const val COST_FIXED = 0x2
        const val COST_VARIABLE = 0x4
        const val COST_OVER_DATA_LIMIT = 0x10000
        const val METERED_COSTS = COST_FIXED or COST_VARIABLE or COST_OVER_DATA_LIMIT
    }
}
