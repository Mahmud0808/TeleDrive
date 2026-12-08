package com.drdisagree.teledrive.presentation.navigation

class TabSwitch {

    internal var forward: Boolean? = null
        private set

    fun begin(from: Int, to: Int) {
        forward = to > from
    }

    internal fun end() {
        forward = null
    }
}
