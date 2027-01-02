package com.drdisagree.teledrive.presentation.components

internal class MenuToggle(val on: Boolean, private val set: (Boolean) -> Unit) {

    fun flip() = set(!on)
}
