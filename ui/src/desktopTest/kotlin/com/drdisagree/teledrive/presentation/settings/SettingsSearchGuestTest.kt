package com.drdisagree.teledrive.presentation.settings

import com.drdisagree.teledrive.domain.model.DriveAccess
import com.drdisagree.teledrive.domain.model.DriveChannel
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.presentation.platform.PlatformCapabilities
import com.drdisagree.teledrive.testing.FakeCapabilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchGuestTest {

    private val capabilities = object : PlatformCapabilities by FakeCapabilities(usesPointerSelection = false) {
        override val supportsAutoBackup = true
    }

    @Test
    fun `a view only drive leaves out backup and owner settings`() {
        val found = search(DriveAccess.VIEW)

        assertTrue(SettingsSectionType.BACKUP !in found.sections)
        assertTrue(found.entries.none { it.section == SettingsSectionType.BACKUP })
        assertEquals(emptySet<SettingsSearchEntry>(), found.entries.intersect(OWNER_ONLY))
    }

    @Test
    fun `an editor finds backup but not owner settings`() {
        val found = search(DriveAccess.EDIT)

        assertTrue(SettingsSectionType.BACKUP in found.sections)
        assertEquals(emptySet<SettingsSearchEntry>(), found.entries.intersect(OWNER_ONLY))
    }

    @Test
    fun `an owner finds everything`() {
        val found = search(DriveAccess.OWNER)

        assertTrue(SettingsSectionType.BACKUP in found.sections)
        assertEquals(OWNER_ONLY, found.entries.intersect(OWNER_ONLY))
    }

    private fun search(access: DriveAccess): SettingsSearchMatches {
        val canEdit = access != DriveAccess.VIEW
        val context = SettingsSearchContext(
            preferences = UserPreferences(),
            capabilities = capabilities,
            canEdit = canEdit,
            currentDrive = drive.copy(access = access, canEdit = canEdit),
            downloadLocationConfigurable = false,
            revealsDebugLog = false,
            hasLauncherIconOptions = false,
            liquidGlassSupported = false,
            requestablePermissions = emptySet(),
            notificationsGranted = true
        )

        return filterSettings(ANY, context) { ANY }
    }

    private val drive = DriveChannel(
        chatId = 1L,
        title = "TeleDrive Family",
        fileCount = 0,
        remoteFileCount = 0,
        storedBytes = 0L,
        backupFolders = emptySet(),
        encryptUploads = true,
        keyReady = true,
        photoPath = null,
        isActive = true,
        isIndexed = true,
        lastOpenedAt = 0L
    )

    private companion object {
        const val ANY = "any"
        val OWNER_ONLY = setOf(SettingsSearchEntry.ENCRYPT_UPLOADS, SettingsSearchEntry.CHANGE_PASSPHRASE)
    }
}
