package com.mindful.android.ui.focus

import com.mindful.android.data.local.entities.FocusModeEntity
import com.mindful.android.data.local.entities.FocusProfileEntity
import com.mindful.android.data.local.entities.FocusSessionEntity
import com.mindful.android.data.repository.FocusRepository
import com.mindful.android.enums.SessionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class FocusUiState(
    val isLoading: Boolean = true,
    val focusMode: FocusModeEntity = FocusModeEntity(),
    val profile: FocusProfileEntity = FocusProfileEntity(sessionType = SessionType.STUDY),
    val activeSession: FocusSessionEntity? = null,
    val elapsedTimeSec: Int = 0,
    val successfulCount: Int = 0,
    val failedCount: Int = 0,
    val lifetimeDurationSec: Int = 0,
    val recentSessions: List<FocusSessionEntity> = emptyList(),
)

class FocusViewModel(
    private val repository: FocusRepository,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val tickerExecutor = Executors.newSingleThreadScheduledExecutor()
    private var tickerFuture: ScheduledFuture<*>? = null

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh(nowMs: Long = System.currentTimeMillis()) {
        execute {
            val mode = repository.syncStreak(shouldIncrement = false, nowMs = nowMs)
            val profile = repository.loadProfile(mode.sessionType)
            val active = repository.loadActiveSession()
            val stats = repository.loadStats(nowMs)

            if (active != null && active.durationSecs > 0 &&
                ((nowMs - active.startDateTimeMs) / 1000L) >= active.durationSecs
            ) {
                repository.finishOrGiveUpSession(active, isSuccessful = true, nowMs = nowMs)
                val updatedMode = repository.loadFocusMode()
                val updatedStats = repository.loadStats(nowMs)
                _uiState.update {
                    FocusUiState(
                        isLoading = false,
                        focusMode = updatedMode,
                        profile = profile,
                        activeSession = null,
                        elapsedTimeSec = 0,
                        successfulCount = updatedStats.successfulCount,
                        failedCount = updatedStats.failedCount,
                        lifetimeDurationSec = updatedStats.lifetimeDurationSec,
                        recentSessions = updatedStats.recentSessions,
                    )
                }
                return@execute
            }

            val elapsedSec = active?.let {
                max(0, ((nowMs - it.startDateTimeMs) / 1000L).toInt())
            } ?: 0

            _uiState.update {
                FocusUiState(
                    isLoading = false,
                    focusMode = mode,
                    profile = profile,
                    activeSession = active,
                    elapsedTimeSec = elapsedSec,
                    successfulCount = stats.successfulCount,
                    failedCount = stats.failedCount,
                    lifetimeDurationSec = stats.lifetimeDurationSec,
                    recentSessions = stats.recentSessions,
                )
            }

            if (active != null && !runImmediately) {
                repository.syncActiveSessionToService(active, profile)
                startTicker(active)
            }
        }
    }

    fun setSessionType(type: SessionType) {
        execute {
            val updatedMode = _uiState.value.focusMode.copy(sessionType = type)
            repository.saveFocusMode(updatedMode)
            val profile = repository.loadProfile(type)
            _uiState.update {
                it.copy(focusMode = updatedMode, profile = profile)
            }
        }
    }

    fun setSessionDurationSec(durationSec: Int) {
        val updated = _uiState.value.profile.copy(sessionDurationSec = durationSec.coerceAtLeast(0))
        updateProfile(updated)
    }

    fun setShouldStartDnd(shouldStartDnd: Boolean) {
        val updated = _uiState.value.profile.copy(shouldStartDnd = shouldStartDnd)
        updateProfile(updated)
    }

    fun setEnforceSession(enforce: Boolean) {
        val updated = _uiState.value.profile.copy(enforceSession = enforce)
        updateProfile(updated)
    }

    fun toggleDistractingApp(packageName: String) {
        val currentApps = _uiState.value.profile.distractingApps
        val nextApps = if (packageName in currentApps) {
            currentApps.filterNot { it == packageName }
        } else {
            currentApps + packageName
        }
        val updatedProfile = _uiState.value.profile.copy(distractingApps = nextApps)
        _uiState.update { it.copy(profile = updatedProfile) }

        execute {
            repository.saveProfile(updatedProfile)
            _uiState.value.activeSession?.let { active ->
                repository.syncActiveSessionToService(active, updatedProfile)
            }
        }
    }

    fun startSession(nowMs: Long = System.currentTimeMillis()) {
        execute {
            val active = repository.startSession(nowMs = nowMs) ?: return@execute
            _uiState.update { it.copy(activeSession = active, elapsedTimeSec = 0) }
            if (!runImmediately) {
                startTicker(active)
            }
        }
    }

    fun updateReflection(reflection: String) {
        val active = _uiState.value.activeSession ?: return
        val updated = active.copy(reflection = reflection)
        _uiState.update { it.copy(activeSession = updated) }
        execute {
            repository.updateSessionReflection(active.id, reflection)
        }
    }

    fun finishOrGiveUpSession(
        isSuccessful: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val active = _uiState.value.activeSession ?: return
        stopTicker()
        execute {
            repository.finishOrGiveUpSession(active, isSuccessful = isSuccessful, nowMs = nowMs)
            val mode = repository.loadFocusMode()
            val stats = repository.loadStats(nowMs)
            _uiState.update {
                it.copy(
                    focusMode = mode,
                    activeSession = null,
                    elapsedTimeSec = 0,
                    successfulCount = stats.successfulCount,
                    failedCount = stats.failedCount,
                    lifetimeDurationSec = stats.lifetimeDurationSec,
                    recentSessions = stats.recentSessions,
                )
            }
        }
    }

    fun dispose() {
        stopTicker()
        ioExecutor.shutdown()
        tickerExecutor.shutdown()
    }

    private fun updateProfile(profile: FocusProfileEntity) {
        _uiState.update { it.copy(profile = profile) }
        execute {
            repository.saveProfile(profile)
        }
    }

    private fun startTicker(active: FocusSessionEntity) {
        stopTicker()
        tickerFuture = tickerExecutor.scheduleAtFixedRate(
            {
                val nowMs = System.currentTimeMillis()
                val elapsed = max(0, ((nowMs - active.startDateTimeMs) / 1000L).toInt())
                _uiState.update { it.copy(elapsedTimeSec = elapsed) }
                if (active.durationSecs > 0 && elapsed >= active.durationSecs) {
                    finishOrGiveUpSession(isSuccessful = true, nowMs = nowMs)
                }
            },
            1L,
            1L,
            TimeUnit.SECONDS,
        )
    }

    private fun stopTicker() {
        tickerFuture?.cancel(false)
        tickerFuture = null
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
