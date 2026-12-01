package com.mindful.android.domain.parental

import com.mindful.android.AppConstants
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.utils.DateTimeUtils
import kotlin.math.max

/**
 * Individual settings / protection groups that can be independently hard-locked for X days
 * without locking unrelated settings.
 */
enum class HardLockedSetting(val key: String, val label: String) {
    APP_TIMERS("app_timers", "App Timers & Limits"),
    WEBSITE_BLOCKING("website_blocking", "Website Blocker & NSFW"),
    SHORTS_BLOCKING("shorts_blocking", "Shorts Limits & Platforms"),
    BEDTIME_SCHEDULE("bedtime_schedule", "Bedtime Schedule"),
    PARENTAL_CONTROLS("parental_controls", "Protected Access & Invincible"),
}

/**
 * Pure policy helpers for Regain-style X-day non-shortenable hard blocks.
 */
object HardBlockPolicy {

    fun isActive(untilMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        untilMs > nowMs

    fun computeUntilMs(days: Int, nowMs: Long = System.currentTimeMillis()): Long {
        if (days <= 0) return 0L
        return nowMs + days.toLong() * AppConstants.ONE_DAY_IN_MS
    }

    /**
     * Enforces monotonic tamper protection: an active lock cannot be cleared or shortened before
     * expiry, though it may be extended to a later timestamp.
     */
    fun mergeMonotonic(
        currentUntilMs: Long,
        requestedUntilMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): Long = if (isActive(currentUntilMs, nowMs)) {
        max(currentUntilMs, requestedUntilMs)
    } else {
        requestedUntilMs.coerceAtLeast(0L)
    }

    fun isSettingLocked(
        controls: ParentalControlsEntity,
        setting: HardLockedSetting,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = isActive(controls.hardLockedSettings[setting.key] ?: 0L, nowMs)

    /**
     * Blocks Settings-screen Device Admin / Accessibility tampering only when explicitly enabled
     * (outside the 10-minute [ParentalControlsEntity.uninstallWindowTime]) or while
     * [HardLockedSetting.PARENTAL_CONTROLS] is hard-locked. Granting Device Admin alone never
     * locks the user out of uninstalling.
     */
    fun shouldBlockSystemSettings(
        isAdminGranted: Boolean,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!isAdminGranted) return false
        if (isSettingLocked(controls, HardLockedSetting.PARENTAL_CONTROLS, nowMs)) return true
        if (!controls.blockUninstallInSettings) return false
        return !InvincibleWindowEvaluator.isWithinWindow(
            startTodMinutes = controls.uninstallWindowTime,
            durationMinutes = InvincibleWindowEvaluator.DEFAULT_WINDOW_MINUTES,
            nowTodMinutes = nowTodMinutes,
        )
    }

    fun formatRemaining(untilMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (untilMs - nowMs).coerceAtLeast(0L)
        if (diffMs == 0L) return "Expired"
        val totalHours = (diffMs / (60L * 60L * 1000L)).toInt()
        val days = totalHours / 24
        val hours = totalHours % 24
        return when {
            days > 0 && hours > 0 -> "${days}d ${hours}h left"
            days > 0 -> "${days}d left"
            totalHours > 0 -> "${totalHours}h left"
            else -> "< 1h left"
        }
    }
}
