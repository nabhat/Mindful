package com.mindful.android.domain.parental

import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.utils.DateTimeUtils

/**
 * Evaluates whether existing Mindful limits/schedules are currently locked against modification
 * by Invincible Mode.
 */
object InvincibleLockPolicy {

    fun isAppTimerLocked(
        restriction: AppRestrictionEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = restriction.timerSec > 0 && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeAppsTimer,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )

    fun isAppLaunchLimitLocked(
        restriction: AppRestrictionEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = restriction.launchLimit > 0 && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeAppsLaunchLimit,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )

    fun isAppActivePeriodLocked(
        restriction: AppRestrictionEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = restriction.periodDurationInMins > 0 && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeAppsActivePeriod,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )

    fun isGroupTimerLocked(
        group: RestrictionGroupEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = group.timerSec > 0 && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeGroupsTimer,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )

    fun isGroupActivePeriodLocked(
        group: RestrictionGroupEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = group.periodDurationInMins > 0 && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeGroupsActivePeriod,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )

    fun isShortsTimerLocked(
        wellbeing: WellbeingEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = (wellbeing.allowedShortsTimeSec != 30 * 60 || wellbeing.blockedFeatures.isNotEmpty()) &&
        InvincibleWindowEvaluator.isModificationLocked(
            isInvincibleModeOn = controls.isInvincibleModeOn,
            isFeatureIncluded = controls.includeShortsTimer,
            invincibleWindowStartTod = controls.invincibleWindowTime,
            nowTodMinutes = nowTodMinutes,
        )

    fun isBedtimeLocked(
        schedule: BedtimeScheduleEntity,
        controls: ParentalControlsEntity,
        nowTodMinutes: Int = DateTimeUtils.todayCalToTod(),
    ): Boolean = schedule.isScheduleOn && InvincibleWindowEvaluator.isModificationLocked(
        isInvincibleModeOn = controls.isInvincibleModeOn,
        isFeatureIncluded = controls.includeBedtimeSchedule,
        invincibleWindowStartTod = controls.invincibleWindowTime,
        nowTodMinutes = nowTodMinutes,
    )
}
