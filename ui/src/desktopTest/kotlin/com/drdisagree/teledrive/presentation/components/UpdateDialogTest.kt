package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.drdisagree.teledrive.core.update.AppRelease
import com.drdisagree.teledrive.core.update.ReleaseAsset
import com.drdisagree.teledrive.core.update.SelectedAsset
import com.drdisagree.teledrive.core.update.UpdateFailure
import com.drdisagree.teledrive.core.update.UpdateSession
import com.drdisagree.teledrive.core.update.UpdateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UpdateDialogTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `shows states wires actions and keeps releases link visible`() {
        val release = AppRelease(
            version = "1.8.2",
            notes = "Bug fixes",
            pageUrl = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2"
        )
        val selected = SelectedAsset(
            asset = ReleaseAsset(
                name = "TeleDrive-1.8.2.msi",
                downloadUrl = "https://github.com/Mahmud0808/TeleDrive/releases/download/v1.8.2/TeleDrive-1.8.2.msi",
                sizeBytes = 2048L,
                sha256 = "a".repeat(64)
            ),
            localFileName = "teledrive-update-1.8.2.msi"
        )
        val session = mutableStateOf(
            UpdateSession(release, selected, UpdateState.Available, dialogVisible = true)
        )
        val events = mutableListOf<String>()

        rule.setContent {
            UpdateDialog(
                session = session.value,
                currentVersion = "1.8.1",
                onOpenUrl = { events += "open:$it" },
                onDownload = { events += "download" },
                onCancel = { events += "cancel" },
                onRetry = { events += "retry" },
                onInstall = { events += "install" },
                onDismiss = { events += "dismiss" }
            )
        }

        rule.onNodeWithText("Releases page").assertExists().performClick()
        rule.onNodeWithText("Download").performClick()

        session.value = session.value.copy(state = UpdateState.Downloading(HALF_BYTES, FULL_BYTES))
        rule.onNodeWithText("Releases page").assertExists()
        rule.onNodeWithText("Install").assertIsNotEnabled()
        rule.onNodeWithText("Later").performClick()
        rule.onNodeWithText("Cancel").performClick()

        session.value = session.value.copy(
            state = UpdateState.Ready("/tmp/update.msi"),
            activeTransferCount = 1,
            quitsOnInstall = true
        )
        rule.onNodeWithText("Active transfers will pause and continue next time you open the app.")
            .assertExists()
        rule.onNodeWithText("TeleDrive will close to install this update.").assertExists()
        rule.onNodeWithText("Install").performClick()

        session.value = session.value.copy(state = UpdateState.Failed(UpdateFailure.VerificationFailed))
        rule.onNodeWithText("Retry").performClick()

        assertTrue(events.contains("open:${release.pageUrl}"))
        assertEquals(listOf("open:${release.pageUrl}", "download", "dismiss", "cancel", "install", "retry"), events)
    }

    @Test
    fun `missing target opens releases page directly`() {
        val release = AppRelease(
            version = "1.8.2",
            notes = "Bug fixes",
            pageUrl = "https://github.com/Mahmud0808/TeleDrive/releases/tag/v1.8.2"
        )
        val events = mutableListOf<String>()
        rule.setContent {
            UpdateDialog(
                session = UpdateSession(release, target = null, state = UpdateState.Available, dialogVisible = true),
                currentVersion = "1.8.1",
                onOpenUrl = { events += "open:$it" },
                onDownload = { events += "download" },
                onCancel = { events += "cancel" },
                onRetry = { events += "retry" },
                onInstall = { events += "install" },
                onDismiss = { events += "dismiss" }
            )
        }

        rule.onNodeWithText("Releases page").assertDoesNotExist()
        rule.onNodeWithText("Download").performClick()
        assertEquals(listOf("dismiss", "open:${release.pageUrl}"), events)
    }

    private companion object {
        const val HALF_BYTES = 1024L
        const val FULL_BYTES = 2048L
    }
}
