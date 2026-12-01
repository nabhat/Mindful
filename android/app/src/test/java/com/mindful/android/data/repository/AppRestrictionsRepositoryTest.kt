package com.mindful.android.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRestrictionsRepositoryTest {

    private lateinit var db: MindfulDatabase
    private var syncedRestrictions: Map<String, AppRestriction> = emptyMap()
    private var syncedInternetBlocked: Set<String> = emptySet()

    private lateinit var repository: AppRestrictionsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MindfulDatabase::class.java)
            .allowMainThreadQueries()
            .build()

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
            dao = db.appRestrictionDao(),
            syncTarget = target,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun updateAppLimits_persistsToRoomAndPushesOnlyActiveRestrictionsToTracker() {
        repository.updateAppTimer("com.youtube", 1800)
        repository.updateLaunchLimit("com.youtube", 6)
        repository.setReminderType("com.youtube", ReminderType.MODAL_SHEET)

        val stored = repository.getAllRestrictions()["com.youtube"]
        assertEquals(1800, stored?.timerSec)
        assertEquals(6, stored?.launchLimit)
        assertEquals(ReminderType.MODAL_SHEET, stored?.reminderType)
        assertEquals(setOf("com.youtube"), syncedRestrictions.keys)

        // Setting limits back to zero keeps row if internet blocked, but removes from active tracker map
        repository.updateAppTimer("com.youtube", 0)
        repository.updateLaunchLimit("com.youtube", 0)
        assertTrue(syncedRestrictions.isEmpty())
    }

    @Test
    fun updateActivePeriod_computesSameDayAndOvernightDurationCorrectly() {
        repository.updateActivePeriod("com.ig", startMinutes = 1320, endMinutes = 420) // 22:00 -> 07:00 = 540 mins
        val overnight = repository.getAllRestrictions()["com.ig"]
        assertEquals(540, overnight?.periodDurationInMins)
        assertEquals(setOf("com.ig"), syncedRestrictions.keys)

        repository.updateActivePeriod("com.ig", startMinutes = 540, endMinutes = 600) // 09:00 -> 10:00 = 60 mins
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
}
