package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveMember
import it.tdlight.jni.TdApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class DesktopDriveMembersClient(private val client: DesktopTelegramClient) : DriveMembersClient {

    override suspend fun members(chatId: Long): List<DriveMember> {
        client.awaitAuthorized()
        val supergroupId = supergroupId(chatId)
        val found = LinkedHashMap<Long, DriveAccess>()
        var offset = 0

        do {
            val page = client.send(
                TdApi.GetSupergroupMembers(
                    supergroupId,
                    TdApi.SupergroupMembersFilterRecent(),
                    offset,
                    PAGE_SIZE
                )
            ).members

            page.forEach { member ->
                val sender = member.memberId as? TdApi.MessageSenderUser
                val access = member.status.toDriveAccess()?.takeIf { it != DriveAccess.OWNER }
                if (sender != null && access != null) found[sender.userId] = access
            }
            offset += page.size
        } while (page.size == PAGE_SIZE)

        return coroutineScope {
            found.map { (userId, access) ->
                async { client.send(TdApi.GetUser(userId)).toMember(access) }
            }.awaitAll()
        }
    }

    override suspend fun findUser(query: String): DriveMember? {
        client.awaitAuthorized()

        val user = nullIfInaccessible {
            val name = UserQuery.normalize(query)
            val userId = name.toLongOrNull() ?: name.takeIf { it.isNotEmpty() }?.let { userIdOf(it) }

            userId?.let { client.send(TdApi.GetUser(it)) }
        }

        return user?.takeIf { it.type is TdApi.UserTypeRegular }?.toMember(DriveAccess.VIEW)
    }

    private suspend fun userIdOf(username: String): Long? = nullIfInaccessible {
        val chat = client.send(TdApi.SearchPublicChat(username))
        (chat.type as? TdApi.ChatTypePrivate)?.userId
    }

    override suspend fun add(chatId: Long, userId: Long): Boolean = try {
        client.send(TdApi.AddChatMember(chatId, userId, 0)).failedToAddMembers.isEmpty()
    } catch (e: TelegramException) {
        if (!e.meansInaccessible) throw e
        false
    }

    override suspend fun setAccess(chatId: Long, userId: Long, access: DriveAccess) {
        val status = if (access == DriveAccess.EDIT) editorStatus() else TdApi.ChatMemberStatusMember()
        setStatus(chatId, userId, status)
    }

    override suspend fun remove(chatId: Long, userId: Long) =
        setStatus(chatId, userId, TdApi.ChatMemberStatusLeft())

    override suspend fun createInviteLink(chatId: Long): String {
        val expiresAt = (System.currentTimeMillis() / MILLIS_PER_SECOND).toInt() + LINK_LIFETIME_SECONDS

        return client.send(TdApi.CreateChatInviteLink(chatId, "", expiresAt, 1, false)).inviteLink
    }

    override suspend fun ensureDiscoverable(chatId: Long) {
        client.awaitAuthorized()

        val title = client.send(TdApi.GetChat(chatId)).title
        if (!DriveTitle.matches(title)) client.send(TdApi.SetChatTitle(chatId, DriveTitle.of(title)))

        val description = client.send(TdApi.GetSupergroupFullInfo(supergroupId(chatId))).description
        val marker = DesktopTelegramClient.STORAGE_CHAT_MARKER
        if (marker in description) return

        val updated = if (description.isBlank()) marker else description + System.lineSeparator() + marker
        client.send(TdApi.SetChatDescription(chatId, updated))
    }

    private suspend fun setStatus(chatId: Long, userId: Long, status: TdApi.ChatMemberStatus) {
        client.send(TdApi.SetChatMemberStatus(chatId, TdApi.MessageSenderUser(userId), status))
    }

    private suspend fun supergroupId(chatId: Long): Long {
        val type = client.send(TdApi.GetChat(chatId)).type as? TdApi.ChatTypeSupergroup
        return type?.supergroupId ?: throw TelegramException(NOT_A_CHANNEL_CODE, "The drive is not a channel")
    }

    private suspend fun TdApi.User.toMember(access: DriveAccess) = DriveMember(
        userId = id,
        name = "$firstName $lastName".trim(),
        username = usernames?.activeUsernames?.firstOrNull(),
        photoPath = profilePhoto?.small?.let { photo ->
            runCatchingCancellable { client.downloadedPhoto(photo) }.getOrNull()
        },
        access = access
    )

    private companion object {
        const val PAGE_SIZE = 200
        const val MILLIS_PER_SECOND = 1_000L
        const val LINK_LIFETIME_SECONDS = 7 * 24 * 60 * 60
        const val NOT_A_CHANNEL_CODE = 400
    }
}
