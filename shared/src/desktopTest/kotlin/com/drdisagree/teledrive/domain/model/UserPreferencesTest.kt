package com.drdisagree.teledrive.domain.model

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.data.repository.SettingsRepositoryImpl
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesTest {

    private val dir = Files.createTempDirectory("teledrive-prefs-").toFile()

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun `autoplay media defaults off and round trips through settings repository`() = runBlocking {
        val file = File(dir, "settings.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        try {
            val firstRepo = repository(file, firstScope)
            assertFalse(firstRepo.preferences.first().autoplayMedia)

            firstRepo.update { it.copy(autoplayMedia = true) }
            assertTrue(firstRepo.preferences.first().autoplayMedia)
            firstScope.cancel()

            val secondRepo = repository(file, secondScope)
            assertTrue(secondRepo.preferences.first().autoplayMedia)

            secondRepo.update { it.copy(autoplayMedia = false) }
            assertFalse(secondRepo.preferences.first().autoplayMedia)
        } finally {
            firstScope.cancel()
            secondScope.cancel()
        }
    }

    private fun repository(file: File, scope: CoroutineScope): SettingsRepositoryImpl {
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            scope = scope,
            produceFile = { file.toOkioPath() }
        )
        return SettingsRepositoryImpl(dataStore, NoopCipher)
    }

    private object NoopCipher : CredentialCipher {
        override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
        override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
    }
}
