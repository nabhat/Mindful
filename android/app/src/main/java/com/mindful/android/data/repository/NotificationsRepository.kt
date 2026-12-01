package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.NotificationDao
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.enums.RecapType
import com.mindful.android.models.NotificationSchedule

interface NotificationServiceTarget {
    fun updateNotificationSettingsJson(json: String)
}

class ControllerNotificationServiceTarget(
    private val controller: MindfulCoreController,
) : NotificationServiceTarget {
    override fun updateNotificationSettingsJson(json: String) =
        controller.updateNotificationSettingsJson(json)
}

/**
 * Manages notification batching schedules, recap settings, batched apps, and notification history.
 */
class NotificationsRepository(
    private val notificationDao: NotificationDao,
    private val uniqueConfigDao: UniqueConfigDao,
    private val serviceTarget: NotificationServiceTarget,
) {
    fun loadSettings(): NotificationSettingsEntity =
        uniqueConfigDao.loadNotificationSettings() ?: NotificationSettingsEntity()

    fun setRecapType(recapType: RecapType): NotificationSettingsEntity =
        saveAndSync(loadSettings().copy(recapType = recapType))

    fun toggleStoreNonBatched(): NotificationSettingsEntity {
        val current = loadSettings()
        return saveAndSync(current.copy(storeNonBatchedToo = !current.storeNonBatchedToo))
    }

    fun setHistoryWeeks(weeks: Int): NotificationSettingsEntity =
        saveAndSync(loadSettings().copy(notificationHistoryWeeks = weeks.coerceAtLeast(1)))

    fun toggleBatchedApp(appPackage: String): NotificationSettingsEntity {
        val current = loadSettings()
        val next = if (appPackage in current.batchedApps) {
            current.batchedApps.filterNot { it == appPackage }
        } else {
            current.batchedApps + appPackage
        }
        return saveAndSync(current.copy(batchedApps = next))
    }

    fun addSchedule(schedule: NotificationSchedule): NotificationSettingsEntity {
        val current = loadSettings()
        val next = (current.schedules + schedule).sortedBy { it.todMinutes }
        return saveAndSync(current.copy(schedules = next))
    }

    fun updateSchedule(index: Int, updated: NotificationSchedule): NotificationSettingsEntity {
        val current = loadSettings()
        if (index !in current.schedules.indices) return current
        val next = current.schedules.toMutableList().apply {
            set(index, updated)
        }.sortedBy { it.todMinutes }
        return saveAndSync(current.copy(schedules = next))
    }

    fun removeSchedule(index: Int): NotificationSettingsEntity {
        val current = loadSettings()
        if (index !in current.schedules.indices) return current
        val next = current.schedules.toMutableList().apply {
            removeAt(index)
        }.sortedBy { it.todMinutes }
        return saveAndSync(current.copy(schedules = next))
    }

    fun fetchNotifications(startMs: Long, endMs: Long): List<NotificationEntity> =
        notificationDao.fetchInRange(startMs, endMs)

    fun searchNotifications(query: String): List<NotificationEntity> =
        notificationDao.search(query)

    fun markAsRead(ids: List<Int>) {
        if (ids.isNotEmpty()) {
            notificationDao.markAsRead(ids)
        }
    }

    fun deleteNotification(id: Int): Int =
        notificationDao.deleteById(id)

    private fun saveAndSync(entity: NotificationSettingsEntity): NotificationSettingsEntity {
        uniqueConfigDao.saveNotificationSettings(entity)
        serviceTarget.updateNotificationSettingsJson(entity.toServiceJson())
        return entity
    }
}
