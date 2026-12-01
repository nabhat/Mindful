package com.mindful.android.domain.parental

import com.mindful.android.AppConstants
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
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

data class ActiveGuardsSummary(
    val guardedAppsCount: Int,
    val appHardBlockCount: Int,
    val siteHardBlockCount: Int,
    val blockedWebsitesCount: Int,
    val nsfwHardLocked: Boolean,
    val lockedSettingsCount: Int,
    val totalGuards: Int,
    val totalHardLocks: Int,
)

/**
 * Pure policy helpers for Regain-style X-day non-shortenable hard blocks.
 */
object HardBlockPolicy {

    fun isActive(untilMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        untilMs > nowMs

    fun isAppGuarded(
        restriction: AppRestrictionEntity,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = isActive(restriction.hardBlockUntilMs, nowMs) ||
        restriction.timerSec > 0 ||
        restriction.launchLimit > 0 ||
        restriction.periodDurationInMins > 0 ||
        !restriction.canAccessInternet

    fun countGuardedApps(
        restrictions: Collection<AppRestrictionEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): Int = restrictions.count { isAppGuarded(it, nowMs) }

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

    fun computeMaxHardBlockUntilMs(
        controls: ParentalControlsEntity,
        wellbeing: WellbeingEntity,
        restrictions: List<AppRestrictionEntity>,
    ): Long {
        val maxApp = restrictions.maxOfOrNull { it.hardBlockUntilMs } ?: 0L
        val maxSite = wellbeing.siteHardBlockUntilMs.values.maxOrNull() ?: 0L
        val maxSetting = controls.hardLockedSettings.values.maxOrNull() ?: 0L
        return maxOf(maxApp, maxSite, wellbeing.nsfwHardBlockUntilMs, maxSetting)
    }

    fun hasAnyActiveHardBlock(
        controls: ParentalControlsEntity,
        wellbeing: WellbeingEntity,
        restrictions: List<AppRestrictionEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = computeMaxHardBlockUntilMs(controls, wellbeing, restrictions) > nowMs

    fun summarizeActiveGuards(
        controls: ParentalControlsEntity,
        wellbeing: WellbeingEntity,
        restrictions: Collection<AppRestrictionEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): ActiveGuardsSummary {
        val guardedApps = countGuardedApps(restrictions, nowMs)
        val appHardBlocks = restrictions.count { isActive(it.hardBlockUntilMs, nowMs) }
        val activeLockedHosts = wellbeing.siteHardBlockUntilMs.entries.count { (host, until) ->
            host in wellbeing.blockedWebsites && isActive(until, nowMs)
        }
        val nsfwLocked = isActive(wellbeing.nsfwHardBlockUntilMs, nowMs)
        val nsfwActive = wellbeing.blockNsfwSites || nsfwLocked
        val lockedSettings = controls.hardLockedSettings.values.count { isActive(it, nowMs) }
        return ActiveGuardsSummary(
            guardedAppsCount = guardedApps,
            appHardBlockCount = appHardBlocks,
            siteHardBlockCount = activeLockedHosts,
            blockedWebsitesCount = wellbeing.blockedWebsites.size,
            nsfwHardLocked = nsfwLocked,
            lockedSettingsCount = lockedSettings,
            totalGuards = guardedApps + wellbeing.blockedWebsites.size + (if (nsfwActive) 1 else 0) + lockedSettings,
            totalHardLocks = appHardBlocks + activeLockedHosts + (if (nsfwLocked) 1 else 0) + lockedSettings,
        )
    }

    fun canDisableDeviceAdmin(
        controls: ParentalControlsEntity,
        hasActiveHardBlock: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = !hasActiveHardBlock && !isSettingLocked(controls, HardLockedSetting.PARENTAL_CONTROLS, nowMs)

    /**
     * Blocks Settings-screen Device Admin / Accessibility tampering while any multi-day hard block
     * is running (unable to uninstall while committed), while [HardLockedSetting.PARENTAL_CONTROLS]
     * is locked, or when [ParentalControlsEntity.blockUninstallInSettings] is explicitly enabled
     * outside [ParentalControlsEntity.uninstallWindowTime].
     */
    fun shouldBlockSystemSettings(
        isAdminGranted: Boolean,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
        nowMs: Long = System.currentTimeMillis(),
        hasActiveHardBlock: Boolean = false,
    ): Boolean {
        if (!isAdminGranted) return false
        if (hasActiveHardBlock || isSettingLocked(controls, HardLockedSetting.PARENTAL_CONTROLS, nowMs)) {
            return true
        }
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
