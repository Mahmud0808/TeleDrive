package com.drdisagree.teledrive.core.transfer

fun interface DamagedUploadNotifier {
    suspend fun report(fileName: String, chatId: Long?)
}
