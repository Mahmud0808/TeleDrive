package com.drdisagree.teledrive.presentation.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

internal fun highlightMatch(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)

    val needle = query.trim()
    val start = if (needle.isEmpty()) -1 else text.indexOf(needle, ignoreCase = true)
    if (start >= 0) {
        addStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold), start, start + needle.length)
    }
}
