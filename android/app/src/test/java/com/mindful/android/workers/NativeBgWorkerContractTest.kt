package com.mindful.android.workers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeBgWorkerContractTest {

    @Test
    fun resolveTask_mapsKnownTaskIdsAndRejectsUnknown() {
        assertEquals(
            NativeBgTask.BOOT_OR_APP_UPDATE,
            NativeBgTask.fromId(NativeBgExecutionWorker.TASK_BOOT_OR_APP_UPDATE)
        )
        assertEquals(
            NativeBgTask.MIDNIGHT_RESET,
            NativeBgTask.fromId(NativeBgExecutionWorker.TASK_MIDNIGHT_RESET)
        )
        assertNull(NativeBgTask.fromId("unknownTask"))
        assertNull(NativeBgTask.fromId(null))
    }
}
