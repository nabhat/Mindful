package com.mindful.android.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.ReminderType
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.BedtimeSchedule
import com.mindful.android.models.NotificationSettings
import com.mindful.android.models.RestrictionGroup
import com.mindful.android.models.Wellbeing
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class NativeBackgroundSyncServiceTest {

    private lateinit var context: Context
    private lateinit var db: MindfulDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SharedPrefsHelper.clearCrashLogs(context)
        db = Room.inMemoryDatabaseBuilder(context, MindfulDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun syncOnBootOrUpdate_loadsRoomConfigsPartitionsRestrictionsAndPushesToServices() {
        db.appRestrictionDao().upsert(
            AppRestrictionEntity(
                appPackage = "com.youtube",
                timerSec = 900,
                canAccessInternet = false,
                reminderType = ReminderType.NOTIFICATION,
            )
        )
        db.appRestrictionDao().upsert(
            AppRestrictionEntity(
                appPackage = "com.unused",
                timerSec = 0,
                canAccessInternet = true,
            )
        )
        db.restrictionGroupDao().insert(
            RestrictionGroupEntity(id = 1, groupName = "Social", timerSec = 1800, distractingApps = listOf("com.ig"))
        )
        db.uniqueConfigDao().saveBedtimeSchedule(
            BedtimeScheduleEntity(isScheduleOn = true, shouldStartDnd = true, scheduleStartTime = 1350)
        )
        db.uniqueConfigDao().saveWellbeing(
            WellbeingEntity(
                allowedShortsTimeSec = 600,
                blockedFeatures = listOf(PlatformFeatures.YOUTUBE_SHORTS),
                blockNsfwSites = true,
            )
        )
        db.uniqueConfigDao().saveNotificationSettings(
            NotificationSettingsEntity(storeNonBatchedToo = true, batchedApps = listOf("com.chat"))
        )

        var pushedRestrictions: Map<String, AppRestriction>? = null
        var pushedInternetBlocked: Set<String>? = null
        var pushedGroups: Map<Int, RestrictionGroup>? = null
        var pushedBedtime: BedtimeSchedule? = null
        var pushedWellbeing: Wellbeing? = null
        var pushedNotificationSettings: NotificationSettings? = null

        val target = object : NativeServiceSyncTarget {
            override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {
                pushedRestrictions = restrictions
            }

            override fun updateInternetBlockedApps(blockedApps: Set<String>) {
                pushedInternetBlocked = blockedApps
            }

            override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {
                pushedGroups = groups
            }

            override fun updateBedtimeScheduleJson(json: String) {
                pushedBedtime = BedtimeSchedule.fromJson(json)
            }

            override fun updateWellBeingSettingsJson(json: String) {
                pushedWellbeing = Wellbeing.fromJson(json)
            }

            override fun updateNotificationSettingsJson(json: String) {
                pushedNotificationSettings = NotificationSettings.fromJson(json)
            }
        }

        NativeBackgroundSyncService(context, db).syncOnBootOrUpdate(target)

        assertEquals(setOf("com.youtube"), pushedRestrictions?.keys)
        assertEquals(setOf("com.youtube"), pushedInternetBlocked)
        assertEquals(setOf(1), pushedGroups?.keys)
        assertEquals(true, pushedBedtime?.isScheduleOn)
        assertEquals(600_000L, pushedWellbeing?.allowedShortsTimeMs)
        assertEquals(setOf("com.chat"), pushedNotificationSettings?.batchedApps)
    }

    @Test
    fun runMidnightReset_importsCrashLogsCleansOldHistoryAndBacksUpYesterdayUsage() {
        SharedPrefsHelper.insertCrashLogToPrefs(context, IllegalStateException("Test crash"))
        db.uniqueConfigDao().saveMindfulSettings(MindfulSettingsEntity(usageHistoryWeeks = 1))
        db.uniqueConfigDao().saveNotificationSettings(NotificationSettingsEntity(notificationHistoryWeeks = 1))

        val tz = TimeZone.getTimeZone("UTC")
        val nowMs = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 2, 0, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayStartMs = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 2, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterdayStartMs = todayStartMs - 24L * 60L * 60L * 1000L
        val staleMs = yesterdayStartMs - 10L * 24L * 60L * 60L * 1000L

        db.appUsageDao().upsertAll(
            listOf(
                AppUsageEntity("com.stale", dateMs = staleMs, screenTimeSec = 100),
                AppUsageEntity("com.recent", dateMs = yesterdayStartMs - 24L * 60L * 60L * 1000L, screenTimeSec = 200),
            )
        )
        db.notificationDao().insertAll(
            listOf(
                NotificationEntity(key = "stale", packageName = "com.a", timeStampMs = staleMs),
                NotificationEntity(key = "keep", packageName = "com.a", timeStampMs = yesterdayStartMs),
            )
        )

        val service = NativeBackgroundSyncService(context, db)
        service.runMidnightReset(
            nowMs = nowMs,
            timeZone = tz,
            usageFetcher = { start, end ->
                assertEquals(yesterdayStartMs, start)
                assertEquals(todayStartMs, end)
                listOf(
                    mapOf(
                        "packageName" to "com.youtube",
                        "screenTime" to 420L,
                        "mobileData" to 50L,
                        "wifiData" to 120L,
                    )
                )
            }
        )

        assertEquals(1, db.crashLogDao().fetchAll().size)
        assertEquals("[]", SharedPrefsHelper.getCrashLogsArrayJsonString(context))

        val remainingNotifications = db.notificationDao().fetchInRange(0L, nowMs)
        assertEquals(listOf("keep"), remainingNotifications.map { it.key })

        val yesterdayUsage = db.appUsageDao().fetchByDate(yesterdayStartMs)
        assertEquals(1, yesterdayUsage.size)
        assertEquals("com.youtube", yesterdayUsage.first().packageName)
        assertEquals(420, yesterdayUsage.first().screenTimeSec)
        assertEquals(1, db.appUsageDao().fetchInRange(0L, yesterdayStartMs - 1L).size)
        assertTrue(db.appUsageDao().fetchInRange(0L, staleMs).isEmpty())
    }
}
