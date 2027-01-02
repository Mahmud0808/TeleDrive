package com.drdisagree.teledrive.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_add_favorites
import com.drdisagree.teledrive.resources.common_download
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.common_make_available_offline
import com.drdisagree.teledrive.resources.common_move_trash
import com.drdisagree.teledrive.resources.common_organize
import com.drdisagree.teledrive.resources.common_rename
import com.drdisagree.teledrive.resources.common_share
import com.drdisagree.teledrive.resources.common_storage_actions
import com.drdisagree.teledrive.resources.common_upload
import com.drdisagree.teledrive.resources.files_archive
import com.drdisagree.teledrive.resources.files_change_icon
import com.drdisagree.teledrive.resources.files_copy
import com.drdisagree.teledrive.resources.files_hide
import com.drdisagree.teledrive.resources.files_move
import com.drdisagree.teledrive.resources.files_show_in_file_manager
import com.drdisagree.teledrive.resources.info_details
import com.drdisagree.teledrive.resources.note_edit_action
import com.drdisagree.teledrive.resources.preview_unarchive
import com.drdisagree.teledrive.resources.search_open_folder
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ItemMenuActionsTest {

    @get:Rule
    val rule = createComposeRule()

    private val flipped = mutableListOf<Boolean>()
    private val off = MenuToggle(on = false) { flipped += it }

    private val full = ItemMenu(
        share = {},
        openWith = listOf(MenuAction("Open with")),
        openFolder = {},
        openInTelegram = MenuAction("Open in Telegram"),
        rename = {},
        changeIcon = {},
        move = {},
        copy = {},
        download = {},
        upload = {},
        freeUpSpace = {},
        reveal = {},
        favorite = off,
        offline = off,
        hidden = off,
        archived = off,
        editNote = {},
        details = {},
        trash = {}
    )

    @Test
    fun `every menu lists its actions in the same order`() {
        val actions = actionsOf(full)

        assertEquals(
            labels(Res.string.common_share) + "Open with" + labels(Res.string.search_open_folder) +
                    "Open in Telegram" + labels(
                Res.string.common_rename,
                Res.string.files_change_icon,
                Res.string.files_move,
                Res.string.files_copy,
                Res.string.common_storage_actions,
                Res.string.common_organize,
                Res.string.note_edit_action,
                Res.string.info_details,
                Res.string.common_move_trash
            ),
            actions.map { it.label }
        )
        assertEquals(
            labels(
                Res.string.common_download,
                Res.string.common_upload,
                Res.string.common_free_space,
                Res.string.files_show_in_file_manager
            ),
            actions.childrenOf(Res.string.common_storage_actions).map { it.label }
        )
        assertEquals(
            labels(
                Res.string.common_add_favorites,
                Res.string.common_make_available_offline,
                Res.string.files_hide,
                Res.string.files_archive
            ),
            actions.childrenOf(Res.string.common_organize).map { it.label }
        )
    }

    @Test
    fun `missing actions and empty groups leave no entry`() {
        assertEquals(labels(Res.string.info_details), actionsOf(ItemMenu(details = {})).map { it.label })
    }

    @Test
    fun `a toggle that is on offers the opposite`() {
        val on = MenuToggle(on = true) { flipped += it }
        val action = actionsOf(ItemMenu(archived = on)).childrenOf(Res.string.common_organize).single()
        action.onClick()

        assertEquals(label(Res.string.preview_unarchive), action.label)
        assertEquals(listOf(false), flipped)
    }

    @Test
    fun `a view only drive keeps just the actions that change nothing`() {
        val actions = actionsOf(full, canEdit = false)

        assertEquals(
            labels(Res.string.common_share) + "Open with" + labels(Res.string.search_open_folder) +
                    "Open in Telegram" + labels(
                Res.string.common_storage_actions,
                Res.string.common_organize,
                Res.string.info_details
            ),
            actions.map { it.label }
        )
        assertEquals(
            labels(
                Res.string.common_download,
                Res.string.common_free_space,
                Res.string.files_show_in_file_manager
            ),
            actions.childrenOf(Res.string.common_storage_actions).map { it.label }
        )
        assertEquals(
            labels(Res.string.common_make_available_offline),
            actions.childrenOf(Res.string.common_organize).map { it.label }
        )
    }

    private fun actionsOf(menu: ItemMenu, canEdit: Boolean = true): List<MenuAction> {
        var actions = emptyList<MenuAction>()
        rule.setContent {
            CompositionLocalProvider(LocalCanEdit provides canEdit) { actions = itemMenuActions(menu) }
        }
        rule.waitUntil { actions.isNotEmpty() && actions.none { it.label.isEmpty() } }

        return actions
    }

    private fun List<MenuAction>.childrenOf(group: StringResource) =
        single { it.label == label(group) }.children

    private fun labels(vararg resources: StringResource) = resources.map(::label)

    private fun label(resource: StringResource) = runBlocking { getString(resource) }
}
