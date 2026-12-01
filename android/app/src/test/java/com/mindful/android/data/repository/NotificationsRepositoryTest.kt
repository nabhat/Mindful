package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeNotificationDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.enums.RecapType
import com.mindful.android.models.NotificationSchedule
import com.mindful.android.models.NotificationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationsRepositoryTest {

    private lateinit var notificationDao: FakeNotificationDao
    private val pushedSettings = mutableListOf<NotificationSettings>()
    private lateinit var repository: NotificationsRepository

    @Before
    fun setUp() {
        notificationDao = FakeNotificationDao()
        pushedSettings.clear()
        repository = NotificationsRepository(
            notificationDao = notificationDao,
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : NotificationServiceTarget {
                override fun updateNotificationSettingsJson(json: String) {
                    pushedSettings.add(NotificationSettings.fromJson(json))
                }
            },
        )
    }

    @Test
    fun settingsAndSchedules_updatePersistSortAndSyncToService() {
        repository.setRecapType(RecapType.ALL_NOTIFICATIONS)
        repository.toggleStoreNonBatched()
        repository.setHistoryWeeks(4)
        repository.toggleBatchedApp("com.whatsapp")
        repository.addSchedule(NotificationSchedule(label = "Midday", todMinutes = 600, isActive = true))

        val loaded = repository.loadSettings()
        assertEquals(RecapType.ALL_NOTIFICATIONS, loaded.recapType)
        assertTrue(loaded.storeNonBatchedToo)
        assertEquals(4, loaded.notificationHistoryWeeks)
        assertEquals(listOf("com.whatsapp"), loaded.batchedApps)
        assertEquals(5, loaded.schedules.size)
        // Sorted ascending by todMinutes: Morning (480), Midday (600), Afternoon (720), ...
        assertEquals(listOf(480, 600, 720, 960, 1260), loaded.schedules.map { it.todMinutes })

        // Service receives only active schedules
        assertEquals(listOf("Midday"), pushedSettings.last().schedules.map { it.label })
        assertFalse(pushedSettings.last().recapSummeryOnly)

        // Toggle existing schedule at index 0 (Morning) active, then remove Midday (index 1)
        repository.updateSchedule(index = 0, updated = loaded.schedules[0].copy(isActive = true))
        repository.removeSchedule(index = 1)
        assertEquals(listOf("Morning"), pushedSettings.last().schedules.map { it.label })
    }

    @Test
    fun notificationHistory_fetchesSearchesMarksReadAndDeletes() {
        notificationDao.insertAll(
            listOf(
                NotificationEntity(key = "k1", packageName = "com.chat", timeStampMs = 1_000L, title = "Standup", content = "Starts in 5m", isRead = false),
                NotificationEntity(key = "k2", packageName = "com.mail", timeStampMs = 2_000L, title = "Invoice", content = "Paid", isRead = false),
            )
        )

        val rangeList = repository.fetchNotifications(0L, 5_000L)
        assertEquals(2, rangeList.size)
        assertEquals(1, repository.searchNotifications("standup").size)

        repository.markAsRead(rangeList.map { it.id })
        assertTrue(repository.fetchNotifications(0L, 5_000L).all { it.isRead })

        repository.deleteNotification(rangeList.first().id)
        assertEquals(1, repository.fetchNotifications(0L, 5_000L).size)
    }
}
