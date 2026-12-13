package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.core.proxy.ProxyProbe
import com.drdisagree.teledrive.core.proxy.ProxyProbeResult
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.telegram.TelegramProxy
import com.drdisagree.teledrive.data.local.dao.ProxyDao
import com.drdisagree.teledrive.data.local.entity.ProxyEntity
import com.drdisagree.teledrive.domain.model.ProxyServer
import com.drdisagree.teledrive.domain.repository.ProxyRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Kept here, not in TDLib: an auth reset deletes the session database along with the only working
 * route.
 */
class ProxyRepositoryImpl(
    private val proxyDao: ProxyDao,
    private val settingsRepository: SettingsRepository,
    private val telegramClient: TelegramClient,
    private val proxyProbe: ProxyProbe,
    private val credentialCipher: CredentialCipher
) : ProxyRepository {

    init {
        // Rows saved before credentials were sealed hold plaintext. Rewrite them in place;
        // reads treat an unprefixed value as legacy plaintext until this sweep reaches it.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { migrateLegacyCredentials() }
                .onFailure { SafeLog.w(TAG, "Could not migrate saved proxy credentials", it) }
        }
    }

    private suspend fun migrateLegacyCredentials() {
        proxyDao.all().forEach { entity ->
            val migrated = entity.copy(
                username = entity.username?.let(::sealLegacy),
                password = entity.password?.let(::sealLegacy),
                secret = entity.secret?.let(::sealLegacy)
            )
            // Re-read before writing so a save that landed during the sweep is not clobbered.
            if (migrated != entity && proxyDao.byId(entity.id) == entity) {
                proxyDao.upsert(migrated)
            }
        }
    }

    private fun sealLegacy(value: String): String =
        if (value.startsWith(SEALED_PREFIX)) value else seal(value)

    private fun seal(value: String): String =
        SEALED_PREFIX + Base64.encode(credentialCipher.encrypt(value.encodeToByteArray()))

    private fun unseal(value: String?): String? {
        if (value == null) return null
        if (!value.startsWith(SEALED_PREFIX)) return value
        return runCatching {
            credentialCipher.decrypt(Base64.decode(value.removePrefix(SEALED_PREFIX)))
                .decodeToString()
        }.onFailure {
            SafeLog.w(TAG, "Could not decrypt a saved proxy credential", it)
        }.getOrNull()
    }

    override fun observeProxies(): Flow<List<ProxyServer>> = combine(
        proxyDao.observeAll(),
        settingsRepository.preferences.map { it.activeProxyId }
    ) { proxies, activeId ->
        proxies.map { it.toDomain(isActive = it.id == activeId) }
    }

    override suspend fun save(proxy: ProxyServer): AppResult<Unit> {
        proxyDao.upsert(proxy.toEntity())
        val prefs = settingsRepository.preferences.first()
        if (prefs.activeProxyId.isBlank()) {
            settingsRepository.update { it.copy(activeProxyId = proxy.id) }
        }
        return applyAndReport()
    }

    override suspend fun delete(id: String): AppResult<Unit> {
        proxyDao.delete(id)
        val prefs = settingsRepository.preferences.first()
        if (prefs.activeProxyId == id) {
            val fallback = proxyDao.all().firstOrNull()
            settingsRepository.update {
                it.copy(
                    activeProxyId = fallback?.id.orEmpty(),
                    proxyEnabled = it.proxyEnabled && fallback != null
                )
            }
        }
        return applyAndReport()
    }

    override suspend fun select(id: String): AppResult<Unit> {
        settingsRepository.update { it.copy(activeProxyId = id) }
        return applyAndReport()
    }

    override suspend fun setEnabled(enabled: Boolean): AppResult<Unit> {
        if (enabled && proxyDao.all().isEmpty()) {
            return AppResult.Failure(
                AppError.NotFound
            )
        }
        settingsRepository.update { it.copy(proxyEnabled = enabled) }
        return applyAndReport()
    }

    override suspend fun rotate(): AppResult<Boolean> {
        val saved = proxyDao.all()
        if (saved.size < 2) return AppResult.Success(false)
        val activeId = settingsRepository.preferences.first().activeProxyId
        val current = saved.indexOfFirst { it.id == activeId }
        val next = saved[(current + 1).mod(saved.size)]
        SafeLog.d(TAG, "Switching to the next saved proxy")
        return when (val result = select(next.id)) {
            is AppResult.Success -> AppResult.Success(true)
            is AppResult.Failure -> result
        }
    }

    override suspend fun applyActive() {
        runCatching { telegramClient.applyProxy(activeProxy()) }
            .onFailure { SafeLog.w(TAG, "Could not apply the proxy", it) }
    }

    override suspend fun test(proxy: ProxyServer): AppResult<ProxyProbeResult> = try {
        telegramClient.testProxy(proxy.toTelegram())
        AppResult.Success(ProxyProbeResult.ANSWERED)
    } catch (e: TelegramException) {
        if (e.code == UNAUTHORIZED) {
            probe(proxy)
        } else {
            SafeLog.w(TAG, "Proxy test failed", e)
            AppResult.Failure(AppError.TelegramError(e.code, e.message))
        }
    }

    private suspend fun probe(proxy: ProxyServer): AppResult<ProxyProbeResult> {
        val result = proxyProbe.probe(proxy.toTelegram())
        return if (result == ProxyProbeResult.UNREACHABLE) {
            AppResult.Failure(AppError.NetworkUnavailable)
        } else {
            AppResult.Success(result)
        }
    }

    @Volatile
    private var appliedProxy: TelegramProxy? = null

    private suspend fun activeProxy(): TelegramProxy? {
        val prefs = settingsRepository.preferences.first()
        if (!prefs.proxyEnabled) return null
        val entity = prefs.activeProxyId.takeIf { it.isNotBlank() }?.let { proxyDao.byId(it) }
        return entity?.toDomain(isActive = true)?.toTelegram()
    }

    private suspend fun applyAndReport(): AppResult<Unit> = try {
        val target = activeProxy()
        telegramClient.applyProxy(target)
        if (target != appliedProxy) {
            appliedProxy = target
            telegramClient.reconnect()
        }
        AppResult.Success(Unit)
    } catch (e: TelegramException) {
        AppResult.Failure(
            AppError.TelegramError(e.code, e.message)
        )
    }

    private fun ProxyEntity.toDomain(isActive: Boolean) = ProxyServer(
        id = id,
        label = label,
        type = type,
        host = host,
        port = port,
        username = unseal(username),
        password = unseal(password),
        secret = unseal(secret),
        isActive = isActive
    )

    private fun ProxyServer.toEntity() = ProxyEntity(
        id = id,
        label = label,
        type = type,
        host = host,
        port = port,
        username = username?.takeIf { it.isNotBlank() }?.let(::seal),
        password = password?.takeIf { it.isNotBlank() }?.let(::seal),
        secret = secret?.takeIf { it.isNotBlank() }?.let(::seal),
        addedAt = System.currentTimeMillis()
    )

    private fun ProxyServer.toTelegram() = TelegramProxy(
        type = type,
        host = host,
        port = port,
        username = username,
        password = password,
        secret = secret
    )

    private companion object {
        const val TAG = "ProxyRepository"
        const val UNAUTHORIZED = 401
        const val SEALED_PREFIX = "enc:v1:"
    }
}
