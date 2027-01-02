package com.drdisagree.teledrive.core.telegram

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.runCatchingCancellable
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.domain.model.Country
import com.drdisagree.teledrive.domain.model.LinkMetadata
import it.tdlight.ClientFactory
import it.tdlight.ExceptionHandler
import it.tdlight.Init
import it.tdlight.TelegramClient as TdNativeClient
import it.tdlight.UpdatesHandler
import it.tdlight.jni.TdApi
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** Twin of the Android TdLibTelegramClient; a behavior change made to one belongs in the other. */
class DesktopTelegramClient(
    private val storagePaths: AppStoragePaths,
    private val databaseKeyProvider: TdlibDatabaseKeyProvider,
    private val pacer: TelegramPacer,
    private val applicationVersion: String
) : TelegramClient {

    private val clientFactory by lazy {
        Init.init()
        ClientFactory.acquireCommonClientFactory()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val clientMutex = Mutex()

    @Volatile
    private var client: TdNativeClient? = null

    @Volatile
    private var credentials: TelegramCredentials? = null

    @Volatile
    private var parametersReady = false

    @Volatile
    private var databaseDropped = false
    private var clientGeneration = 0

    private val _authState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Uninitialized)
    override val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()

    private val _sessionRevoked = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sessionRevoked: Flow<Unit> = _sessionRevoked.asSharedFlow()

    @Volatile
    private var signingOut = false

    private val _connectionState = MutableStateFlow(TelegramConnectionState.CONNECTING)
    override val connectionState: StateFlow<TelegramConnectionState> =
        _connectionState.asStateFlow()

    private val updates = MutableSharedFlow<TdApi.Object>(
        extraBufferCapacity = 4096,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val ownWrites = OwnWrites()
    private val activeClaims = ConcurrentHashMap<Int, Int>()
    private val claimCounts = ConcurrentHashMap<Int, Long>()

    override suspend fun start(credentials: TelegramCredentials) {
        clientMutex.withLock {
            this.credentials = credentials
            val failed = _authState.value is TelegramAuthState.Failed

            if (client == null || failed || _authState.value == TelegramAuthState.Closed) {
                if (failed) {
                    client?.let { stale -> runCatching { stale.send(TdApi.Close()) { } } }
                    client = null
                }

                _authState.value = TelegramAuthState.Initializing
                _connectionState.value = TelegramConnectionState.CONNECTING
                parametersReady = false
                client = createClient()
            }
        }
    }

    private fun createClient(): TdNativeClient {
        val generation = ++clientGeneration
        val created = clientFactory.createClient()
        created.initialize(
            UpdatesHandler { batch ->
                batch.forEach { update ->
                    handleUpdate(
                        generation,
                        update
                    )
                }
            },
            ExceptionHandler { throwable -> SafeLog.e(TAG, "Update handler error", throwable) },
            ExceptionHandler { throwable -> SafeLog.e(TAG, "TDLib exception", throwable) }
        )

        runCatching { created.execute(TdApi.SetLogVerbosityLevel(1)) }
        return created
    }

    private fun handleUpdate(generation: Int, update: TdApi.Object) {
        if (update is TdApi.UpdateMessageSendSucceeded) {
            ownWrites.wroteCaption(update.message.id, update.message.content.captionText().orEmpty())
        }

        updates.tryEmit(update)

        when (update) {
            is TdApi.UpdateAuthorizationState ->
                handleAuthorizationState(generation, update.authorizationState)

            is TdApi.UpdateNewMessage -> dropLeftoverSend(update.message)

            is TdApi.UpdateConnectionState -> if (generation == clientGeneration) {
                _connectionState.value = when (update.state) {
                    is TdApi.ConnectionStateWaitingForNetwork ->
                        TelegramConnectionState.WAITING_FOR_NETWORK

                    is TdApi.ConnectionStateConnecting,
                    is TdApi.ConnectionStateConnectingToProxy -> TelegramConnectionState.CONNECTING

                    is TdApi.ConnectionStateUpdating -> TelegramConnectionState.UPDATING
                    else -> TelegramConnectionState.READY
                }
            }
        }
    }

    private fun ownSend(): TdApi.MessageSendOptions =
        TdApi.MessageSendOptions().apply { sendingId = PendingSends.SENDING_ID }

    private fun dropLeftoverSend(message: TdApi.Message) {
        val pending = message.sendingState as? TdApi.MessageSendingStatePending ?: return
        if (pending.sendingId == PendingSends.SENDING_ID) return

        SafeLog.d(TAG, "Dropping an unfinished send from the last run")
        client?.send(TdApi.DeleteMessages(message.chatId, longArrayOf(message.id), true)) { }
    }

    private fun handleAuthorizationState(generation: Int, state: TdApi.AuthorizationState) {
        SafeLog.d(TAG, "Auth state ${state::class.simpleName} gen=$generation/$clientGeneration")

        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters ->
                scope.launch { sendTdlibParameters() }

            is TdApi.AuthorizationStateWaitPhoneNumber ->
                _authState.value = TelegramAuthState.WaitingForPhoneNumber

            is TdApi.AuthorizationStateWaitCode -> {
                val info = state.codeInfo
                _authState.value = TelegramAuthState.WaitingForCode(
                    phoneNumber = info.phoneNumber,
                    channel = info.type.toChannel(),
                    codeLength = info.type.codeLength(),
                    resendTimeoutSeconds = info.timeout
                )
            }

            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation -> {
                SafeLog.d(TAG, "QR login token refreshed")
                _authState.value = TelegramAuthState.WaitingForQrScan(state.link)
            }

            is TdApi.AuthorizationStateWaitEmailAddress ->
                _authState.value = TelegramAuthState.WaitingForEmailAddress

            is TdApi.AuthorizationStateWaitEmailCode -> {
                val info = state.codeInfo
                _authState.value = TelegramAuthState.WaitingForEmailCode(
                    emailPattern = info.emailAddressPattern,
                    codeLength = info.length.takeIf { it > 0 }
                )
            }

            is TdApi.AuthorizationStateWaitPassword ->
                _authState.value = TelegramAuthState.WaitingForPassword(
                    state.passwordHint?.takeIf { it.isNotEmpty() }
                )

            is TdApi.AuthorizationStateWaitRegistration ->
                _authState.value = TelegramAuthState.RegistrationRequired

            is TdApi.AuthorizationStateReady -> {
                signingOut = false
                _authState.value = TelegramAuthState.Ready
            }

            is TdApi.AuthorizationStateLoggingOut -> {
                if (!signingOut) _sessionRevoked.tryEmit(Unit)
                _authState.value = TelegramAuthState.LoggingOut
            }

            is TdApi.AuthorizationStateClosing ->
                _authState.value = TelegramAuthState.Initializing

            is TdApi.AuthorizationStateClosed -> {
                if (generation == clientGeneration) {
                    client = null
                    parametersReady = false
                    _authState.value = TelegramAuthState.Closed
                }
            }

            else -> SafeLog.w(TAG, "Unhandled authorization state: ${state::class.simpleName}")
        }
    }

    private fun failStart(message: String) {
        _authState.value = TelegramAuthState.Failed(message)
        _connectionState.value = TelegramConnectionState.FAILED
    }

    private suspend fun sendTdlibParameters() {
        val creds = credentials ?: return
        var activeClient = client
        var waitedMs = 0

        while (activeClient == null && waitedMs < CLIENT_WAIT_LIMIT_MS) {
            delay(CLIENT_WAIT_STEP_MS.milliseconds)
            waitedMs += CLIENT_WAIT_STEP_MS.toInt()
            activeClient = client
        }

        if (activeClient == null) {
            failStart("Telegram client did not start")
            return
        }

        val base = File(storagePaths.filesDir, "tdlib")
        val parameters = TdApi.SetTdlibParameters().apply {
            useTestDc = false
            databaseDirectory = File(base, "db").absolutePath
            filesDirectory = File(base, "files").absolutePath
            databaseEncryptionKey = databaseKeyProvider.databaseKey()
            useFileDatabase = true
            useChatInfoDatabase = true
            useMessageDatabase = true
            useSecretChats = false
            apiId = creds.apiId
            apiHash = creds.apiHash
            systemLanguageCode = Locale.getDefault().toLanguageTag()
            deviceModel = System.getProperty("os.name") ?: "Desktop"
            systemVersion = System.getProperty("os.version") ?: ""
            applicationVersion = this@DesktopTelegramClient.applicationVersion
        }

        activeClient.send(parameters) { result ->
            if (result is TdApi.Error) {
                val inUse = result.message.contains(SESSION_IN_USE, ignoreCase = true)
                SafeLog.e(TAG, "SetTdlibParameters failed: ${result.code}, session in use: $inUse")

                if (result.code == WRONG_DATABASE_KEY_CODE && !databaseDropped) {
                    databaseDropped = true
                    SafeLog.w(TAG, "Dropping a session database this device cannot open")
                    base.deleteRecursively()
                    scope.launch { sendTdlibParameters() }
                } else {
                    failStart(result.message)
                }
            } else {
                parametersReady = true
            }
        }
    }

    /**
     * TDLib answers a queued request only when it reconnects, which can be never, so every request
     * has a deadline.
     */
    private suspend fun <T : TdApi.Object> send(function: TdApi.Function<T>): T {
        val activeClient = client ?: throw TelegramException(500, "Telegram client not started")
        return sendVia(activeClient, function)
    }

    private suspend fun <T : TdApi.Object> sendVia(
        target: TdNativeClient,
        function: TdApi.Function<T>
    ): T {
        return withTimeoutOrNull(REQUEST_TIMEOUT_MS.milliseconds) {
            suspendCancellableCoroutine { continuation ->
                target.send(function) { result ->
                    if (result is TdApi.Error) {
                        continuation.resumeWithException(
                            TelegramException.from(result.code, result.message)
                        )
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        continuation.resume(result as T)
                    }
                }
            }
        } ?: throw TelegramException(
            TelegramException.TIMEOUT_CODE,
            "Telegram did not answer ${function::class.java.simpleName}"
        ).also { SafeLog.w(TAG, "Request timed out: ${function::class.java.simpleName}") }
    }

    override suspend fun countries(): List<Country> =
        send(TdApi.GetCountries()).countries
            .filterNot { it.isHidden }
            .flatMap { info ->
                info.callingCodes.map { code ->
                    Country(
                        isoCode = info.countryCode,
                        name = info.name,
                        callingCode = code
                    )
                }
            }
            .sortedBy { it.name }

    override suspend fun detectedCountryCode(): String? =
        send(TdApi.GetCountryCode()).text.takeIf { it.isNotBlank() }

    override suspend fun submitPhoneNumber(phoneNumber: String) {
        send(
            TdApi.SetAuthenticationPhoneNumber(
                phoneNumber,
                TdApi.PhoneNumberAuthenticationSettings()
            )
        )
    }

    override suspend fun requestQrCodeAuthentication() {
        send(TdApi.RequestQrCodeAuthentication(LongArray(0)))
    }

    override suspend fun restartAuthentication() {
        val current = credentials ?: return
        runCatching { send(TdApi.Close()) }
        withTimeoutOrNull(CLOSE_WAIT_LIMIT_MS.milliseconds) {
            _authState.first { it == TelegramAuthState.Closed }
        }

        clientMutex.withLock {
            client = null
            parametersReady = false
        }

        File(storagePaths.filesDir, "tdlib").deleteRecursively()
        start(current)
    }

    override suspend fun submitEmailAddress(email: String) {
        send(TdApi.SetAuthenticationEmailAddress(email))
    }

    override suspend fun submitEmailCode(code: String) {
        send(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationCode(code)))
    }

    override suspend fun submitCode(code: String) {
        send(TdApi.CheckAuthenticationCode(code))
    }

    override suspend fun submitPassword(password: String) {
        send(TdApi.CheckAuthenticationPassword(password))
    }

    override suspend fun resendCode() {
        send(TdApi.ResendAuthenticationCode())
    }

    /**
     * Signing out is local: a client that never started or a silent server must not leave the
     * account stuck.
     */
    override suspend fun logout() {
        signingOut = true
        runCatching { send(TdApi.LogOut()) }
            .onFailure { SafeLog.w(TAG, "Remote sign out failed, dropping session locally") }

        runCatching { send(TdApi.Close()) }
        withTimeoutOrNull(CLOSE_WAIT_LIMIT_MS.milliseconds) {
            _authState.first { it == TelegramAuthState.Closed }
        }

        clientMutex.withLock {
            client = null
            credentials = null
            _authState.value = TelegramAuthState.Closed
        }

        File(storagePaths.filesDir, "tdlib").deleteRecursively()
    }

    override suspend fun getCurrentUser(): TelegramUser {
        val user = send(TdApi.GetMe())
        return TelegramUser(
            id = user.id,
            firstName = user.firstName,
            lastName = user.lastName,
            username = user.usernames?.editableUsername?.takeIf { it.isNotEmpty() }
                ?: user.usernames?.activeUsernames?.firstOrNull(),
            phoneNumber = user.phoneNumber,
            isPremium = user.isPremium,
            photoPath = user.profilePhoto?.small?.let { runCatching { downloadedPhoto(it) }.getOrNull() }
        )
    }

    private val storageChatMutex = Mutex()

    /** Replaces every TDLib proxy, so one removed here cannot keep being used. */
    override suspend fun applyProxy(proxy: TelegramProxy?) {
        if (client == null) return
        awaitAuthorizedOrParameters()
        runCatching {
            val existing = send<TdApi.AddedProxies>(TdApi.GetProxies())
            existing.proxies.forEach { send<TdApi.Ok>(TdApi.RemoveProxy(it.id)) }
        }

        if (proxy == null) {
            runCatching { send<TdApi.Ok>(TdApi.DisableProxy()) }
            return
        }

        send<TdApi.AddedProxy>(
            TdApi.AddProxy(TdApi.Proxy(proxy.host, proxy.port, proxy.toTdType()), true, "")
        )
    }

    override suspend fun testProxy(proxy: TelegramProxy) {
        val request = TdApi.TestProxy(
            TdApi.Proxy(proxy.host, proxy.port, proxy.toTdType()),
            PROXY_TEST_DC,
            PROXY_TEST_TIMEOUT_SECONDS
        )

        val active = client?.takeIf { parametersReady } ?: throw TelegramException(
            PROXY_NEEDS_CLIENT_CODE,
            "Telegram is not initialized yet"
        )

        awaitAuthorizedOrParameters()
        sendVia(active, request)
    }

    /**
     * TDLib keeps its existing sockets; re-declaring the network type forces them through the new
     * route.
     */
    override suspend fun reconnect() {
        if (client == null || !parametersReady) return
        runCatching { send<TdApi.Ok>(TdApi.SetNetworkType(currentNetworkType())) }
            .onFailure { SafeLog.w(TAG, "Could not force a reconnect", it) }
    }

    private fun currentNetworkType(): TdApi.NetworkType = TdApi.NetworkTypeOther()

    private fun TelegramProxy.toTdType(): TdApi.ProxyType = when (type) {
        TelegramProxyType.SOCKS5 -> TdApi.ProxyTypeSocks5(username.orEmpty(), password.orEmpty())
        TelegramProxyType.MTPROTO -> TdApi.ProxyTypeMtproto(mtprotoSecret(secret.orEmpty()))
        TelegramProxyType.HTTP ->
            TdApi.ProxyTypeHttp(username.orEmpty(), password.orEmpty(), false)
    }

    /**
     * Shared links carry base64url secrets while TDLib expects hex, so anything not hex is
     * re-encoded.
     */
    private fun mtprotoSecret(raw: String): String {
        val secret = raw.trim()
        val isHex = secret.isNotEmpty() &&
                secret.length % 2 == 0 &&
                secret.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
        if (isHex) return secret.lowercase()

        return runCatching {
            Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
                .decode(secret)
                .joinToString("") { "%02x".format(it) }
        }.getOrDefault(secret)
    }

    /**
     * Proxy calls are accepted before sign in, since without a route there is nothing to sign in
     * through.
     */
    private suspend fun awaitAuthorizedOrParameters() {
        if (_authState.value == TelegramAuthState.Ready) return
        withTimeoutOrNull(PROXY_READY_WAIT_MS.milliseconds) {
            authState.first { it != TelegramAuthState.Initializing }
        }
    }

    override suspend fun getLimits(): TelegramLimits =
        TelegramLimits.forPremium(send<TdApi.User>(TdApi.GetMe()).isPremium)

    override suspend fun ensureStorageChat(knownChatId: Long?): Long =
        storageChatMutex.withLock {
            awaitAuthorized()

            knownChatId?.let { candidate ->
                if (isStorageChat(candidate)) {
                    runCatchingCancellable {
                        val chat = send<TdApi.Chat>(TdApi.GetChat(candidate))
                        SafeLog.d(TAG, "Using drive '${chat.title}' #$candidate")
                    }
                    return@withLock candidate
                }
            }

            repeat(DISCOVERY_ATTEMPTS) { attempt ->
                findStorageChat()?.let { return@withLock it }
                if (attempt < DISCOVERY_ATTEMPTS - 1) delay(DISCOVERY_RETRY_MS.milliseconds)
            }

            val chat = send(
                TdApi.CreateNewSupergroupChat(
                    STORAGE_CHAT_TITLE,
                    false,
                    true,
                    STORAGE_CHAT_MARKER,
                    null,
                    0,
                    false
                )
            )

            SafeLog.d(TAG, "Created a new storage channel")
            chat.id
        }

    override suspend fun createStorageChannel(label: String): StorageChannel {
        awaitAuthorized()
        val title = driveTitle(label)
        val chat = send(
            TdApi.CreateNewSupergroupChat(
                title,
                false,
                true,
                STORAGE_CHAT_MARKER,
                null,
                0,
                false
            )
        )

        SafeLog.d(TAG, "Created an additional storage channel")
        return StorageChannel(chatId = chat.id, title = title, documentCount = 0)
    }

    override suspend fun editDocument(
        chatId: Long,
        messageId: Long,
        localPath: String,
        caption: String
    ): RemoteDocument {
        awaitAuthorized()
        val edited = paced {
            send<TdApi.Message>(
                TdApi.EditMessageMedia(
                    chatId,
                    messageId,
                    null,
                    TdApi.InputMessageDocument(
                        TdApi.InputDocument(TdApi.InputFileLocal(localPath), null, true),
                        TdApi.FormattedText(caption, emptyArray())
                    )
                )
            )
        }

        return edited.toRemoteDocument()
            ?: throw TelegramException(500, "Edited message is not a document")
    }

    override suspend fun linkPreview(url: String, withImage: Boolean): LinkMetadata? = runCatching {
        awaitAuthorized()
        val preview = send<TdApi.LinkPreview>(
            TdApi.GetLinkPreview(TdApi.FormattedText(url, emptyArray()), null)
        )

        LinkMetadata(
            url = url,
            siteName = preview.siteName.takeIf { it.isNotEmpty() },
            title = preview.title.takeIf { it.isNotEmpty() },
            description = preview.description?.text?.takeIf { it.isNotEmpty() },
            imagePath = if (withImage) previewImagePath(preview) else null
        )
    }.getOrNull()

    private suspend fun previewImagePath(preview: TdApi.LinkPreview): String? {
        val photo = when (val type = preview.type) {
            is TdApi.LinkPreviewTypeArticle -> type.photo
            is TdApi.LinkPreviewTypePhoto -> type.photo
            else -> null
        } ?: return null

        val size = photo.sizes.lastOrNull() ?: return null
        val local = size.photo.local
        if (local?.isDownloadingCompleted == true) return local.path

        val file = send<TdApi.File>(
            TdApi.DownloadFile(size.photo.id, PREVIEW_PRIORITY, 0, 0, true)
        )
        return file.local?.path?.takeIf { it.isNotEmpty() }
    }

    override suspend fun renameStorageChannel(chatId: Long, label: String): String {
        awaitAuthorized()
        val title = driveTitle(label)
        send<TdApi.Ok>(TdApi.SetChatTitle(chatId, title))
        return title
    }

    override suspend fun setChannelPhoto(chatId: Long, path: String?): String? {
        awaitAuthorized()
        val before = send<TdApi.Chat>(TdApi.GetChat(chatId)).photo?.small?.id
        val photo = path?.let { TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(it)) }
        send<TdApi.Ok>(TdApi.SetChatPhoto(chatId, photo))
        if (path == null) return null

        val changed = withTimeoutOrNull(PHOTO_UPDATE_WAIT_MS.milliseconds) {
            while (send<TdApi.Chat>(TdApi.GetChat(chatId)).photo?.small?.id == before) {
                delay(PHOTO_UPDATE_POLL_MS.milliseconds)
            }

            true
        } ?: false

        return if (changed) fetchChannelPhoto(chatId) else null
    }

    override suspend fun fetchChannelPhoto(chatId: Long): String? {
        awaitAuthorized()
        val chat = send<TdApi.Chat>(TdApi.GetChat(chatId))
        val photo = chat.photo?.small ?: return null
        return downloadedPhoto(photo)
    }

    private suspend fun downloadedPhoto(photo: TdApi.File): String? {
        photo.local?.path?.takeIf { it.isNotEmpty() && File(it).exists() }?.let { return it }

        val downloaded = send<TdApi.File>(
            TdApi.DownloadFile(photo.id, PHOTO_PRIORITY, 0, 0, true)
        )
        return downloaded.local?.path?.takeIf { it.isNotEmpty() && File(it).exists() }
    }

    override suspend fun chatExists(chatId: Long): Boolean? = try {
        awaitAuthorized()
        val chat = send<TdApi.Chat>(TdApi.GetChat(chatId))
        val type = chat.type as? TdApi.ChatTypeSupergroup

        if (type == null) {
            true
        } else {
            val status = send<TdApi.Supergroup>(TdApi.GetSupergroup(type.supergroupId)).status
            if (status is TdApi.ChatMemberStatusLeft || status is TdApi.ChatMemberStatusBanned) {
                false
            } else {
                send<TdApi.SupergroupFullInfo>(TdApi.GetSupergroupFullInfo(type.supergroupId))
                true
            }
        }
    } catch (e: TelegramException) {
        if (e.code == 400) false else null
    }

    override suspend fun deleteStorageChannel(chatId: Long) {
        awaitAuthorized()
        send<TdApi.Ok>(TdApi.DeleteChat(chatId))
        SafeLog.d(TAG, "Deleted a storage channel")
    }

    private fun driveTitle(label: String): String {
        val trimmed = label.trim()
            .removePrefix(STORAGE_CHAT_TITLE)
            .trim()
            .take(MAX_LABEL_LENGTH)

        return if (trimmed.isEmpty()) STORAGE_CHAT_TITLE else "$STORAGE_CHAT_TITLE $trimmed"
    }

    private fun isDriveTitle(title: String): Boolean =
        title == STORAGE_CHAT_TITLE || title.startsWith("$STORAGE_CHAT_TITLE ")

    private suspend fun awaitAuthorized() {
        if (_authState.value == TelegramAuthState.Ready) return
        withTimeoutOrNull(AUTH_WAIT_MS.milliseconds) {
            authState.first { it == TelegramAuthState.Ready }
        }
    }

    /**
     * Also adopts an own private channel with the drive title whose description never took, and
     * writes the marker back.
     */
    override suspend fun listStorageChannels(
        knownChatIds: List<Long>,
        namedFirst: Boolean
    ): List<StorageChannel> {
        awaitAuthorized()

        val known = validateCandidates(knownChatIds.toSet())
        val knownIds = known.map { it.chatId }.toSet()

        val candidates = everyChatId() - knownIds
        val discovered = discoverDrives(
            namedFirst = namedFirst,
            hasNamedDrive = known.any { isDriveTitle(it.title) }
        ) { namedOnly -> validateCandidates(candidates, namedOnly) }

        return (known + discovered)
            .sortedByDescending { it.documentCount }
            .also { found ->
                SafeLog.d(TAG, "Discovered ${found.size} drives, ${known.size} already known")
            }
    }

    private suspend fun everyChatId(): Set<Long> = coroutineScope {
        val searched = async {
            runCatchingCancellable {
                send(TdApi.SearchChatsOnServer(STORAGE_CHAT_TITLE, null, CHAT_SEARCH_LIMIT))
            }.getOrNull()
        }

        val listed = listOf(TdApi.ChatListMain(), TdApi.ChatListArchive()).flatMap { chatList ->
            loadEveryChat(chatList)
            send(TdApi.GetChats(chatList, CHAT_LIST_LIMIT)).chatIds.toList()
        }

        SafeLog.d(TAG, "Drive discovery read ${listed.size} chats")
        searched.await()?.chatIds?.toSet().orEmpty() + listed
    }

    private suspend fun validateCandidates(
        candidates: Set<Long>,
        namedOnly: Boolean = false
    ): List<StorageChannel> =
        candidates.mapNotNull { chatId ->
            nullIfInaccessible {
                val chat = send<TdApi.Chat>(TdApi.GetChat(chatId))
                val type = chat.type as? TdApi.ChatTypeSupergroup
                    ?: return@nullIfInaccessible null

                if (!type.isChannel) return@nullIfInaccessible null
                if (namedOnly && !isDriveTitle(chat.title)) return@nullIfInaccessible null

                val supergroup = send(TdApi.GetSupergroup(type.supergroupId))
                if (!supergroup.isOwnPrivate()) return@nullIfInaccessible null

                if (!isDriveTitle(chat.title)) {
                    val fullInfo = send(TdApi.GetSupergroupFullInfo(type.supergroupId))
                    if (!fullInfo.description.contains(STORAGE_CHAT_MARKER)) {
                        return@nullIfInaccessible null
                    }
                }

                StorageChannel(
                    chatId = chatId,
                    title = chat.title,
                    photoPath = chat.photo?.small?.local?.path?.takeIf { it.isNotEmpty() },
                    documentCount = documentCount(chatId)
                )
            }
        }

    /** User files only: the folder state and key backup documents are not counted. */
    private suspend fun documentCount(chatId: Long): Int = nullIfInaccessible {
        val total = searchCount(chatId, "")
        val internal = INTERNAL_DOCUMENT_NAMES.sumOf { name -> searchCount(chatId, name) }
        (total - internal).coerceAtLeast(0)
    } ?: 0

    private suspend fun searchCount(chatId: Long, query: String): Int = send(
        TdApi.SearchChatMessages(
            chatId,
            null,
            query,
            null,
            0,
            0,
            1,
            TdApi.SearchMessagesFilterDocument()
        )
    ).totalCount

    private suspend fun isStorageChat(chatId: Long): Boolean = runCatchingCancellable {
        val chat = send(TdApi.GetChat(chatId))
        SafeLog.d(TAG, "Validating stored storage chat")
        val type = chat.type as? TdApi.ChatTypeSupergroup ?: return@runCatchingCancellable false
        if (!type.isChannel) return@runCatchingCancellable false

        val fullInfo = send(TdApi.GetSupergroupFullInfo(type.supergroupId))
        if (fullInfo.description.contains(STORAGE_CHAT_MARKER)) return@runCatchingCancellable true
        if (!isDriveTitle(chat.title)) return@runCatchingCancellable false
        if (!isOwnPrivateChannel(type.supergroupId)) return@runCatchingCancellable false

        writeMarker(chatId, fullInfo.description)
        true
    }.onFailure { SafeLog.d(TAG, "Stored storage chat rejected: ${it.message}") }
        .getOrDefault(false)

    private suspend fun isOwnPrivateChannel(supergroupId: Long): Boolean = runCatchingCancellable {
        send(TdApi.GetSupergroup(supergroupId)).isOwnPrivate()
    }.getOrDefault(false)

    private fun TdApi.Supergroup.isOwnPrivate(): Boolean =
        status is TdApi.ChatMemberStatusCreator && usernames?.activeUsernames.isNullOrEmpty()

    private suspend fun writeMarker(chatId: Long, description: String) {
        if (description.contains(STORAGE_CHAT_MARKER)) return
        val updated = if (description.isBlank()) {
            STORAGE_CHAT_MARKER
        } else {
            description + MARKER_SEPARATOR + STORAGE_CHAT_MARKER
        }

        runCatchingCancellable { send(TdApi.SetChatDescription(chatId, updated)) }
            .onSuccess { SafeLog.d(TAG, "Restored storage marker on existing channel") }
            .onFailure { SafeLog.w(TAG, "Could not restore storage marker", it) }
    }

    /**
     * Server search finds the channel before the local chat list has synced, as happens right after
     * sign in.
     */
    private suspend fun findStorageChat(): Long? {
        val candidates = LinkedHashSet<Long>()

        runCatchingCancellable { send(TdApi.SearchChatsOnServer(STORAGE_CHAT_TITLE, null, CHAT_SEARCH_LIMIT)) }
            .onFailure { SafeLog.d(TAG, "Server chat search failed: ${it.message}") }
            .getOrNull()?.chatIds?.forEach { candidates.add(it) }
        runCatchingCancellable { send(TdApi.SearchChats(STORAGE_CHAT_TITLE, null, CHAT_SEARCH_LIMIT)) }
            .onFailure { SafeLog.d(TAG, "Local chat search failed: ${it.message}") }
            .getOrNull()?.chatIds?.forEach { candidates.add(it) }

        matchStorageChat(candidates)?.let { return it }

        for (chatList in listOf(TdApi.ChatListMain(), TdApi.ChatListArchive())) {
            runCatchingCancellable { loadEveryChat(chatList) }
            runCatchingCancellable { send(TdApi.GetChats(chatList, CHAT_LIST_LIMIT)) }
                .onFailure { SafeLog.d(TAG, "Chat list read failed: ${it.message}") }
                .getOrNull()?.chatIds?.forEach { candidates.add(it) }
        }

        SafeLog.d(TAG, "Storage chat scan checked ${candidates.size} chats")
        return matchStorageChat(candidates) ?: adoptStorageChat(candidates)
    }

    /**
     * Filtering by title first keeps full info requests to a handful, instead of hundreds that
     * would trip flood limits.
     */
    private suspend fun matchStorageChat(chatIds: Collection<Long>): Long? {
        val titled = chatIds.mapNotNull { chatId ->
            runCatchingCancellable {
                val chat = send(TdApi.GetChat(chatId))
                val type = chat.type as? TdApi.ChatTypeSupergroup ?: return@runCatchingCancellable null
                if (!type.isChannel || chat.title != STORAGE_CHAT_TITLE) {
                    null
                } else {
                    chatId to type.supergroupId
                }
            }.getOrNull()
        }

        if (titled.isEmpty()) return null
        SafeLog.d(TAG, "Found ${titled.size} channels named like the drive")

        val marked = titled.filter { (_, supergroupId) -> hasStorageMarker(supergroupId) }
        val usable = marked.ifEmpty {
            titled.filter { (_, supergroupId) -> isOwnPrivateChannel(supergroupId) }
        }
        val chosen = usable.minByOrNull { it.second } ?: return null

        if (marked.isEmpty()) {
            val fullInfo = runCatchingCancellable { send(TdApi.GetSupergroupFullInfo(chosen.second)) }
                .getOrNull()
            writeMarker(chosen.first, fullInfo?.description.orEmpty())
        }

        return chosen.first
    }

    private suspend fun hasStorageMarker(supergroupId: Long): Boolean = runCatchingCancellable {
        send(TdApi.GetSupergroupFullInfo(supergroupId)).description
            .contains(STORAGE_CHAT_MARKER)
    }.onFailure { SafeLog.d(TAG, "Channel description unavailable: ${it.message}") }
        .getOrDefault(false)

    /**
     * TDLib loads pages in the background and answers 404 once done, so each page needs a moment to
     * land.
     */
    private suspend fun loadEveryChat(chatList: TdApi.ChatList) {
        var page = 0
        while (page++ < MAX_CHAT_LIST_PAGES) {
            try {
                send(TdApi.LoadChats(chatList, CHAT_LIST_PAGE))
            } catch (e: TelegramException) {
                SafeLog.d(TAG, "Chat list page $page ended: ${e.message}")
                if (e.isNotFound) return
                throw e
            }

            delay(CHAT_LIST_SETTLE_MS.milliseconds)
        }

        throw TelegramException(CHAT_LIST_UNFINISHED_CODE, "Chat list is too long to read")
    }

    /** Only an own private channel with the drive title is adopted. */
    private suspend fun adoptStorageChat(chatIds: Collection<Long>): Long? {
        for (chatId in chatIds) {
            val adopted = runCatchingCancellable {
                val chat = send(TdApi.GetChat(chatId))
                if (chat.title != STORAGE_CHAT_TITLE) return@runCatchingCancellable null
                val type = chat.type as? TdApi.ChatTypeSupergroup ?: return@runCatchingCancellable null
                if (!type.isChannel) return@runCatchingCancellable null
                if (!isOwnPrivateChannel(type.supergroupId)) return@runCatchingCancellable null

                val fullInfo = send(TdApi.GetSupergroupFullInfo(type.supergroupId))
                writeMarker(chatId, fullInfo.description)
                SafeLog.d(TAG, "Adopted existing storage channel")
                chatId
            }.getOrNull()

            if (adopted != null) return adopted
        }

        return null
    }

    override fun uploadDocument(
        chatId: Long,
        localPath: String,
        fileName: String,
        mimeType: String,
        caption: String,
        thumbnailPath: String?
    ): Flow<TelegramUploadEvent> = callbackFlow<TelegramUploadEvent> {
        val thumbnail = thumbnailPath?.let {
            TdApi.InputThumbnail(TdApi.InputFileLocal(it), THUMBNAIL_EDGE, THUMBNAIL_EDGE)
        }

        val content = TdApi.InputMessageDocument(
            TdApi.InputDocument(TdApi.InputFileLocal(localPath), thumbnail, true),
            TdApi.FormattedText(caption, emptyArray())
        )

        var finished = false
        var sentMessageId: Long
        val subscribed = CompletableDeferred<Unit>()
        val pendingMessageId = CompletableDeferred<Long>()
        val pendingFile = CompletableDeferred<Int?>()

        val job = launch {
            updates.onSubscription { subscribed.complete(Unit) }.collect { update ->
                val pendingId = pendingMessageId.await()
                val pendingFileId = pendingFile.await()

                when (update) {
                    is TdApi.UpdateFile -> {
                        if (pendingFileId != null && update.file.id == pendingFileId) {
                            val total = update.file.size.takeIf { it > 0 }
                                ?: update.file.expectedSize

                            trySend(
                                TelegramUploadEvent.Progress(
                                    update.file.remote?.uploadedSize ?: 0,
                                    total
                                )
                            )
                        }
                    }

                    is TdApi.UpdateMessageSendSucceeded -> {
                        if (update.oldMessageId == pendingId) {
                            sentMessageId = update.message.id
                            val document = update.message.toRemoteDocument()

                            if (document != null) {
                                finished = true
                                trySend(TelegramUploadEvent.Completed(document))
                                close()
                            } else {
                                finished = true
                                close(
                                    TelegramException(500, "Sent message is not a document")
                                )
                            }
                        }
                    }

                    is TdApi.UpdateMessageSendFailed -> {
                        if (update.oldMessageId == pendingId) {
                            finished = true
                            close(
                                TelegramException.from(update.error.code, update.error.message)
                            )
                        }
                    }
                }
            }
        }

        subscribed.await()
        val pending: TdApi.Message =
            paced { send(TdApi.SendMessage(chatId, null, null, ownSend(), null, content)) }
        sentMessageId = pending.id
        pendingFile.complete((pending.content as? TdApi.MessageDocument)?.document?.document?.id)
        pendingMessageId.complete(pending.id)
        trySend(TelegramUploadEvent.Started(pending.id))

        awaitClose {
            job.cancel()

            if (!finished) {
                client?.send(
                    TdApi.DeleteMessages(chatId, longArrayOf(sentMessageId), true)
                ) { }
            }
        }
    }.buffer(capacity = 64)

    override suspend fun copyDocument(
        chatId: Long,
        remoteFileId: String,
        fileName: String,
        mimeType: String,
        caption: String
    ): RemoteDocument {
        val content = TdApi.InputMessageDocument(
            TdApi.InputDocument(TdApi.InputFileRemote(remoteFileId), null, false),
            TdApi.FormattedText(caption, emptyArray())
        )

        val subscribed = CompletableDeferred<Unit>()
        val pendingMessageId = CompletableDeferred<Long>()

        val sent = coroutineScope {
            val outcome = async {
                withTimeoutOrNull(COPY_TIMEOUT_MS.milliseconds) {
                    updates.onSubscription { subscribed.complete(Unit) }.first { update ->
                        val pendingId = pendingMessageId.await()
                        (update is TdApi.UpdateMessageSendSucceeded &&
                                update.oldMessageId == pendingId) ||
                                (update is TdApi.UpdateMessageSendFailed &&
                                        update.oldMessageId == pendingId)
                    }
                }
            }

            subscribed.await()
            val pending: TdApi.Message =
                paced { send(TdApi.SendMessage(chatId, null, null, ownSend(), null, content)) }
            pendingMessageId.complete(pending.id)
            outcome.await() ?: pending
        }

        return when (sent) {
            is TdApi.UpdateMessageSendSucceeded ->
                sent.message.toRemoteDocument()
                    ?: throw TelegramException(500, "Copied message is not a document")

            is TdApi.UpdateMessageSendFailed ->
                throw TelegramException.from(sent.error.code, sent.error.message)

            is TdApi.Message -> sent.toRemoteDocument()
                ?: throw TelegramException(500, "Copy did not complete")

            else -> throw TelegramException(500, "Copy did not complete")
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> =
        callbackFlow<TelegramDownloadEvent> {
            val subscribed = CompletableDeferred<Unit>()
            val downloadedFileId = CompletableDeferred<Int>()

            val job = launch {
                updates.onSubscription { subscribed.complete(Unit) }
                    .filterIsInstance<TdApi.UpdateFile>()
                    .filter { it.file.id == downloadedFileId.await() }
                    .collect { update ->
                        val local = update.file.local
                        val readyPath = update.file.readyPath()

                        if (readyPath != null) {
                            trySend(
                                TelegramDownloadEvent.Completed(readyPath, update.file.size)
                            )
                            close()
                        } else {
                            trySend(
                                TelegramDownloadEvent.Progress(
                                    local?.downloadedSize ?: 0,
                                    update.file.size.takeIf { it > 0 }
                                        ?: update.file.expectedSize
                                )
                            )
                        }
                    }
            }

            subscribed.await()
            val file: TdApi.File = remoteFile(remoteFileId)
            val fileId = file.id
            downloadedFileId.complete(fileId)
            claimFile(fileId)

            try {
                file.readyPath()?.let { path ->
                    trySend(TelegramDownloadEvent.Completed(path, file.size))
                    close()
                }

                if (!isClosedForSend) {
                    if (file.local?.isDownloadingCompleted == true) {
                        send<TdApi.Ok>(TdApi.DeleteFile(fileId))
                    }

                    val started: TdApi.File =
                        send(TdApi.DownloadFile(fileId, DOWNLOAD_PRIORITY, 0, 0, false))
                    started.readyPath()?.let { path ->
                        trySend(TelegramDownloadEvent.Completed(path, started.size))
                        close()
                    }
                }

                val resumer = launch {
                    while (true) {
                        delay(DOWNLOAD_RESUME_INTERVAL_MS)
                        val current = runCatching {
                            send<TdApi.File>(TdApi.GetFile(fileId))
                        }.getOrNull() ?: continue
                        if (current.local?.isDownloadingCompleted == true) break

                        if (current.local?.isDownloadingActive != true) {
                            SafeLog.w(
                                TAG,
                                "Download of file $fileId stalled at " +
                                        "${current.local?.downloadedSize ?: 0} of ${current.size}, restarting"
                            )
                            runCatching {
                                send<TdApi.File>(
                                    TdApi.DownloadFile(fileId, DOWNLOAD_PRIORITY, 0, 0, false)
                                )
                            }.onFailure { SafeLog.w(TAG, "Download restart of file $fileId failed", it) }
                        }
                    }
                }

                awaitClose {
                    resumer.cancel()
                    job.cancel()
                    client?.send(TdApi.CancelDownloadFile(fileId, true)) { }
                }
            } finally {
                releaseFile(fileId)
            }
        }.buffer(capacity = 64)

    override suspend fun fetchThumbnail(chatId: Long, messageId: Long): ByteArray? {
        val message = runCatching { send(TdApi.GetMessage(chatId, messageId)) }.getOrNull()
            ?: return null
        val content = message.content

        content.thumbnailFile()?.let { thumbnailFile ->
            val downloaded = runCatching {
                send(TdApi.DownloadFile(thumbnailFile.id, THUMBNAIL_PRIORITY, 0, 0, true))
            }.getOrNull()
            val path = downloaded?.local?.path?.takeIf { it.isNotEmpty() }
            if (path != null) {
                runCatching { File(path).readBytes() }.getOrNull()?.let { return it }
            }
        }

        return content.miniThumbnailData()
    }

    private suspend fun remoteFile(remoteFileId: String): TdApi.File = try {
        send(TdApi.GetRemoteFile(remoteFileId, TdApi.FileTypeDocument()))
    } catch (documentFailure: TelegramException) {
        try {
            send(TdApi.GetRemoteFile(remoteFileId, TdApi.FileTypePhoto()))
        } catch (_: TelegramException) {
            throw documentFailure
        }
    }

    override suspend fun resolveFile(remoteFileId: String): TelegramFileInfo =
        remoteFile(remoteFileId).toInfo()

    override suspend fun getFileInfo(fileId: Int): TelegramFileInfo =
        send(TdApi.GetFile(fileId)).toInfo()

    override suspend fun requestFileRange(fileId: Int, offset: Long, limit: Long) {
        send(TdApi.DownloadFile(fileId, STREAM_PRIORITY, offset, limit, false))
    }

    override suspend fun downloadedAhead(fileId: Int, offset: Long): Long =
        send(TdApi.GetFileDownloadedPrefixSize(fileId, offset)).size

    override suspend fun readFilePart(fileId: Int, offset: Long, count: Long): ByteArray =
        send(TdApi.ReadFilePart(fileId, offset, count)).data

    override suspend fun cancelFileDownload(fileId: Int) {
        send(TdApi.CancelDownloadFile(fileId, false))
    }

    override fun claimFile(fileId: Int) {
        activeClaims.merge(fileId, 1, Int::plus)
        claimCounts.merge(fileId, 1L, Long::plus)
    }

    override fun releaseFile(fileId: Int) {
        activeClaims.computeIfPresent(fileId) { _, count -> (count - 1).takeIf { it > 0 } }
    }

    override fun isFileClaimed(fileId: Int): Boolean = activeClaims.containsKey(fileId)

    override fun fileClaimCount(fileId: Int): Long = claimCounts[fileId] ?: 0

    override fun activeFileClaims(fileId: Int): Int = activeClaims[fileId] ?: 0

    override suspend fun clearDownloadedFiles() {
        if (client == null) {
            File(File(storagePaths.filesDir, "tdlib"), "files").deleteRecursively()
            return
        }

        send(TdApi.OptimizeStorage(0, 0, 0, 0, null, null, null, false, 0))
    }

    override suspend fun trimDownloadedFiles(maxBytes: Long) {
        send(
            TdApi.OptimizeStorage(
                maxBytes,
                Int.MAX_VALUE,
                Int.MAX_VALUE,
                TRIM_IMMUNITY_SECONDS,
                null,
                null,
                null,
                false,
                0
            )
        )
    }

    override suspend fun deleteLocalCopy(remoteFileId: String) {
        send(TdApi.DeleteFile(remoteFile(remoteFileId).id))
    }

    override fun fileUpdates(fileId: Int): Flow<TelegramFileInfo> =
        updates.filterIsInstance<TdApi.UpdateFile>()
            .filter { it.file.id == fileId }
            .map { it.file.toInfo() }

    /**
     * Search rather than getChatHistory: history answers from TDLib's cache, which on a fresh
     * session is nearly empty.
     */
    override suspend fun fetchDocuments(
        chatId: Long,
        fromMessageId: Long,
        limit: Int
    ): RemoteDocumentPage {
        if (fromMessageId == 0L) {
            runCatching { send<TdApi.Ok>(TdApi.OpenChat(chatId)) }
        }

        var found = searchMessages(chatId, fromMessageId, limit)
        var attempts = 0

        while (fromMessageId == 0L && found.messages.isEmpty() && attempts++ < HISTORY_RETRIES) {
            delay(HISTORY_RETRY_MS.milliseconds)
            found = searchMessages(chatId, fromMessageId, limit)
        }

        val documents = found.messages.mapNotNull { it.toRemoteDocument() }
        val oldest = found.messages.lastOrNull()?.id ?: 0L
        SafeLog.d(
            TAG,
            "Page from=$fromMessageId messages=${found.messages.size} " +
                    "mapped=${documents.size} next=$oldest"
        )

        return RemoteDocumentPage(
            documents = documents,
            nextFromMessageId = if (found.messages.isEmpty()) 0L else oldest
        )
    }

    override suspend fun searchDocuments(
        chatId: Long,
        query: String,
        limit: Int
    ): List<RemoteDocument> {
        val found = searchMessages(
            chatId = chatId,
            fromMessageId = 0L,
            limit = limit,
            query = query,
            filter = TdApi.SearchMessagesFilterDocument()
        )
        SafeLog.d(TAG, "Document search found ${found.messages.size}")

        return found.messages.mapNotNull { it.toRemoteDocument() }
    }

    private suspend fun searchMessages(
        chatId: Long,
        fromMessageId: Long,
        limit: Int,
        query: String = "",
        filter: TdApi.SearchMessagesFilter? = null
    ): TdApi.FoundChatMessages = send(
        TdApi.SearchChatMessages(
            chatId,
            null,
            query,
            null,
            fromMessageId,
            0,
            limit,
            filter
        )
    )

    override suspend fun getDocument(chatId: Long, messageId: Long): RemoteDocument? =
        runCatching { send(TdApi.GetMessage(chatId, messageId)).toRemoteDocument() }
            .getOrNull()

    override suspend fun editCaption(chatId: Long, messageId: Long, caption: String) {
        ownWrites.wroteCaption(messageId, caption)
        paced {
            send(
                TdApi.EditMessageCaption(
                    chatId,
                    messageId,
                    null,
                    TdApi.FormattedText(caption, emptyArray()),
                    false
                )
            )
        }
    }

    override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        ownWrites.deleted(messageIds)

        messageIds.chunked(DELETE_BATCH).forEach { batch ->
            paced { send(TdApi.DeleteMessages(chatId, batch.toLongArray(), true)) }
        }
    }

    override suspend fun forwardToSavedMessages(
        fromChatId: Long,
        messageIds: List<Long>
    ): ForwardBatchResult {
        val batch = messageIds.distinct().sorted()
        if (batch.isEmpty()) return ForwardBatchResult()
        require(batch.size <= FORWARD_BATCH) { "Forward batch exceeds $FORWARD_BATCH messages" }

        awaitAuthorized()
        val me: TdApi.User = send(TdApi.GetMe())
        val savedChat: TdApi.Chat = send(TdApi.CreatePrivateChat(me.id, false))
        val tracker = PendingForwards(FORWARD_TIMEOUT_MS)
        val subscribed = CompletableDeferred<Unit>()

        return coroutineScope {
            val collector = launch {
                updates.onSubscription { subscribed.complete(Unit) }.collect { update ->
                    when (update) {
                        is TdApi.UpdateMessageSendSucceeded ->
                            tracker.recordSuccess(update.oldMessageId)

                        is TdApi.UpdateMessageSendFailed -> {
                            val error = TelegramException.from(update.error.code, update.error.message)
                            SafeLog.w(TAG, "Forward send failed: ${error.code}")
                            tracker.recordFailure(update.oldMessageId, error.toAppError())
                        }
                    }
                }
            }

            try {
                subscribed.await()
                val sent: TdApi.Messages = paced {
                    send(
                        TdApi.ForwardMessages(
                            savedChat.id,
                            null,
                            fromChatId,
                            batch.toLongArray(),
                            ownSend(),
                            false,
                            false
                        )
                    )
                }

                classifyForwarded(batch, sent.messages, tracker)
            } finally {
                collector.cancel()
            }
        }
    }

    private suspend fun classifyForwarded(
        batch: List<Long>,
        messages: Array<TdApi.Message?>,
        tracker: PendingForwards
    ): ForwardBatchResult {
        val confirmed = mutableSetOf<Long>()
        val failed = mutableSetOf<Long>()
        val pending = mutableMapOf<Long, Long>()
        var error: AppError? = null

        batch.forEachIndexed { index, sourceId ->
            val message = messages.getOrNull(index)
            when (val state = message?.sendingState) {
                null -> if (message != null) confirmed += sourceId else failed += sourceId
                is TdApi.MessageSendingStateFailed -> {
                    failed += sourceId
                    if (error == null) {
                        error = TelegramException.from(state.error.code, state.error.message).toAppError()
                    }
                }
                else -> pending[message.id] = sourceId
            }
        }

        val awaited = tracker.await(pending)
        return ForwardBatchResult(
            confirmed = confirmed + awaited.confirmed,
            failed = failed + awaited.failed,
            unconfirmed = awaited.unconfirmed,
            error = error ?: awaited.error
        )
    }

    override fun messageChanges(chatId: Long): Flow<MessageChange> = updates.mapNotNull { update ->
        when (update) {
            is TdApi.UpdateNewMessage -> update.message
                .takeIf { it.chatId == chatId && it.sendingState == null }
                ?.takeUnless { ownWrites.isOwnContent(it.id, it.content.captionText()) }
                ?.let { MessageChange.Updated(it.id) }

            is TdApi.UpdateMessageContent ->
                if (update.chatId == chatId &&
                    !ownWrites.isOwnContent(update.messageId, update.newContent.captionText())
                ) {
                    MessageChange.Updated(update.messageId)
                } else {
                    null
                }

            is TdApi.UpdateDeleteMessages ->
                if (update.chatId == chatId && update.isPermanent && !update.fromCache) {
                    ownWrites.deletedElsewhere(update.messageIds.toList())
                        .takeIf { it.isNotEmpty() }
                        ?.let { MessageChange.Deleted(it) }
                } else {
                    null
                }

            else -> null
        }
    }

    override suspend fun openChat(chatId: Long) {
        send<TdApi.Ok>(TdApi.OpenChat(chatId))
    }

    override suspend fun closeChat(chatId: Long) {
        send<TdApi.Ok>(TdApi.CloseChat(chatId))
    }

    private fun TdApi.MessageContent.captionText(): String? = when (this) {
        is TdApi.MessageDocument -> caption?.text
        is TdApi.MessageAudio -> caption?.text
        is TdApi.MessageVideo -> caption?.text
        is TdApi.MessagePhoto -> caption?.text
        is TdApi.MessageAnimation -> caption?.text
        else -> null
    }

    /**
     * A flood wait applies to the whole account, so every message-creating call waits behind one
     * pacer.
     */
    private suspend fun <T> paced(block: suspend () -> T): T =
        pacer.paced { withRateLimitRetry(block) }

    private suspend fun <T> withRateLimitRetry(block: suspend () -> T): T {
        var attempt = 0

        while (true) {
            try {
                return block()
            } catch (e: TelegramException) {
                if (!e.isRateLimit || attempt++ >= RATE_LIMIT_RETRIES) throw e
                delay(
                    (((e.retryAfterSeconds
                        ?: RATE_LIMIT_FALLBACK_SECONDS) + 1) * 1000L).milliseconds
                )
            }
        }
    }

    private fun TdApi.File.toInfo(): TelegramFileInfo = TelegramFileInfo(
        fileId = id,
        sizeBytes = size.takeIf { it > 0 } ?: expectedSize,
        localPath = local?.path?.takeIf { it.isNotEmpty() },
        isDownloadingCompleted = local?.isDownloadingCompleted == true,
        isDownloadingActive = local?.isDownloadingActive == true,
        downloadOffset = local?.downloadOffset ?: 0,
        downloadedPrefixSize = local?.downloadedPrefixSize ?: 0,
        downloadedSize = local?.downloadedSize ?: 0
    )

    private fun TdApi.Message.toRemoteDocument(): RemoteDocument? = when (val body = content) {
        is TdApi.MessageDocument -> remoteDocument(
            file = body.document.document,
            fileName = body.document.fileName,
            mimeType = body.document.mimeType,
            caption = body.caption?.text.orEmpty(),
            miniThumbnail = body.document.minithumbnail?.data
        )

        is TdApi.MessageAudio -> remoteDocument(
            file = body.audio.audio,
            fileName = body.audio.fileName,
            mimeType = body.audio.mimeType,
            caption = body.caption?.text.orEmpty(),
            miniThumbnail = body.audio.albumCoverMinithumbnail?.data
        )

        is TdApi.MessageVideo -> remoteDocument(
            file = body.video.video,
            fileName = body.video.fileName,
            mimeType = body.video.mimeType,
            caption = body.caption?.text.orEmpty(),
            miniThumbnail = body.video.minithumbnail?.data
        )

        is TdApi.MessagePhoto -> body.photo.sizes.maxByOrNull { it.photo.size }?.let { size ->
            remoteDocument(
                file = size.photo,
                fileName = "photo_$id.jpg",
                mimeType = "image/jpeg",
                caption = body.caption?.text.orEmpty(),
                miniThumbnail = body.photo.minithumbnail?.data
            )
        }

        else -> null
    }

    private fun TdApi.Message.remoteDocument(
        file: TdApi.File,
        fileName: String,
        mimeType: String,
        caption: String,
        miniThumbnail: ByteArray?
    ): RemoteDocument? {
        val remote = file.remote ?: return null
        if (remote.id.isNullOrEmpty()) return null

        return RemoteDocument(
            chatId = chatId,
            messageId = id,
            remoteFileId = remote.id,
            uniqueFileId = remote.uniqueId,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = file.size,
            caption = caption,
            dateSeconds = date,
            miniThumbnail = miniThumbnail
        )
    }

    private fun TdApi.AuthenticationCodeType.toChannel(): CodeDeliveryChannel = when (this) {
        is TdApi.AuthenticationCodeTypeTelegramMessage -> CodeDeliveryChannel.TELEGRAM_APP
        is TdApi.AuthenticationCodeTypeSms -> CodeDeliveryChannel.SMS
        is TdApi.AuthenticationCodeTypeSmsWord -> CodeDeliveryChannel.SMS_WORD
        is TdApi.AuthenticationCodeTypeSmsPhrase -> CodeDeliveryChannel.SMS_PHRASE
        is TdApi.AuthenticationCodeTypeCall -> CodeDeliveryChannel.CALL
        is TdApi.AuthenticationCodeTypeFlashCall -> CodeDeliveryChannel.FLASH_CALL
        is TdApi.AuthenticationCodeTypeMissedCall -> CodeDeliveryChannel.MISSED_CALL
        is TdApi.AuthenticationCodeTypeFragment -> CodeDeliveryChannel.FRAGMENT
        is TdApi.AuthenticationCodeTypeFirebaseAndroid -> CodeDeliveryChannel.FIREBASE
        else -> CodeDeliveryChannel.OTHER
    }

    private fun TdApi.AuthenticationCodeType.codeLength(): Int? = when (this) {
        is TdApi.AuthenticationCodeTypeTelegramMessage -> length
        is TdApi.AuthenticationCodeTypeSms -> length
        is TdApi.AuthenticationCodeTypeCall -> length
        is TdApi.AuthenticationCodeTypeMissedCall -> length
        is TdApi.AuthenticationCodeTypeFragment -> length
        is TdApi.AuthenticationCodeTypeFirebaseAndroid -> length
        else -> null
    }

    companion object {
        private const val TAG = "DesktopTelegramClient"
        private const val CLIENT_WAIT_LIMIT_MS = 5_000
        private const val REQUEST_TIMEOUT_MS = 45_000L
        private const val PROXY_TEST_DC = 2
        private const val PROXY_NEEDS_CLIENT_CODE = 401
        private const val PROXY_TEST_TIMEOUT_SECONDS = 20.0
        private const val PROXY_READY_WAIT_MS = 10_000L
        private const val COPY_TIMEOUT_MS = 30_000L
        private const val CLIENT_WAIT_STEP_MS = 10L
        private const val DOWNLOAD_PRIORITY = 16
        const val DOWNLOAD_RESUME_INTERVAL_MS = 15_000L
        private const val THUMBNAIL_PRIORITY = 24
        private const val THUMBNAIL_EDGE = 320
        private const val DELETE_BATCH = 100
        private const val FORWARD_BATCH = 100
        private const val FORWARD_TIMEOUT_MS = 60_000L
        private const val RATE_LIMIT_RETRIES = 5
        private const val RATE_LIMIT_FALLBACK_SECONDS = 5
        private const val STREAM_PRIORITY = 32
        private const val TRIM_IMMUNITY_SECONDS = 600
        private val MARKER_SEPARATOR = System.lineSeparator()
        private const val DISCOVERY_ATTEMPTS = 8
        private const val DISCOVERY_RETRY_MS = 1_500L
        private const val AUTH_WAIT_MS = 30_000L
        private const val CHAT_SEARCH_LIMIT = 50
        private const val CHAT_LIST_SETTLE_MS = 150L
        private const val CHAT_LIST_PAGE = 100
        private const val CHAT_LIST_LIMIT = 100_000
        private const val MAX_CHAT_LIST_PAGES = 1_000
        private const val CHAT_LIST_UNFINISHED_CODE = 500
        private val INTERNAL_DOCUMENT_NAMES = listOf(
            "teledrive.folders.json",
            "teledrive.keybackup"
        )
        private const val HISTORY_RETRIES = 3
        private const val HISTORY_RETRY_MS = 400L
        private const val PHOTO_PRIORITY = 16
        private const val PHOTO_UPDATE_WAIT_MS = 15_000L
        private const val PHOTO_UPDATE_POLL_MS = 500L
        private const val MAX_LABEL_LENGTH = 48
        private const val STORAGE_CHAT_TITLE = "TeleDrive"
        private const val WRONG_DATABASE_KEY_CODE = 401
        private const val SESSION_IN_USE = "already in use"
        private const val CLOSE_WAIT_LIMIT_MS = 5_000L
        private const val PREVIEW_PRIORITY = 1
        const val STORAGE_CHAT_MARKER = "#teledrive-storage"
    }
}

/**
 * TDLib keeps reporting a completed copy after its cache file is removed, so the bytes must still
 * be on disk.
 */
private fun TdApi.File.readyPath(): String? {
    val local = this.local ?: return null
    if (!local.isDownloadingCompleted) return null
    val path = local.path
    if (path.isNullOrEmpty()) return null
    return path.takeIf { File(it).exists() }
}
