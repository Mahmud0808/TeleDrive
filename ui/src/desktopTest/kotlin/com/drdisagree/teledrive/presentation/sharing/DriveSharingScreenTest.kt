package com.drdisagree.teledrive.presentation.sharing

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.DriveMember
import com.drdisagree.teledrive.domain.model.InviteOutcome
import com.drdisagree.teledrive.domain.repository.ChannelRepository
import com.drdisagree.teledrive.domain.repository.DriveSharingRepository
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_can_edit
import com.drdisagree.teledrive.resources.channels_view_only
import com.drdisagree.teledrive.resources.common_add
import com.drdisagree.teledrive.resources.common_retry
import com.drdisagree.teledrive.resources.sharing_allow_editing
import com.drdisagree.teledrive.resources.sharing_nobody
import com.drdisagree.teledrive.resources.sharing_not_allowed
import com.drdisagree.teledrive.resources.sharing_remove_access
import com.drdisagree.teledrive.testing.FakeCapabilities
import com.drdisagree.teledrive.testing.unused
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

class DriveSharingScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val guest = DriveMember(
        userId = 9,
        name = "Guest",
        username = "guest",
        photoPath = null,
        access = DriveAccess.VIEW
    )

    private val members = CopyOnWriteArrayList<DriveMember>()
    private val changes = CopyOnWriteArrayList<DriveAccess>()
    private var outcome = InviteOutcome.ADDED
    private var offline = false

    @Test
    fun `adding someone lists them as a viewer`() {
        show()
        waitFor(label(Res.string.sharing_nobody))

        rule.onNode(hasSetTextAction()).performTextInput("@guest")
        rule.onNodeWithText(label(Res.string.common_add)).performClick()

        waitFor("@guest")
        waitFor(label(Res.string.channels_view_only))
    }

    @Test
    fun `someone who cannot be added is explained`() {
        outcome = InviteOutcome.NOT_ALLOWED
        show()
        waitFor(label(Res.string.sharing_nobody))

        rule.onNode(hasSetTextAction()).performTextInput("guest")
        rule.onNodeWithText(label(Res.string.common_add)).performClick()

        waitFor(label(Res.string.sharing_not_allowed))
        assertEquals(emptyList<DriveMember>(), members)
    }

    @Test
    fun `editing is only allowed after the warning`() {
        members += guest
        show()
        waitFor(guest.name)

        click(Res.string.channels_view_only)
        waitFor(label(Res.string.channels_can_edit))
        click(Res.string.channels_can_edit)
        waitFor(label(Res.string.sharing_allow_editing))
        assertEquals(emptyList<DriveAccess>(), changes)

        click(Res.string.sharing_allow_editing)
        rule.waitUntil(TIMEOUT_MS) { changes.size == 1 }
        assertEquals(listOf(DriveAccess.EDIT), changes)
    }

    @Test
    fun `removing someone takes them off the list`() {
        members += guest
        show()
        waitFor(guest.name)

        click(Res.string.channels_view_only)
        waitFor(label(Res.string.sharing_remove_access))
        click(Res.string.sharing_remove_access)
        waitFor(label(Res.string.sharing_remove_access))
        click(Res.string.sharing_remove_access)

        waitFor(label(Res.string.sharing_nobody))
        assertEquals(emptyList<DriveMember>(), members)
    }

    @Test
    fun `a failed load can be tried again`() {
        offline = true
        show()
        waitFor(label(Res.string.common_retry))

        offline = false
        click(Res.string.common_retry)
        waitFor(label(Res.string.sharing_nobody))
    }

    private fun show() {
        val sharing = object : DriveSharingRepository by unused() {
            override suspend fun members(chatId: Long): AppResult<List<DriveMember>> =
                if (offline) AppResult.Failure(AppError.NetworkUnavailable) else AppResult.Success(members.toList())

            override suspend fun invite(chatId: Long, query: String): AppResult<InviteOutcome> {
                if (outcome == InviteOutcome.ADDED) members += guest
                return AppResult.Success(outcome)
            }

            override suspend fun setAccess(chatId: Long, userId: Long, access: DriveAccess): AppResult<Unit> {
                changes += access
                return AppResult.Success(Unit)
            }

            override suspend fun remove(chatId: Long, userId: Long): AppResult<Unit> {
                members.removeIf { it.userId == userId }
                return AppResult.Success(Unit)
            }
        }
        val channels = object : ChannelRepository by unused() {
            override fun observeChannels() = flowOf(emptyList<DriveChannel>())
        }
        val model = DriveSharingViewModel(SavedStateHandle(mapOf("chatId" to CHAT)), sharing, channels)

        rule.setContent {
            CompositionLocalProvider(LocalPlatformCapabilities provides FakeCapabilities(usesPointerSelection = true)) {
                DriveSharingScreen(onBack = {}, viewModel = model)
            }
        }
    }

    private fun click(resource: StringResource) {
        rule.onAllNodesWithText(label(resource)).onLast().performClick()
    }

    private fun waitFor(text: String) = rule.waitUntil(TIMEOUT_MS) {
        rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun label(resource: StringResource): String = runBlocking { getString(resource) }

    companion object {
        @JvmStatic
        @BeforeClass
        fun setupDispatcher() = Dispatchers.setMain(Dispatchers.Unconfined)

        @JvmStatic
        @AfterClass
        fun resetDispatcher() = Dispatchers.resetMain()

        private const val CHAT = 5L
        private const val TIMEOUT_MS = 10_000L
    }
}
