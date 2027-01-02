package com.drdisagree.teledrive.presentation.components

internal data class ItemMenu(
    val share: (() -> Unit)? = null,
    val openWith: List<MenuAction> = emptyList(),
    val openFolder: (() -> Unit)? = null,
    val openInTelegram: MenuAction? = null,
    val rename: (() -> Unit)? = null,
    val changeIcon: (() -> Unit)? = null,
    val move: (() -> Unit)? = null,
    val copy: (() -> Unit)? = null,
    val download: (() -> Unit)? = null,
    val upload: (() -> Unit)? = null,
    val freeUpSpace: (() -> Unit)? = null,
    val reveal: (() -> Unit)? = null,
    val favorite: MenuToggle? = null,
    val offline: MenuToggle? = null,
    val hidden: MenuToggle? = null,
    val archived: MenuToggle? = null,
    val editNote: (() -> Unit)? = null,
    val details: (() -> Unit)? = null,
    val trash: (() -> Unit)? = null
) {

    fun withoutEditing(): ItemMenu = copy(
        rename = null,
        changeIcon = null,
        move = null,
        copy = null,
        upload = null,
        favorite = null,
        hidden = null,
        archived = null,
        editNote = null,
        trash = null
    )
}
