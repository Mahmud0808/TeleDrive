package com.drdisagree.teledrive.core.work

import com.drdisagree.teledrive.core.files.FreeUpSpaceWorker
import com.drdisagree.teledrive.core.transfer.TransferQueueWorker
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpeditedWorkersTest {

    @Test
    fun `expedited workers bring the notification Android 11 and older ask for`() {
        val expedited = listOf(FreeUpSpaceWorker::class.java, TransferQueueWorker::class.java)

        expedited.forEach { worker ->
            assertTrue(
                worker.simpleName,
                worker.declaredMethods.any { it.name == "getForegroundInfo" }
            )
        }
    }
}
