package com.drdisagree.teledrive.presentation.settings

data class SettingsSearchMatches(
    val sections: List<SettingsSectionType>,
    val entries: List<SettingsSearchEntry>
) {
    val isEmpty: Boolean get() = sections.isEmpty() && entries.isEmpty()
}
