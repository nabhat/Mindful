package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.domain.parental.InvincibleWindowEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentalControlsRepositoryTest {

    @Test
    fun windowEvaluator_handlesSameDayAndMidnightWraparound() {
        // Window 09:00..09:10 (540..550)
        assertTrue(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 540, durationMinutes = 10, nowTodMinutes = 540))
        assertTrue(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 540, durationMinutes = 10, nowTodMinutes = 549))
        assertFalse(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 540, durationMinutes = 10, nowTodMinutes = 550))

        // Wraparound 23:55..00:05 (1435..5)
        assertTrue(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 1435, durationMinutes = 10, nowTodMinutes = 1438))
        assertTrue(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 1435, durationMinutes = 10, nowTodMinutes = 3))
        assertFalse(InvincibleWindowEvaluator.isWithinWindow(startTodMinutes = 1435, durationMinutes = 10, nowTodMinutes = 5))
    }

    @Test
    fun parentalControlsRepository_persistsAllTogglesAndWindowTimes() {
        val repo = ParentalControlsRepository(FakeUniqueConfigDao())

        repo.toggleProtectedAccess()
        repo.toggleInvincibleMode()
        repo.setUninstallWindowTime(600)
        repo.setInvincibleWindowTime(1320)
        repo.toggleIncludeAppsLaunchLimit()
        repo.toggleIncludeAppsActivePeriod()
        repo.toggleIncludeGroupsTimer()
        repo.toggleIncludeGroupsActivePeriod()
        repo.toggleIncludeShortsTimer()
        repo.toggleIncludeBedtimeSchedule()

        val loaded = repo.loadControls()
        assertTrue(loaded.protectedAccess)
        assertTrue(loaded.isInvincibleModeOn)
        assertEquals(600, loaded.uninstallWindowTime)
        assertEquals(1320, loaded.invincibleWindowTime)
        assertTrue(loaded.includeAppsTimer)
        assertTrue(loaded.includeAppsLaunchLimit)
        assertTrue(loaded.includeAppsActivePeriod)
        assertTrue(loaded.includeGroupsTimer)
        assertTrue(loaded.includeGroupsActivePeriod)
        assertTrue(loaded.includeShortsTimer)
        assertTrue(loaded.includeBedtimeSchedule)

        // Outside 1320..1330 window with invincible ON and feature included -> locked
        assertTrue(
            InvincibleWindowEvaluator.isModificationLocked(
                isInvincibleModeOn = loaded.isInvincibleModeOn,
                isFeatureIncluded = loaded.includeAppsTimer,
                invincibleWindowStartTod = loaded.invincibleWindowTime,
                nowTodMinutes = 100,
            )
        )
        // Inside 1320..1330 -> unlocked
        assertFalse(
            InvincibleWindowEvaluator.isModificationLocked(
                isInvincibleModeOn = loaded.isInvincibleModeOn,
                isFeatureIncluded = loaded.includeAppsTimer,
                invincibleWindowStartTod = loaded.invincibleWindowTime,
                nowTodMinutes = 1325,
            )
        )
    }
}
