package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.core.dispatchers.DefaultDispatcherProvider
import com.drdisagree.teledrive.core.proxy.ProxyProbe
import com.drdisagree.teledrive.core.telegram.TelegramCredentials
import com.drdisagree.teledrive.core.telegram.TelegramProxyType
import com.drdisagree.teledrive.data.local.dao.ProxyDao
import com.drdisagree.teledrive.data.local.entity.ProxyEntity
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyRepositoryTest {

    private val dao = FakeProxyDao()
    private val cipher = object : CredentialCipher {
        override fun encrypt(plaintext: ByteArray): ByteArray =
            plaintext.map { (it + 1).toByte() }.toByteArray()

        override fun decrypt(ciphertext: ByteArray): ByteArray =
            ciphertext.map { (it - 1).toByte() }.toByteArray()
    }

    private fun repository() = ProxyRepositoryImpl(
        proxyDao = dao,
        settingsRepository = FakeSettingsRepository(),
        telegramClient = FakeTelegram(),
        proxyProbe = ProxyProbe(DefaultDispatcherProvider()),
        credentialCipher = cipher
    )

    @Test
    fun `legacy plaintext credentials are sealed in place and still read back`() = runBlocking {
        dao.rows += ProxyEntity(
            id = "p1",
            label = "Proxy",
            type = TelegramProxyType.SOCKS5,
            host = "proxy.example",
            port = 1080,
            username = "user",
            password = "hunter2",
            secret = "s3cret",
            addedAt = 1L
        )

        val repository = repository()

        withTimeout(5_000) {
            while (dao.rows.single().password?.startsWith("enc:v1:") != true) delay(10)
        }

        val stored = dao.rows.single()
        assertTrue(stored.username!!.startsWith("enc:v1:"))
        assertTrue(stored.secret!!.startsWith("enc:v1:"))

        val observed = repository.observeProxies().first().single()
        assertEquals("user", observed.username)
        assertEquals("hunter2", observed.password)
        assertEquals("s3cret", observed.secret)
    }

    @Test
    fun `thumbnail encryption defaults on`() {
        assertTrue(UserPreferences().encryptThumbnails)
    }

    private class FakeProxyDao : ProxyDao {
        val rows = mutableListOf<ProxyEntity>()
        private val flow = MutableStateFlow<List<ProxyEntity>>(emptyList())

        override suspend fun upsert(proxy: ProxyEntity) {
            rows.removeAll { it.id == proxy.id }
            rows += proxy
            flow.value = rows.toList()
        }

        override fun observeAll(): Flow<List<ProxyEntity>> {
            flow.value = rows.toList()
            return flow
        }

        override suspend fun all(): List<ProxyEntity> = rows.toList()

        override suspend fun byId(id: String): ProxyEntity? = rows.firstOrNull { it.id == id }

        override suspend fun delete(id: String) {
            rows.removeAll { it.id == id }
            flow.value = rows.toList()
        }
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state

        override suspend fun update(transform: (UserPreferences) -> UserPreferences) {
            state.value = transform(state.value)
        }

        override suspend fun getTelegramCredentials(): TelegramCredentials? = null
        override suspend fun setTelegramCredentials(credentials: TelegramCredentials) = Unit
        override suspend fun hasStoredTelegramCredentials(): Boolean = false
        override suspend fun clearTelegramCredentials() = Unit
    }
}
