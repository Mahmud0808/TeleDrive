package com.drdisagree.teledrive.core.update

fun interface UpdateHttpClient {
    fun get(url: String): UpdateHttpResponse
}
