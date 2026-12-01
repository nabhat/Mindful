package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeFocusDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.FocusSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FocusRepositoryTest {

    private lateinit var focusDao: FakeFocusDao
    private val startedOrUpdatedSessions = mutableListOf<FocusSession>()
    private val finishedSuccessFlags = mutableListOf<Boolean>()
    private lateinit var repository: FocusRepository

    @Before
    fun setUp() {
        focusDao = FakeFocusDao()
        startedOrUpdatedSessions.clear()
        finishedSuccessFlags.clear()

        val target = object : FocusServiceTarget {
            override fun updateFocusSession(session: FocusSession) {
                startedOrUpdatedSessions.add(session)
            }

            override fun giveUpOrFinishFocusSession(isSessionSuccessful: Boolean) {
                finishedSuccessFlags.add(isSessionSuccessful)
            }
        }

        repository = FocusRepository(
            focusDao = focusDao,
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = target,
        )
    }

    @Test
    fun startAndCompleteSession_persistsSessionUpdatesStatsAndIncrementsStreak() {
        assertNull(repository.startSession(nowMs = 10_000L))

        val profile = repository.loadProfile(SessionType.PROGRAMMING).copy(
            sessionDurationSec = 1500,
            shouldStartDnd = true,
            distractingApps = listOf("com.youtube", "com.reddit.frontpage"),
        )
        repository.saveFocusMode(repository.loadFocusMode().copy(sessionType = SessionType.PROGRAMMING))
        repository.saveProfile(profile)

        val active = repository.startSession(nowMs = 10_000L)
        assertNotNull(active)
        assertEquals(SessionState.ACTIVE, active?.state)
        assertEquals(1, startedOrUpdatedSessions.size)
        assertEquals(setOf("com.youtube", "com.reddit.frontpage"), startedOrUpdatedSessions.first().distractingApps)

        repository.updateSessionReflection(active!!.id, "Finished unit tests")
        assertEquals("Finished unit tests", focusDao.fetchSessionById(active.id)?.reflection)

        val completed = repository.finishOrGiveUpSession(
            session = focusDao.fetchSessionById(active.id)!!,
            isSuccessful = true,
            nowMs = 10_000L + 1_500_000L,
        )

        assertEquals(SessionState.SUCCESSFUL, completed.state)
        assertEquals(1500, completed.durationSecs)
        assertEquals(listOf(true), finishedSuccessFlags)
        assertNull(focusDao.fetchLastActiveSession())
        assertEquals(1, focusDao.countByState(SessionState.SUCCESSFUL))
        assertEquals(1500, focusDao.sumCompletedDurationSec())
        assertEquals(1, repository.loadFocusMode().currentStreak)
        assertEquals(1, repository.loadFocusMode().longestStreak)
    }

    @Test
    fun giveUpSession_marksFailedWithoutIncrementingStreak() {
        val profile = repository.loadProfile(SessionType.STUDY).copy(
            sessionDurationSec = 1800,
            distractingApps = listOf("com.instagram"),
        )
        repository.saveProfile(profile)

        val active = repository.startSession(nowMs = 100_000L)!!
        val failed = repository.finishOrGiveUpSession(
            session = active,
            isSuccessful = false,
            nowMs = 100_000L + 300_000L,
        )

        assertEquals(SessionState.FAILED, failed.state)
        assertEquals(300, failed.durationSecs)
        assertEquals(listOf(false), finishedSuccessFlags)
        assertEquals(1, focusDao.countByState(SessionState.FAILED))
        assertEquals(0, repository.loadFocusMode().currentStreak)
        assertTrue(startedOrUpdatedSessions.isNotEmpty())
        assertFalse(finishedSuccessFlags.first())
    }
}
