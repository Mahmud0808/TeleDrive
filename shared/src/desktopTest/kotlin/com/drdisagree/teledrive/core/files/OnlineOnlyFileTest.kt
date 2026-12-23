package com.drdisagree.teledrive.core.files

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OnlineOnlyFileTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `cloud placeholders are online only`() {
        assertTrue(OnlineOnlyFile.isOnlineOnly(RECALL_ON_DATA_ACCESS))
        assertTrue(OnlineOnlyFile.isOnlineOnly(RECALL_ON_OPEN))
        assertTrue(OnlineOnlyFile.isOnlineOnly(OFFLINE))
    }

    @Test
    fun `files kept on the device are not online only`() {
        assertFalse(OnlineOnlyFile.isOnlineOnly(ARCHIVE))
        assertFalse(OnlineOnlyFile.isOnlineOnly(PINNED))
        assertFalse(OnlineOnlyFile.isOnlineOnly(UNPINNED))
    }

    @Test
    fun `an ordinary or missing file is not reported`() {
        assertFalse(OnlineOnlyFile.isUnreadable(folder.newFile("photo.png")))
        assertFalse(OnlineOnlyFile.isUnreadable(File(folder.root, "missing.png")))
    }

    private companion object {
        const val ARCHIVE = 0x20
        const val OFFLINE = 0x1020
        const val RECALL_ON_OPEN = 0x40020
        const val PINNED = 0x80020
        const val UNPINNED = 0x100020
        const val RECALL_ON_DATA_ACCESS = 0x400020
    }
}
