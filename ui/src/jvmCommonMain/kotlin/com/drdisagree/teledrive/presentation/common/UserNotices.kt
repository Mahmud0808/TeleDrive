package com.drdisagree.teledrive.presentation.common

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class UserNotices {

    private val _messages = Channel<UiText>(CAPACITY, BufferOverflow.DROP_OLDEST)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    fun post(message: UiText) {
        _messages.trySend(message)
    }

    private companion object {
        const val CAPACITY = 4
    }
}
