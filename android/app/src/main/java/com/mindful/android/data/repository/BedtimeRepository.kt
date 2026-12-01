package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.BedtimeScheduleEntity

interface BedtimeServiceTarget {
    fun updateBedtimeScheduleJson(json: String)
}

class ControllerBedtimeServiceTarget(
    private val controller: MindfulCoreController,
) : BedtimeServiceTarget {
    override fun updateBedtimeScheduleJson(json: String) =
        controller.updateBedtimeScheduleJson(json)
}

/**
 * Manages bedtime routine schedule, active days (Mon=0..Sun=6), DND, and distracting apps.
 */
class BedtimeRepository(
    private val uniqueConfigDao: UniqueConfigDao,
    private val serviceTarget: BedtimeServiceTarget,
) {
    companion object {
        const val MIN_DURATION_MINUTES = 30
        private const val MINUTES_PER_DAY = 24 * 60
    }

    fun loadSchedule(): BedtimeScheduleEntity =
        uniqueConfigDao.loadBedtimeSchedule() ?: BedtimeScheduleEntity()

    fun setStartMinutes(startMinutes: Int): BedtimeScheduleEntity {
        val current = loadSchedule()
        val duration = computeDuration(startMinutes, current.scheduleEndTime)
        val updated = current.copy(
            scheduleStartTime = startMinutes,
            scheduleDurationInMins = duration,
        )
        return saveAndSyncIfEnabled(updated)
    }

    fun setEndMinutes(endMinutes: Int): BedtimeScheduleEntity {
        val current = loadSchedule()
        val duration = computeDuration(current.scheduleStartTime, endMinutes)
        val updated = current.copy(
            scheduleEndTime = endMinutes,
            scheduleDurationInMins = duration,
        )
        return saveAndSyncIfEnabled(updated)
    }

    fun toggleDay(dayIndex: Int): BedtimeScheduleEntity {
        val current = loadSchedule()
        if (dayIndex !in current.scheduleDays.indices) return current
        val nextDays = current.scheduleDays.toMutableList().apply {
            set(dayIndex, !get(dayIndex))
        }
        return saveAndSyncIfEnabled(current.copy(scheduleDays = nextDays))
    }

    fun setShouldStartDnd(shouldStartDnd: Boolean): BedtimeScheduleEntity {
        val current = loadSchedule()
        return saveAndSyncIfEnabled(current.copy(shouldStartDnd = shouldStartDnd))
    }

    fun toggleDistractingApp(appPackage: String): BedtimeScheduleEntity {
        val current = loadSchedule()
        val nextApps = if (appPackage in current.distractingApps) {
            current.distractingApps.filterNot { it == appPackage }
        } else {
            current.distractingApps + appPackage
        }
        val shouldTurnOff = nextApps.isEmpty() && current.isScheduleOn
        val updated = current.copy(
            distractingApps = nextApps,
            isScheduleOn = if (shouldTurnOff) false else current.isScheduleOn,
        )
        uniqueConfigDao.saveBedtimeSchedule(updated)
        if (shouldTurnOff || updated.isScheduleOn) {
            serviceTarget.updateBedtimeScheduleJson(updated.toServiceJson())
        }
        return updated
    }

    fun setScheduleEnabled(enabled: Boolean): BedtimeScheduleEntity {
        val current = loadSchedule()
        val canEnable = current.distractingApps.isNotEmpty() &&
            current.scheduleDurationInMins >= MIN_DURATION_MINUTES
        val targetEnabled = enabled && canEnable
        val updated = current.copy(isScheduleOn = targetEnabled)
        uniqueConfigDao.saveBedtimeSchedule(updated)
        serviceTarget.updateBedtimeScheduleJson(updated.toServiceJson())
        return updated
    }

    private fun saveAndSyncIfEnabled(updated: BedtimeScheduleEntity): BedtimeScheduleEntity {
        uniqueConfigDao.saveBedtimeSchedule(updated)
        if (updated.isScheduleOn) {
            serviceTarget.updateBedtimeScheduleJson(updated.toServiceJson())
        }
        return updated
    }

    private fun computeDuration(startMinutes: Int, endMinutes: Int): Int {
        val diff = endMinutes - startMinutes
        return if (diff >= 0) diff else MINUTES_PER_DAY + diff
    }
}
