package com.drdisagree.teledrive.presentation.channels

import androidx.compose.runtime.Composable
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_can_edit
import com.drdisagree.teledrive.resources.channels_view_only
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun driveAccessLabel(access: DriveAccess): String? = when (access) {
    DriveAccess.OWNER -> null
    DriveAccess.EDIT -> stringResource(Res.string.channels_can_edit)
    DriveAccess.VIEW -> stringResource(Res.string.channels_view_only)
}
