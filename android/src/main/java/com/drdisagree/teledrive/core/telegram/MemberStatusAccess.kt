package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.domain.model.DriveAccess
import org.drinkless.tdlib.TdApi

internal fun TdApi.ChatMemberStatus.toDriveAccess(): DriveAccess? = when (this) {
    is TdApi.ChatMemberStatusCreator -> DriveAccess.OWNER
    is TdApi.ChatMemberStatusAdministrator -> if (rights.allowEditing()) DriveAccess.EDIT else DriveAccess.VIEW
    is TdApi.ChatMemberStatusMember -> DriveAccess.VIEW
    is TdApi.ChatMemberStatusRestricted -> DriveAccess.VIEW.takeIf { isMember }
    else -> null
}

private fun TdApi.ChatAdministratorRights.allowEditing(): Boolean =
    canPostMessages && canEditMessages && canDeleteMessages

internal fun editorStatus() = TdApi.ChatMemberStatusAdministrator().apply {
    canBeEdited = true
    rights = TdApi.ChatAdministratorRights().apply {
        canManageChat = true
        canPostMessages = true
        canEditMessages = true
        canDeleteMessages = true
    }
}
