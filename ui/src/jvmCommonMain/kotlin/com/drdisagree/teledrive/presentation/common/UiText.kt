package com.drdisagree.teledrive.presentation.common

import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

/** Resolved by the screen, so it follows the current locale and view models stay platform-free. */
sealed interface UiText {

    data class Plain(val value: String) : UiText

    class Resource(val resource: StringResource, vararg val args: Any) : UiText

    class PluralResource(
        val resource: PluralStringResource,
        val quantity: Int,
        vararg val args: Any
    ) : UiText
}
