package com.drdisagree.teledrive.presentation.settings

import com.drdisagree.teledrive.core.permissions.AppPermission
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchIndexDriftTest {

    private val sectionFiles = mapOf(
        SettingsSectionType.ACCOUNT to "sections/AccountSection.kt",
        SettingsSectionType.BACKUP to "sections/BackupSection.kt",
        SettingsSectionType.STORAGE to "sections/StorageSection.kt",
        SettingsSectionType.APPEARANCE to "sections/AppearanceSection.kt",
        SettingsSectionType.PLAYBACK to "sections/PlaybackSection.kt",
        SettingsSectionType.NOTIFICATIONS to "sections/NotificationsSection.kt",
        SettingsSectionType.SECURITY to "sections/SecuritySection.kt",
        SettingsSectionType.PERMISSIONS to "PermissionsSection.kt",
        SettingsSectionType.ADVANCED to "sections/AdvancedSection.kt",
        SettingsSectionType.ABOUT to "AboutSection.kt"
    )

    private val settingsDir = listOf(
        File("src/jvmCommonMain/kotlin/com/drdisagree/teledrive/presentation/settings"),
        File("ui/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/presentation/settings")
    ).first { it.isDirectory }

    private val eventPattern = Regex(
        """Settings(?:Click|Switch|Slider)Row\(""" +
            """|SettingsGroup\(\s*(?:\{\s*|(?:title\s*=\s*)?stringResource\(\s*Res\.string\.([a-zA-Z0-9_]+)\s*\))""" +
            """|SettingsSectionTitle\(\s*(?:title\s*=\s*)?stringResource\(\s*Res\.string\.([a-zA-Z0-9_]+)\s*\)"""
    )
    private val titleArgPattern = Regex("""\btitle\s*=\s*""")
    private val resStringPattern = Regex("""Res\.string\.([a-zA-Z0-9_]+)""")
    private val localTitlePattern = Regex(
        """val\s+([a-zA-Z0-9_]+)\s*=\s*stringResource\(\s*Res\.string\.([a-zA-Z0-9_]+)\s*\)"""
    )
    private val identPattern = Regex("""\b([a-zA-Z_][a-zA-Z0-9_]*)\b""")
    private val ignoredGroupTitles = setOf(
        "settings_group_schedule",
        "settings_group_rules",
        "settings_group_files",
        "settings_group_space",
        "settings_group_display",
        "settings_group_layout",
        "settings_group_content",
        "settings_group_privacy",
        "settings_group_encryption",
        "settings_group_network",
        "settings_group_transfers",
        "settings_group_debugging",
        "about_section_updates",
        "about_section_project"
    )

    @Test
    fun `every setting title and group in section sources matches SettingsSearchEntry`() {
        val indexedBySection = SettingsSearchEntry.entries.groupBy { it.section }
        val errors = mutableListOf<String>()

        sectionFiles.forEach { (section, relativePath) ->
            val discovered = discoverTitlesAndGroups(section, File(settingsDir, relativePath).readText())
            val indexed = indexedBySection[section].orEmpty().associate { it.titleRes.key to it.groupRes?.key }
            val missing = discovered.keys - indexed.keys
            val extra = indexed.keys - discovered.keys
            if (missing.isNotEmpty()) errors += "$section missing from SettingsSearchEntry: $missing"
            if (extra.isNotEmpty()) errors += "$section has entries not found in source: $extra"
            discovered.forEach { (title, expectedGroup) ->
                if (title in indexed && indexed[title] != expectedGroup) {
                    errors += "$section/$title group mismatch: expected $expectedGroup, got ${indexed[title]}"
                }
            }
        }

        assertTrue(errors.joinToString("\n"), errors.isEmpty())
    }

    @Test
    fun `no title repeats within the same section`() {
        SettingsSearchEntry.entries.groupBy { it.section }.forEach { (section, entries) ->
            val keys = entries.map { it.titleRes.key }
            assertEquals("Duplicate titles in $section", keys.distinct(), keys)
        }
    }

    private fun discoverTitlesAndGroups(section: SettingsSectionType, source: String): Map<String, String?> {
        val locals = localTitlePattern.findAll(source)
            .associate { it.groupValues[1] to it.groupValues[2] }
        val discovered = mutableMapOf<String, String?>()
        var currentGroup: String? = null

        eventPattern.findAll(source).forEach { match ->
            val value = match.value
            when {
                value.startsWith("SettingsGroup") -> {
                    val groupKey = match.groupValues[1].takeIf { it.isNotEmpty() }
                    currentGroup = groupKey
                    if (groupKey != null && groupKey !in ignoredGroupTitles) discovered[groupKey] = null
                }

                value.startsWith("SettingsSectionTitle") -> {
                    val groupKey = match.groupValues[2]
                    currentGroup = groupKey
                    if (groupKey !in ignoredGroupTitles) discovered[groupKey] = null
                }

                else -> {
                    val expr = extractTitleExpression(balancedArgs(source, match.range.last)) ?: return@forEach
                    val keys = resStringPattern.findAll(expr).map { it.groupValues[1] }.toList()
                        .ifEmpty { identPattern.findAll(expr).mapNotNull { locals[it.groupValues[1]] }.toList() }
                    keys.forEach { discovered[it] = currentGroup }
                }
            }
        }

        if (section == SettingsSectionType.PERMISSIONS) {
            AppPermission.entries.forEach { discovered[it.titleRes.key] = null }
        }
        if (section == SettingsSectionType.NOTIFICATIONS) {
            discovered[AppPermission.NOTIFICATIONS.titleRes.key] = null
        }
        return discovered
    }

    private fun balancedArgs(source: String, openParenIndex: Int): String {
        var depth = 0
        for (i in openParenIndex until source.length) {
            when (source[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return source.substring(openParenIndex + 1, i)
                }
            }
        }
        return ""
    }

    private fun extractTitleExpression(args: String): String? {
        val start = titleArgPattern.find(args)?.range?.last?.plus(1) ?: return null
        var depth = 0
        var brace = 0
        var end = args.length
        for (i in start until args.length) {
            when (args[i]) {
                '(' -> depth++
                ')' -> depth--
                '{' -> brace++
                '}' -> brace--
                ',' -> if (depth == 0 && brace == 0) {
                    end = i
                    break
                }
            }
        }
        return args.substring(start, end)
    }
}
