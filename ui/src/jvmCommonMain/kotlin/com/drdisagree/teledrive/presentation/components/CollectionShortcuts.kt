package com.drdisagree.teledrive.presentation.components

class CollectionShortcuts(
    val onToggleSelect: ((Int) -> Unit)? = null,
    val onSelectAll: (() -> Unit)? = null,
    val onDelete: ((Int) -> Unit)? = null,
    val onRename: ((Int) -> Unit)? = null,
    val onCut: ((Int) -> Unit)? = null,
    val onPaste: (() -> Unit)? = null,
    val onExpand: ((Int) -> Unit)? = null,
    val onCollapse: ((Int) -> Unit)? = null,
    val onBack: (() -> Unit)? = null,
    val onClear: (() -> Unit)? = null
) {

    fun editableIf(canEdit: Boolean): CollectionShortcuts = if (canEdit) {
        this
    } else {
        CollectionShortcuts(
            onToggleSelect = onToggleSelect,
            onSelectAll = onSelectAll,
            onExpand = onExpand,
            onCollapse = onCollapse,
            onBack = onBack,
            onClear = onClear
        )
    }
}
