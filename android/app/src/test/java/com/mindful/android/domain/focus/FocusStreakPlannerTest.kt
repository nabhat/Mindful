package com.mindful.android.domain.focus

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FocusStreakPlannerTest {

    private val tz = TimeZone.getTimeZone("UTC")

    private fun dayMs(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        Calendar.getInstance(tz).apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun updateStreak_incrementsOncePerDayAndUpdatesLongest() {
        val yesterday = dayMs(2026, Calendar.DECEMBER, 1)
        val todayMorning = dayMs(2026, Calendar.DECEMBER, 2, 9)
        val todayEvening = dayMs(2026, Calendar.DECEMBER, 2, 20)

        val firstSuccess = FocusStreakPlanner.evaluateStreak(
            currentStreak = 2,
            longestStreak = 2,
            lastUpdatedMs = yesterday,
            nowMs = todayMorning,
            shouldIncrement = true,
            timeZone = tz,
        )
        assertEquals(3, firstSuccess.currentStreak)
        assertEquals(3, firstSuccess.longestStreak)

        // Completing another session same day must not double-increment
        val secondSuccessSameDay = FocusStreakPlanner.evaluateStreak(
            currentStreak = firstSuccess.currentStreak,
            longestStreak = firstSuccess.longestStreak,
            lastUpdatedMs = firstSuccess.lastUpdatedMs,
            nowMs = todayEvening,
            shouldIncrement = true,
            timeZone = tz,
        )
        assertEquals(3, secondSuccessSameDay.currentStreak)
        assertEquals(3, secondSuccessSameDay.longestStreak)
    }

    @Test
    fun updateStreak_resetsOnGapGreaterThanOneDayWhenSyncing() {
        val threeDaysAgo = dayMs(2026, Calendar.NOVEMBER, 28)
        val today = dayMs(2026, Calendar.DECEMBER, 2)

        val reset = FocusStreakPlanner.evaluateStreak(
            currentStreak = 5,
            longestStreak = 7,
            lastUpdatedMs = threeDaysAgo,
            nowMs = today,
            shouldIncrement = false,
            timeZone = tz,
        )
        assertEquals(0, reset.currentStreak)
        assertEquals(7, reset.longestStreak)

        // Yesterday -> no gap reset
        val yesterday = dayMs(2026, Calendar.DECEMBER, 1)
        val preserved = FocusStreakPlanner.evaluateStreak(
            currentStreak = 5,
            longestStreak = 7,
            lastUpdatedMs = yesterday,
            nowMs = today,
            shouldIncrement = false,
            timeZone = tz,
        )
        assertEquals(5, preserved.currentStreak)
    }

    @Test
    fun computeCompletedDurationSec_capsFiniteAndAllowsStopwatch() {
        assertEquals(
            1500,
            FocusStreakPlanner.computeCompletedDurationSec(
                plannedDurationSecs = 1500,
                startMs = 1_000_000L,
                endMs = 1_000_000L + 1_700_000L,
            )
        )
        assertEquals(
            420,
            FocusStreakPlanner.computeCompletedDurationSec(
                plannedDurationSecs = 0, // stopwatch / infinite
                startMs = 1_000_000L,
                endMs = 1_000_000L + 420_000L,
            )
        )
    }
}
