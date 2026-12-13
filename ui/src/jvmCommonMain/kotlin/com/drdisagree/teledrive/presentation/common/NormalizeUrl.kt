package com.drdisagree.teledrive.presentation.common

import com.drdisagree.teledrive.core.files.Urls

fun normalizeUrl(url: String): String = Urls.normalize(url)
