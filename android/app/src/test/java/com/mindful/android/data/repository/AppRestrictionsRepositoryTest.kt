package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppRestrictionsRepositoryTest {

    private var syncedRestrictions: Map<String, AppRestriction> = emptyMap()
    private var syncedInternetBlocked: Set<String> = emptySet()
    private lateinit var repository: AppRestrictionsRepository

    @Before
    fun setUp() {
        val target = object : NativeServiceSyncTarget {
            override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {
                syncedRestrictions = restrictions
            }

            override fun updateInternetBlockedApps(blockedApps: Set<String>) {
                syncedInternetBlocked = blockedApps
            }

            override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {}
            override fun updateBedtimeScheduleJson(json: String) {}
            override fun updateWellBeingSettingsJson(json: String) {}
            override fun updateNotificationSettingsJson(json: String) {}
        }

        repository = AppRestrictionsRepository(
            dao = FakeAppRestrictionDao(),
            syncTarget = target,
        )
    }

    @Test
    fun updateAppLimits_persistsAndPushesOnlyActiveRestrictionsToTracker() {
        repository.updateAppTimer("com.youtube", 1800)
        repository.updateLaunchLimit("com.youtube", 6)
        repository.setReminderType("com.youtube", ReminderType.MODAL_SHEET)

        val stored = repository.getAllRestrictions()["com.youtube"]
        assertEquals(1800, stored?.timerSec)
        assertEquals(6, stored?.launchLimit)
        assertEquals(ReminderType.MODAL_SHEET, stored?.reminderType)
        assertEquals(setOf("com.youtube"), syncedRestrictions.keys)

        repository.updateAppTimer("com.youtube", 0)
        repository.updateLaunchLimit("com.youtube", 0)
        assertTrue(syncedRestrictions.isEmpty())
    }

    @Test
    fun updateActivePeriod_computesSameDayAndOvernightDurationCorrectly() {
        repository.updateActivePeriod("com.ig", startMinutes = 1320, endMinutes = 420)
        val overnight = repository.getAllRestrictions()["com.ig"]
        assertEquals(540, overnight?.periodDurationInMins)
        assertEquals(setOf("com.ig"), syncedRestrictions.keys)

        repository.updateActivePeriod("com.ig", startMinutes = 540, endMinutes = 600)
        val sameDay = repository.getAllRestrictions()["com.ig"]
        assertEquals(60, sameDay?.periodDurationInMins)
    }

    @Test
    fun switchInternetAccess_updatesVpnBlockedAppsSet() {
        repository.switchInternetAccess("com.reddit", canAccessInternet = false)
        assertFalse(repository.getAllRestrictions()["com.reddit"]?.canAccessInternet ?: true)
        assertEquals(setOf("com.reddit"), syncedInternetBlocked)

        repository.switchInternetAccess("com.reddit", canAccessInternet = true)
        assertTrue(syncedInternetBlocked.isEmpty())
    }

    @Test
    fun saveLimits_updatesActivePeriodAndSyncsBothTrackerAndVpn() {
        val saved = repository.saveLimits(
            appPackage = "com.reddit",
            timerSec = 1200,
            launchLimit = 3,
            reminderType = ReminderType.NOTIFICATION,
            canAccessInternet = false,
            activePeriodStart = 540,
            activePeriodEnd = 1080,
        )

        assertEquals(540, saved.activePeriodStart)
        assertEquals(1080, saved.activePeriodEnd)
        assertEquals(540, saved.periodDurationInMins)
        assertEquals(setOf("com.reddit"), syncedRestrictions.keys)
        assertEquals(setOf("com.reddit"), syncedInternetBlocked)

        val cleared = repository.saveLimits(
            appPackage = "com.reddit",
            timerSec = 0,
            launchLimit = 0,
            reminderType = ReminderType.TOAST,
            canAccessInternet = true,
            activePeriodStart = 0,
            activePeriodEnd = 0,
        )
        assertEquals(0, cleared.periodDurationInMins)
        assertTrue(syncedRestrictions.isEmpty())
        assertTrue(syncedInternetBlocked.isEmpty())
    }
}
