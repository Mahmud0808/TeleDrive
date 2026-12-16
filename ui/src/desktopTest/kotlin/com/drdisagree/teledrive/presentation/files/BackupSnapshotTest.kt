package com.drdisagree.teledrive.presentation.files

import com.drdisagree.teledrive.data.local.dao.BranchBackup
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.Exclusion
import com.drdisagree.teledrive.domain.model.ExclusionType
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSnapshotTest {
    @Test
    fun `only eligible pending entries count and folder paths respect boundaries`() {
        val rule = Exclusion("r", ExclusionType.FOLDER_PATH, "/Private", true, 0L)
        val rows = listOf(
            BranchBackup("a", "1", "/Private/sub/a", "image/jpeg", 1, BackupState.NONE),
            BranchBackup("a", "2", "/Private2/a", "image/jpeg", 1, BackupState.NONE),
            BranchBackup("a", "3", "/Other/a", "image/jpeg", 1, BackupState.QUEUED),
            BranchBackup("b", "4", "/Private/b", "image/jpeg", 1, BackupState.NONE),
            BranchBackup("c", null, null, null, null, null)
        )
        val result = backupSnapshot(1, rows, listOf(rule)).folders
        assertEquals(BranchStatus(Marker.PENDING, 1), result["a"])
        assertEquals(Marker.EXCLUDED, result["b"]?.marker)
        assertEquals(Marker.DONE, result["c"]?.marker)
        assertEquals(2, backupSnapshot(1, rows, emptyList()).folders["a"]?.count)
    }
}
