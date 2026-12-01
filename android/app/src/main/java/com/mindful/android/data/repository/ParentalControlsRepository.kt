package com.mindful.android.data.repository

import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting

/**
 * Manages persisted parental-control, tamper-protection, and invincible-mode preferences.
 */
class ParentalControlsRepository(
    private val uniqueConfigDao: UniqueConfigDao,
    private val onControlsUpdated: ((ParentalControlsEntity) -> Unit)? = null,
) {
    fun loadControls(): ParentalControlsEntity =
        uniqueConfigDao.loadParentalControls() ?: ParentalControlsEntity()

    fun toggleBlockUninstallInSettings(nowMs: Long = System.currentTimeMillis()): ParentalControlsEntity {
        val current = loadControls()
        if (current.blockUninstallInSettings &&
            HardBlockPolicy.isSettingLocked(current, HardLockedSetting.PARENTAL_CONTROLS, nowMs)
        ) {
            return current
        }
        return save(current.copy(blockUninstallInSettings = !current.blockUninstallInSettings))
    }

    fun lockSettingForDays(
        setting: HardLockedSetting,
        days: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): ParentalControlsEntity {
        val current = loadControls()
        val requested = HardBlockPolicy.computeUntilMs(days, nowMs)
        val merged = HardBlockPolicy.mergeMonotonic(
            currentUntilMs = current.hardLockedSettings[setting.key] ?: 0L,
            requestedUntilMs = requested,
            nowMs = nowMs,
        )
        val nextMap = if (merged > 0L) {
            current.hardLockedSettings + (setting.key to merged)
        } else {
            current.hardLockedSettings
        }
        return save(current.copy(hardLockedSettings = nextMap))
    }

    fun toggleProtectedAccess(nowMs: Long = System.currentTimeMillis()): ParentalControlsEntity {
        val current = loadControls()
        if (current.protectedAccess &&
            HardBlockPolicy.isSettingLocked(current, HardLockedSetting.PARENTAL_CONTROLS, nowMs)
        ) {
            return current
        }
        return save(current.copy(protectedAccess = !current.protectedAccess))
    }

    fun toggleInvincibleMode(nowMs: Long = System.currentTimeMillis()): ParentalControlsEntity {
        val current = loadControls()
        if (current.isInvincibleModeOn &&
            HardBlockPolicy.isSettingLocked(current, HardLockedSetting.PARENTAL_CONTROLS, nowMs)
        ) {
            return current
        }
        return save(current.copy(isInvincibleModeOn = !current.isInvincibleModeOn))
    }

    fun setUninstallWindowTime(minutesFromMidnight: Int): ParentalControlsEntity =
        save(loadControls().copy(uninstallWindowTime = minutesFromMidnight))

    fun setInvincibleWindowTime(minutesFromMidnight: Int): ParentalControlsEntity =
        save(loadControls().copy(invincibleWindowTime = minutesFromMidnight))

    fun toggleIncludeAppsTimer(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeAppsTimer = !it.includeAppsTimer) })

    fun toggleIncludeAppsLaunchLimit(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeAppsLaunchLimit = !it.includeAppsLaunchLimit) })

    fun toggleIncludeAppsActivePeriod(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeAppsActivePeriod = !it.includeAppsActivePeriod) })

    fun toggleIncludeGroupsTimer(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeGroupsTimer = !it.includeGroupsTimer) })

    fun toggleIncludeGroupsActivePeriod(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeGroupsActivePeriod = !it.includeGroupsActivePeriod) })

    fun toggleIncludeShortsTimer(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeShortsTimer = !it.includeShortsTimer) })

    fun toggleIncludeBedtimeSchedule(): ParentalControlsEntity =
        save(loadControls().let { it.copy(includeBedtimeSchedule = !it.includeBedtimeSchedule) })

    private fun save(entity: ParentalControlsEntity): ParentalControlsEntity {
        uniqueConfigDao.saveParentalControls(entity)
        onControlsUpdated?.invoke(entity)
        return entity
    }
}
