package com.mindful.android.data.repository

import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.ParentalControlsEntity

/**
 * Manages persisted parental-control, tamper-protection, and invincible-mode preferences.
 */
class ParentalControlsRepository(
    private val uniqueConfigDao: UniqueConfigDao,
) {
    fun loadControls(): ParentalControlsEntity =
        uniqueConfigDao.loadParentalControls() ?: ParentalControlsEntity()

    fun toggleProtectedAccess(): ParentalControlsEntity =
        save(loadControls().let { it.copy(protectedAccess = !it.protectedAccess) })

    fun toggleInvincibleMode(): ParentalControlsEntity =
        save(loadControls().let { it.copy(isInvincibleModeOn = !it.isInvincibleModeOn) })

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
        return entity
    }
}
