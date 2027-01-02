package com.drdisagree.teledrive.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.presentation.settings.components.SettingsSearchResultsContent
import com.drdisagree.teledrive.presentation.theme.TeleDriveTheme
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.app_no_results
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.files_search
import com.drdisagree.teledrive.resources.preview_pdf_close_search
import com.drdisagree.teledrive.resources.settings_backup_folders_title
import com.drdisagree.teledrive.resources.settings_group_display
import com.drdisagree.teledrive.resources.settings_language
import com.drdisagree.teledrive.resources.settings_pure_black
import com.drdisagree.teledrive.resources.settings_section_appearance_title
import com.drdisagree.teledrive.resources.settings_section_backup_title
import com.drdisagree.teledrive.resources.settings_section_notifications_title
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SettingsSearchUiTest {

    private companion object {
        const val MIN_ROW_TOP_PX = 79f
        const val MAX_ROW_BOTTOM_PX = 461f
        val desktopCapabilities = object : PlatformCapabilities {
            override val supportsAutoBackup = true
            override val supportsBackupConditions = false
            override val supportsNotificationSettings = false
            override val detectsMeteredNetworks = false
            override val supportsBackgroundPlayback = false
            override val supportsStartWithComputer = true
            override val requiresPermissions = false
            override val supportsPullToRefresh = false
            override val supportsAppLock = false
            override val supportsScreenCaptureBlocking = false
            override val supportsDynamicColor = false
            override val usesPointerSelection = true
            override val usesRemoteControl = false
        }
        val context = SettingsSearchContext(
            preferences = UserPreferences(),
            capabilities = desktopCapabilities,
            currentDrive = null,
            downloadLocationConfigurable = true,
            revealsDebugLog = true,
            hasLauncherIconOptions = true,
            liquidGlassSupported = true,
            requestablePermissions = emptySet(),
            notificationsGranted = true
        )
    }

    @Composable
    private fun Host(
        onBack: (() -> Unit)? = null,
        onOpenSection: (SettingsSectionType, String?) -> Unit = { _, _ -> },
        loading: Boolean = false
    ) {
        CompositionLocalProvider(LocalPlatformCapabilities provides desktopCapabilities) {
            TeleDriveTheme(darkTheme = false) {
                SettingsScreen(
                    onBack = onBack,
                    onOpenSection = onOpenSection,
                    searchContent = { query, padding, onSelectSection, onSelectEntry ->
                        SettingsSearchResultsContent(
                            query = query,
                            context = context,
                            loading = loading,
                            padding = padding,
                            onSelectSection = onSelectSection,
                            onSelectEntry = onSelectEntry
                        )
                    }
                )
            }
        }
    }

    @Test
    fun `search filters, passes targets, hides absent sections, and closes with X`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            var opened: Pair<SettingsSectionType, String?>? = null
            val searchLabel = runBlocking { getString(Res.string.files_search) }
            val closeLabel = runBlocking { getString(Res.string.preview_pdf_close_search) }
            val backLabel = runBlocking { getString(Res.string.common_back) }
            val noResultsLabel = runBlocking { getString(Res.string.app_no_results) }
            val pureBlackLabel = runBlocking { getString(Res.string.settings_pure_black) }
            val appearanceLabel = runBlocking { getString(Res.string.settings_section_appearance_title) }
            val notificationsLabel = runBlocking { getString(Res.string.settings_section_notifications_title) }

            setContent { Host(onOpenSection = { section, target -> opened = section to target }) }
            waitForIdle()
            onNodeWithText(appearanceLabel).assertIsDisplayed()
            onNodeWithText(notificationsLabel).assertDoesNotExist()

            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNodeWithContentDescription(backLabel).assertDoesNotExist()
            onNode(hasSetTextAction()).performTextInput("pure black")
            waitForIdle()
            onNodeWithText(pureBlackLabel).performClick()
            assertEquals(SettingsSectionType.APPEARANCE to SettingsSearchEntry.PURE_BLACK.name, opened)

            onNodeWithContentDescription(closeLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).assertDoesNotExist()
            onNodeWithText(appearanceLabel).assertIsDisplayed()

            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("notifications")
            waitForIdle()
            onNodeWithText(noResultsLabel).assertIsDisplayed()
        }

    @Test
    fun `grouped results show section and group while ungrouped and heading show only section`() =
        runDesktopComposeUiTest(width = 280, height = 840) {
            val searchLabel = runBlocking { getString(Res.string.files_search) }
            val closeLabel = runBlocking { getString(Res.string.preview_pdf_close_search) }
            val appearanceLabel = runBlocking { getString(Res.string.settings_section_appearance_title) }
            val displayLabel = runBlocking { getString(Res.string.settings_group_display) }
            val languageLabel = runBlocking { getString(Res.string.settings_language) }
            val backupFoldersLabel = runBlocking { getString(Res.string.settings_backup_folders_title) }
            val backupLabel = runBlocking { getString(Res.string.settings_section_backup_title) }

            setContent { Host() }
            onNodeWithContentDescription(searchLabel).performClick()
            onNode(hasSetTextAction()).performTextInput("pure black")
            waitForIdle()
            onNodeWithText(appearanceLabel).assertIsDisplayed()
            onNodeWithText(displayLabel).assertIsDisplayed()

            onNodeWithContentDescription(closeLabel).performClick()
            onNodeWithContentDescription(searchLabel).performClick()
            onNode(hasSetTextAction()).performTextInput("language")
            waitForIdle()
            onNodeWithText(languageLabel).assertIsDisplayed()
            onNodeWithText(appearanceLabel).assertIsDisplayed()
            onNodeWithText(displayLabel).assertDoesNotExist()

            onNodeWithContentDescription(closeLabel).performClick()
            onNodeWithContentDescription(searchLabel).performClick()
            onNode(hasSetTextAction()).performTextInput("backup folders")
            waitForIdle()
            onNodeWithText(backupFoldersLabel).assertIsDisplayed()
            onNodeWithText(backupLabel).assertIsDisplayed()
        }

    @Test
    fun `section result passes null target and blank spaces keep section list`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            var opened: Pair<SettingsSectionType, String?>? = null
            val searchLabel = runBlocking { getString(Res.string.files_search) }
            val appearanceLabel = runBlocking { getString(Res.string.settings_section_appearance_title) }
            val noResultsLabel = runBlocking { getString(Res.string.app_no_results) }

            setContent { Host(onOpenSection = { section, target -> opened = section to target }) }
            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("   ")
            waitForIdle()
            onNodeWithText(appearanceLabel).assertIsDisplayed()
            onNodeWithText(noResultsLabel).assertDoesNotExist()

            onNode(hasSetTextAction()).performTextInput("appearance")
            waitForIdle()
            onNodeWithText(appearanceLabel).performClick()
            assertEquals(SettingsSectionType.APPEARANCE, opened?.first)
            assertNull(opened?.second)
        }

    @Test
    fun `system back closes search before leaving settings`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            val back = DirectNavigationEventInput()
            val owner = object : NavigationEventDispatcherOwner {
                override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(back) }
            }
            var backCalls = 0
            val searchLabel = runBlocking { getString(Res.string.files_search) }

            setContent {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    AppBackHandler(enabled = true) { backCalls++ }
                    Host()
                }
            }
            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("pure")
            waitForIdle()

            runOnIdle { back.backCompleted() }
            waitForIdle()
            onNode(hasSetTextAction()).assertDoesNotExist()
            assertEquals(0, backCalls)

            runOnIdle { back.backCompleted() }
            waitForIdle()
            assertEquals(1, backCalls)
        }

    @Test
    fun `escape closes search even when focus is off the field`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            val searchLabel = runBlocking { getString(Res.string.files_search) }
            val pureBlackLabel = runBlocking { getString(Res.string.settings_pure_black) }

            setContent { Host() }
            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("pure black")
            waitForIdle()
            onNodeWithText(pureBlackLabel).requestFocus()
            waitForIdle()
            onNode(hasSetTextAction()).assertIsNotFocused()
            onNodeWithText(pureBlackLabel).performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNode(hasSetTextAction()).assertDoesNotExist()
        }

    @Test
    fun `returning from a result keeps query and does not focus field`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            var inSection by mutableStateOf(false)
            val searchLabel = runBlocking { getString(Res.string.files_search) }
            val pureBlackLabel = runBlocking { getString(Res.string.settings_pure_black) }

            setContent {
                val holder = rememberSaveableStateHolder()
                if (inSection) {
                    Spacer(Modifier.fillMaxSize())
                } else {
                    holder.SaveableStateProvider("settings") {
                        Host(onOpenSection = { _, _ -> inSection = true })
                    }
                }
            }
            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("pure black")
            waitForIdle()
            onNodeWithText(pureBlackLabel).performClick()
            waitForIdle()

            runOnIdle { inSection = false }
            waitForIdle()
            onNode(hasSetTextAction()).assertTextContains("pure black").assertIsNotFocused()
        }

    @Test
    fun `loading state does not flash no results`() =
        runDesktopComposeUiTest(width = 480, height = 840) {
            val noResultsLabel = runBlocking { getString(Res.string.app_no_results) }
            val searchLabel = runBlocking { getString(Res.string.files_search) }

            setContent { Host(loading = true) }
            onNodeWithContentDescription(searchLabel).performClick()
            waitForIdle()
            onNode(hasSetTextAction()).performTextInput("zzznope")
            waitForIdle()
            onNodeWithText(noResultsLabel).assertDoesNotExist()
        }

    @Test
    fun `search target scrolls matching row into view clear of bars once only`() =
        runDesktopComposeUiTest(width = 400, height = 500) {
            val targetTitle = "Target row"
            var tick by mutableIntStateOf(0)
            var scrollToTop: (() -> Unit)? = null

            setContent {
                val scrollState = rememberScrollState()
                val scope = rememberCoroutineScope()
                scrollToTop = { scope.launch { scrollState.scrollTo(0) } }
                val targetState = rememberSettingsSearchTargetState(targetTitle, 80.dp, 40.dp)
                TeleDriveTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalSettingsSearchTarget provides targetState) {
                        Column(Modifier.fillMaxSize().verticalScroll(scrollState).testTag("scroll")) {
                            Spacer(Modifier.height(1200.dp))
                            SettingsSwitchRow(targetTitle, tick % 2 == 0, {})
                            Spacer(Modifier.height(200.dp))
                        }
                    }
                }
            }

            waitForIdle()
            val bounds = onNodeWithText(targetTitle).fetchSemanticsNode().boundsInRoot
            assertTrue("Row top should clear top bar (was ${bounds.top})", bounds.top >= MIN_ROW_TOP_PX)
            assertTrue(
                "Row bottom should clear bottom inset (was ${bounds.bottom})",
                bounds.bottom <= MAX_ROW_BOTTOM_PX
            )
            runOnIdle { scrollToTop?.invoke() }
            waitForIdle()
            runOnIdle { tick++ }
            waitForIdle()
            onNodeWithText(targetTitle).assertIsNotDisplayed()
        }
}
