package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_forward_saved_messages
import org.jetbrains.compose.resources.stringResource

@Composable
fun forwardSavedMenuAction(onClick: () -> Unit): MenuAction = MenuAction(
    label = stringResource(Res.string.common_forward_saved_messages),
    icon = Icons.Filled.BookmarkBorder,
    onClick = onClick
)
