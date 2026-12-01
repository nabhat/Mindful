package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.FocusDao
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.FocusModeEntity
import com.mindful.android.data.local.entities.FocusProfileEntity
import com.mindful.android.data.local.entities.FocusSessionEntity
import com.mindful.android.domain.focus.FocusStreakPlanner
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.FocusSession

interface FocusServiceTarget {
    fun updateFocusSession(session: FocusSession)
    fun giveUpOrFinishFocusSession(isSessionSuccessful: Boolean)
}

class ControllerFocusServiceTarget(
    private val controller: MindfulCoreController,
) : FocusServiceTarget {
    override fun updateFocusSession(session: FocusSession) =
        controller.updateFocusSession(session)

    override fun giveUpOrFinishFocusSession(isSessionSuccessful: Boolean) =
        controller.giveUpOrFinishFocusSession(isSessionSuccessful)
}

data class FocusStatsSummary(
    val successfulCount: Int = 0,
    val failedCount: Int = 0,
    val lifetimeDurationSec: Int = 0,
    val recentSessions: List<FocusSessionEntity> = emptyList(),
)

/**
 * Coordinates Focus Mode config, per-type profiles, active session lifecycle, streaks, and stats.
 */
class FocusRepository(
    private val focusDao: FocusDao,
    private val uniqueConfigDao: UniqueConfigDao,
    private val serviceTarget: FocusServiceTarget,
) {
    fun loadFocusMode(): FocusModeEntity =
        uniqueConfigDao.loadFocusMode() ?: FocusModeEntity()

    fun saveFocusMode(mode: FocusModeEntity) {
        uniqueConfigDao.saveFocusMode(mode)
    }

    fun loadProfile(sessionType: SessionType): FocusProfileEntity =
        focusDao.fetchProfile(sessionType) ?: FocusProfileEntity(sessionType = sessionType)

    fun saveProfile(profile: FocusProfileEntity) {
        focusDao.upsertProfile(profile)
    }

    fun loadActiveSession(): FocusSessionEntity? =
        focusDao.fetchLastActiveSession()

    fun syncActiveSessionToService(
        session: FocusSessionEntity,
        profile: FocusProfileEntity,
    ) {
        serviceTarget.updateFocusSession(
            FocusSession(
                toggleDnd = profile.shouldStartDnd,
                startTimeMsEpoch = session.startDateTimeMs,
                durationSecs = session.durationSecs,
                distractingApps = profile.distractingApps.toSet(),
            )
        )
    }

    fun startSession(nowMs: Long = System.currentTimeMillis()): FocusSessionEntity? {
        val mode = loadFocusMode()
        val profile = loadProfile(mode.sessionType)
        if (profile.distractingApps.isEmpty()) return null

        val insertedId = focusDao.insertSession(
            FocusSessionEntity(
                type = mode.sessionType,
                state = SessionState.ACTIVE,
                startDateTimeMs = nowMs,
                durationSecs = profile.sessionDurationSec,
            )
        ).toInt()

        val active = focusDao.fetchSessionById(insertedId) ?: return null
        syncActiveSessionToService(active, profile)
        return active
    }

    fun updateSessionReflection(sessionId: Int, reflection: String) {
        val existing = focusDao.fetchSessionById(sessionId) ?: return
        focusDao.updateSession(existing.copy(reflection = reflection))
    }

    fun finishOrGiveUpSession(
        session: FocusSessionEntity,
        isSuccessful: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): FocusSessionEntity {
        val validDuration = FocusStreakPlanner.computeCompletedDurationSec(
            plannedDurationSecs = session.durationSecs,
            startMs = session.startDateTimeMs,
            endMs = nowMs,
        )
        val updated = session.copy(
            state = if (isSuccessful) SessionState.SUCCESSFUL else SessionState.FAILED,
            durationSecs = validDuration,
        )
        focusDao.updateSession(updated)
        serviceTarget.giveUpOrFinishFocusSession(isSuccessful)

        if (isSuccessful) {
            syncStreak(shouldIncrement = true, nowMs = nowMs)
        }
        return updated
    }

    fun syncStreak(
        shouldIncrement: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): FocusModeEntity {
        val mode = loadFocusMode()
        val evaluation = FocusStreakPlanner.evaluateStreak(
            currentStreak = mode.currentStreak,
            longestStreak = mode.longestStreak,
            lastUpdatedMs = mode.lastTimeStreakUpdatedMs,
            nowMs = nowMs,
            shouldIncrement = shouldIncrement,
        )
        if (!evaluation.didChange) return mode

        val updated = mode.copy(
            currentStreak = evaluation.currentStreak,
            longestStreak = evaluation.longestStreak,
            lastTimeStreakUpdatedMs = evaluation.lastUpdatedMs,
        )
        saveFocusMode(updated)
        return updated
    }

    fun loadStats(nowMs: Long = System.currentTimeMillis()): FocusStatsSummary {
        val thirtyDaysAgo = nowMs - 30L * 24L * 60L * 60L * 1000L
        return FocusStatsSummary(
            successfulCount = focusDao.countByState(SessionState.SUCCESSFUL),
            failedCount = focusDao.countByState(SessionState.FAILED),
            lifetimeDurationSec = focusDao.sumCompletedDurationSec(),
            recentSessions = focusDao.fetchSessionsInRange(thirtyDaysAgo, nowMs),
        )
    }
}
