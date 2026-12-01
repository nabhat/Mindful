package com.mindful.android.domain.focus

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

data class StreakEvaluation(
    val currentStreak: Int,
    val longestStreak: Int,
    val lastUpdatedMs: Long,
    val didChange: Boolean,
)

/**
 * Pure Kotlin focus streak and session duration rules.
 */
object FocusStreakPlanner {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun evaluateStreak(
        currentStreak: Int,
        longestStreak: Int,
        lastUpdatedMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        shouldIncrement: Boolean,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): StreakEvaluation {
        val todayStart = dayStartMs(nowMs, timeZone)
        val lastUpdatedDayStart = dayStartMs(lastUpdatedMs, timeZone)

        if (lastUpdatedMs > 0L && lastUpdatedDayStart == todayStart) {
            return StreakEvaluation(
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                lastUpdatedMs = lastUpdatedMs,
                didChange = false,
            )
        }

        val dayGap = if (lastUpdatedMs <= 0L) Long.MAX_VALUE else (todayStart - lastUpdatedDayStart) / DAY_MS
        val nextStreak = if (shouldIncrement) {
            if (lastUpdatedMs <= 0L || dayGap <= 1L) currentStreak + 1 else 1
        } else {
            if (dayGap > 1L) 0 else currentStreak
        }
        val nextLongest = max(nextStreak, longestStreak)
        val nextUpdatedMs = if (shouldIncrement) todayStart else lastUpdatedMs

        val changed = nextStreak != currentStreak ||
            nextLongest != longestStreak ||
            nextUpdatedMs != lastUpdatedMs

        return StreakEvaluation(
            currentStreak = nextStreak,
            longestStreak = nextLongest,
            lastUpdatedMs = nextUpdatedMs,
            didChange = changed,
        )
    }

    fun computeCompletedDurationSec(
        plannedDurationSecs: Int,
        startMs: Long,
        endMs: Long = System.currentTimeMillis(),
    ): Int {
        val elapsedSec = max(0, ((endMs - startMs) / 1000L).toInt())
        return if (plannedDurationSecs > 0) {
            min(plannedDurationSecs, elapsedSec)
        } else {
            elapsedSec
        }
    }

    private fun dayStartMs(epochMs: Long, timeZone: TimeZone): Long =
        Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
