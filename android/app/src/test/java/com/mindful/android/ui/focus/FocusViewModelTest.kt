package com.mindful.android.ui.focus

import com.mindful.android.data.local.FakeFocusDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.repository.FocusRepository
import com.mindful.android.data.repository.FocusServiceTarget
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.FocusSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusViewModelTest {

    @Test
    fun focusLifecycle_configuresProfileStartsSessionUpdatesReflectionAndCompletes() {
        val serviceCalls = mutableListOf<String>()
        val repo = FocusRepository(
            focusDao = FakeFocusDao(),
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : FocusServiceTarget {
                override fun updateFocusSession(session: FocusSession) {
                    serviceCalls.add("update:${session.distractingApps.size}")
                }

                override fun giveUpOrFinishFocusSession(isSessionSuccessful: Boolean) {
                    serviceCalls.add("finish:$isSessionSuccessful")
                }
            },
        )

        val vm = FocusViewModel(repository = repo, runImmediately = true)

        vm.setSessionType(SessionType.WORK)
        vm.setSessionDurationSec(1200)
        vm.setShouldStartDnd(true)
        vm.setEnforceSession(true)
        vm.toggleDistractingApp("com.youtube")

        assertEquals(SessionType.WORK, vm.uiState.value.focusMode.sessionType)
        assertEquals(1200, vm.uiState.value.profile.sessionDurationSec)
        assertTrue(vm.uiState.value.profile.enforceSession)
        assertEquals(listOf("com.youtube"), vm.uiState.value.profile.distractingApps)

        vm.startSession(nowMs = 50_000L)
        assertNotNull(vm.uiState.value.activeSession)
        assertEquals(listOf("update:1"), serviceCalls)

        vm.toggleDistractingApp("com.instagram")
        assertEquals(listOf("update:1", "update:2"), serviceCalls)

        vm.updateReflection("Shipped focus module")
        assertEquals("Shipped focus module", vm.uiState.value.activeSession?.reflection)

        vm.finishOrGiveUpSession(isSuccessful = true, nowMs = 50_000L + 1_200_000L)
        assertNull(vm.uiState.value.activeSession)
        assertEquals(1, vm.uiState.value.successfulCount)
        assertEquals(1200, vm.uiState.value.lifetimeDurationSec)
        assertEquals(1, vm.uiState.value.focusMode.currentStreak)
        assertEquals(SessionState.SUCCESSFUL, vm.uiState.value.recentSessions.first().state)
        assertEquals("finish:true", serviceCalls.last())
    }
}
