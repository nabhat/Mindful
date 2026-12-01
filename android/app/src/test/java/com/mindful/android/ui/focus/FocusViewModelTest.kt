package com.mindful.android.ui.focus

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.repository.FocusRepository
import com.mindful.android.data.repository.FocusServiceTarget
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.FocusSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FocusViewModelTest {

    private lateinit var db: MindfulDatabase
    private val serviceCalls = mutableListOf<String>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MindfulDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun focusLifecycle_configuresProfileStartsSessionUpdatesReflectionAndCompletes() {
        val repo = FocusRepository(
            focusDao = db.focusDao(),
            uniqueConfigDao = db.uniqueConfigDao(),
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

        // Adding another distracting app mid-session syncs service immediately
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
