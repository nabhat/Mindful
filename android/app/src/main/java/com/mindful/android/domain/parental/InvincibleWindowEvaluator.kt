package com.mindful.android.domain.parental

import com.mindful.android.utils.DateTimeUtils

/**
 * Evaluates daily time-of-day windows for Invincible Mode and Uninstall protection.
 */
object InvincibleWindowEvaluator {
    const val DEFAULT_WINDOW_MINUTES = 10
    private const val MINUTES_PER_DAY = 24 * 60

    fun isWithinWindow(
        startTodMinutes: Int,
        durationMinutes: Int = DEFAULT_WINDOW_MINUTES,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean {
        val start = ((startTodMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val now = ((nowTodMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val end = (start + durationMinutes) % MINUTES_PER_DAY

        return if (end >= start) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun isModificationLocked(
        isInvincibleModeOn: Boolean,
        isFeatureIncluded: Boolean,
        invincibleWindowStartTod: Int,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean {
        if (!isInvincibleModeOn || !isFeatureIncluded) return false
        return !isWithinWindow(
            startTodMinutes = invincibleWindowStartTod,
            durationMinutes = DEFAULT_WINDOW_MINUTES,
            nowTodMinutes = nowTodMinutes,
        )
    }
}
