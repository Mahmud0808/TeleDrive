package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.core.files.Urls

fun urlsIn(text: String): List<String> = Urls.all(text)
