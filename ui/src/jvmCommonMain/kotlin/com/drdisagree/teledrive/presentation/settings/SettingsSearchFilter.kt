package com.drdisagree.teledrive.presentation.settings

import org.jetbrains.compose.resources.StringResource

internal fun filterSettings(
    query: String,
    context: SettingsSearchContext,
    resolveString: (StringResource) -> String
): SettingsSearchMatches {
    val needle = query.trim()
    if (needle.isEmpty()) return SettingsSearchMatches(emptyList(), emptyList())

    val hidden = hiddenSettingsSections(context.capabilities, context.canEdit)
    val sections = SettingsSectionType.entries.filter { section ->
        section !in hidden && resolveString(section.titleRes).contains(needle, ignoreCase = true)
    }
    val entries = SettingsSearchEntry.entries.filter { entry ->
        entry.section !in hidden &&
            entry.visible(context) &&
            (
                resolveString(entry.titleRes).contains(needle, ignoreCase = true) ||
                    entry.summaryRes?.let { resolveString(it).contains(needle, ignoreCase = true) } == true
                )
    }

    return SettingsSearchMatches(sections, entries)
}
