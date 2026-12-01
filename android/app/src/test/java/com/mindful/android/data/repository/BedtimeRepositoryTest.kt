package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.models.BedtimeSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BedtimeRepositoryTest {

    private val pushedSchedules = mutableListOf<BedtimeSchedule>()
    private lateinit var repository: BedtimeRepository

    @Before
    fun setUp() {
        pushedSchedules.clear()
        repository = BedtimeRepository(
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : BedtimeServiceTarget {
                override fun updateBedtimeScheduleJson(json: String) {
                    pushedSchedules.add(BedtimeSchedule.fromJson(json))
                }
            },
        )
    }

    @Test
    fun bedtimeSchedule_computesOvernightDurationAndRequiresAppsAndMinimumDuration() {
        // Cannot enable without distracting apps or >= 30 mins duration
        val blockedEmpty = repository.setScheduleEnabled(true)
        assertFalse(blockedEmpty.isScheduleOn)

        // Overnight: 22:30 (1350) -> 06:30 (390) = 480 mins
        repository.setStartMinutes(22 * 60 + 30)
        repository.setEndMinutes(6 * 60 + 30)
        assertEquals(480, repository.loadSchedule().scheduleDurationInMins)

        // Still cannot enable without distracting apps
        assertFalse(repository.setScheduleEnabled(true).isScheduleOn)

        // Add distracting app and enable
        repository.toggleDistractingApp("com.youtube")
        repository.setShouldStartDnd(true)
        repository.toggleDay(5) // Saturday -> true

        val enabled = repository.setScheduleEnabled(true)
        assertTrue(enabled.isScheduleOn)
        assertTrue(enabled.shouldStartDnd)
        assertTrue(enabled.scheduleDays[5])
        assertTrue(pushedSchedules.last().isScheduleOn)
        assertEquals(480, pushedSchedules.last().scheduleDurationInMins)

        // Removing the last distracting app while schedule is active auto-disables and syncs
        val afterRemoveLastApp = repository.toggleDistractingApp("com.youtube")
        assertFalse(afterRemoveLastApp.isScheduleOn)
        assertFalse(pushedSchedules.last().isScheduleOn)
    }
}
