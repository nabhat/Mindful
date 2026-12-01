package com.mindful.android.ui.routines

import com.mindful.android.data.local.FakeNotificationDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.repository.BedtimeRepository
import com.mindful.android.data.repository.BedtimeServiceTarget
import com.mindful.android.data.repository.NotificationServiceTarget
import com.mindful.android.data.repository.NotificationsRepository
import com.mindful.android.enums.RecapType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationsAndBedtimeViewModelTest {

    @Test
    fun notificationsViewModel_updatesSettingsSearchesAndMarksRead() {
        val dao = FakeNotificationDao().apply {
            insertAll(
                listOf(
                    NotificationEntity(
                        key = "n1",
                        packageName = "com.slack",
                        timeStampMs = System.currentTimeMillis() - 1_000L,
                        title = "Build",
                        content = "CI passed",
                        isRead = false,
                    )
                )
            )
        }

        var syncCalls = 0
        val repo = NotificationsRepository(
            notificationDao = dao,
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : NotificationServiceTarget {
                override fun updateNotificationSettingsJson(json: String) {
                    syncCalls++
                }
            },
        )

        val vm = NotificationsViewModel(repository = repo, runImmediately = true)
        assertEquals(1, vm.uiState.value.notifications.size)

        vm.setRecapType(RecapType.ALL_NOTIFICATIONS)
        vm.toggleBatchedApp("com.slack")
        vm.updateSearchQuery("CI")
        assertEquals(1, vm.uiState.value.notifications.size)

        vm.markAllRead()
        assertTrue(vm.uiState.value.notifications.all { it.isRead })
        assertEquals(2, syncCalls)
    }

    @Test
    fun bedtimeViewModel_configuresTimesAppsAndTogglesSchedule() {
        var lastSyncedOn: Boolean? = null
        val repo = BedtimeRepository(
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : BedtimeServiceTarget {
                override fun updateBedtimeScheduleJson(json: String) {
                    lastSyncedOn = com.mindful.android.models.BedtimeSchedule.fromJson(json).isScheduleOn
                }
            },
        )

        val vm = BedtimeViewModel(repository = repo, runImmediately = true)
        vm.setStartTime(23 * 60)
        vm.setEndTime(7 * 60)
        vm.toggleDistractingApp("com.instagram")
        vm.setScheduleEnabled(true)

        val state = vm.uiState.value
        assertEquals(480, state.schedule.scheduleDurationInMins)
        assertTrue(state.schedule.isScheduleOn)
        assertEquals(true, lastSyncedOn)

        vm.setScheduleEnabled(false)
        assertFalse(vm.uiState.value.schedule.isScheduleOn)
        assertEquals(false, lastSyncedOn)
    }
}
