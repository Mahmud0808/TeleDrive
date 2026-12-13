package com.drdisagree.teledrive.data.local.dao

internal const val HIDDEN_TREE = "hidden_folders(id) AS (" +
        "SELECT id FROM folders WHERE isHidden = 1 " +
        "UNION SELECT folders.id FROM folders JOIN hidden_folders ON folders.parentId = hidden_folders.id)"

internal const val ARCHIVED_TREE = "archived_folders(id) AS (" +
        "SELECT id FROM folders WHERE isArchived = 1 " +
        "UNION SELECT folders.id FROM folders JOIN archived_folders ON folders.parentId = archived_folders.id)"
