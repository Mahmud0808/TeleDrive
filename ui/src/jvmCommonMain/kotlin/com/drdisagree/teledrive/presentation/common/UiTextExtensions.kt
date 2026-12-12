package com.drdisagree.teledrive.presentation.common

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun UiText.resolve(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Resource -> stringResource(resource, *args)
    is UiText.PluralResource -> pluralStringResource(resource, quantity, *args)
}

suspend fun UiText.load(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Resource -> getString(resource, *args)
    is UiText.PluralResource -> getPluralString(resource, quantity, *args)
}
