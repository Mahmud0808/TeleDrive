package com.drdisagree.teledrive.presentation.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchIconTest {

    private val settingsDir = listOf(
        File("src/jvmCommonMain/kotlin/com/drdisagree/teledrive/presentation/settings"),
        File("ui/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/presentation/settings")
    ).first { it.isDirectory }

    private val rowPattern = Regex("""Settings(?:Click|Switch|Slider)Row\(""")
    private val iconPattern = Regex("""\bicon\s*=\s*([^\n]*)""")
    private val titlePattern = Regex("""\btitle\s*=\s*([\s\S]*?),\n""")
    private val stringPattern = Regex("""Res\.string\.(\w+)""")
    private val localPattern = Regex("""val\s+(\w+)\s*=\s*stringResource\(\s*Res\.string\.(\w+)\s*\)""")

    @Test
    fun `search shows the same icon as the setting`() {
        val rowIcons = iconsInSections()
        val checked = SettingsSearchEntry.entries.filter { it.titleRes.key in rowIcons }
        val wrong = checked.filterNot { entry ->
            rowIcons.getValue(entry.titleRes.key).any { "Icons.${entry.icon.name}" in it }
        }

        assertEquals(emptyList<SettingsSearchEntry>(), wrong)
        assertTrue("Only ${checked.size} settings were checked", checked.size >= MIN_CHECKED)
    }

    private fun iconsInSections(): Map<String, List<String>> {
        val sources = settingsDir.walk().filter { it.name.endsWith("Section.kt") }.map { it.readText() }

        return sources.flatMap { source ->
            val locals = localPattern.findAll(source).associate { it.groupValues[1] to it.groupValues[2] }
            rowPattern.findAll(source).flatMap { row ->
                val arguments = source.substring(row.range.last, source.length).take(ROW_LENGTH)
                val icon = iconPattern.find(arguments)?.groupValues?.get(1).orEmpty()
                val title = titlePattern.find(arguments)?.groupValues?.get(1).orEmpty()
                val keys = stringPattern.findAll(title).map { it.groupValues[1] }.toList()

                keys.ifEmpty { listOfNotNull(locals[title.trim()]) }.map { it to icon }
            }
        }.groupBy({ it.first }, { it.second })
    }

    private companion object {
        const val ROW_LENGTH = 500
        const val MIN_CHECKED = 60
    }
}
