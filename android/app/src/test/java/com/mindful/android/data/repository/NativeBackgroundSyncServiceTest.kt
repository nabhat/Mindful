package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeAppUsageDao
import com.mindful.android.data.local.FakeCrashLogDao
import com.mindful.android.data.local.FakeNotificationDao
import com.mindful.android.data.local.FakeRestrictionGroupDao
import com.mindful.android.data.local.FakeUniqueConfigDao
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
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.BedtimeSchedule
import com.mindful.android.models.NotificationSettings
import com.mindful.android.models.RestrictionGroup
import com.mindful.android.models.Wellbeing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NativeBackgroundSyncServiceTest {

    private lateinit var appRestrictionDao: FakeAppRestrictionDao
    private lateinit var appUsageDao: FakeAppUsageDao
    private lateinit var restrictionGroupDao: FakeRestrictionGroupDao
    private lateinit var notificationDao: FakeNotificationDao
    private lateinit var crashLogDao: FakeCrashLogDao
    private lateinit var uniqueConfigDao: FakeUniqueConfigDao
    private var crashLogsJson = "[]"

    private lateinit var service: NativeBackgroundSyncService

    @Before
    fun setUp() {
        appRestrictionDao = FakeAppRestrictionDao()
        appUsageDao = FakeAppUsageDao()
        restrictionGroupDao = FakeRestrictionGroupDao()
        notificationDao = FakeNotificationDao()
        crashLogDao = FakeCrashLogDao()
        uniqueConfigDao = FakeUniqueConfigDao()
        crashLogsJson = "[]"

        service = NativeBackgroundSyncService(
            appRestrictionDao = appRestrictionDao,
            appUsageDao = appUsageDao,
            restrictionGroupDao = restrictionGroupDao,
            notificationDao = notificationDao,
            crashLogDao = crashLogDao,
            uniqueConfigDao = uniqueConfigDao,
            pendingCrashLogStore = object : PendingCrashLogStore {
                override fun readCrashLogsJson(): String = crashLogsJson
                override fun clearCrashLogs() {
                    crashLogsJson = "[]"
                }
            },
        )
    }

    @Test
    fun syncOnBootOrUpdate_loadsConfigsPartitionsRestrictionsAndPushesToServices() {
        appRestrictionDao.upsert(
            AppRestrictionEntity(
                appPackage = "com.youtube",
                timerSec = 900,
                canAccessInternet = false,
                reminderType = ReminderType.NOTIFICATION,
            )
        )
        appRestrictionDao.upsert(
            AppRestrictionEntity(
                appPackage = "com.unused",
                timerSec = 0,
                canAccessInternet = true,
            )
        )
        restrictionGroupDao.insert(
            RestrictionGroupEntity(id = 1, groupName = "Social", timerSec = 1800, distractingApps = listOf("com.ig"))
        )
        uniqueConfigDao.saveBedtimeSchedule(
            BedtimeScheduleEntity(isScheduleOn = true, shouldStartDnd = true, scheduleStartTime = 1350)
        )
        uniqueConfigDao.saveWellbeing(
            WellbeingEntity(
                allowedShortsTimeSec = 600,
                blockedFeatures = listOf(PlatformFeatures.YOUTUBE_SHORTS),
                blockNsfwSites = true,
            )
        )
        uniqueConfigDao.saveNotificationSettings(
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

        service.syncOnBootOrUpdate(target)

        assertEquals(setOf("com.youtube"), pushedRestrictions?.keys)
        assertEquals(setOf("com.youtube"), pushedInternetBlocked)
        assertEquals(setOf(1), pushedGroups?.keys)
        assertEquals(true, pushedBedtime?.isScheduleOn)
        assertEquals(600_000L, pushedWellbeing?.allowedShortsTimeMs)
        assertEquals(setOf("com.chat"), pushedNotificationSettings?.batchedApps)
    }

    @Test
    fun runMidnightReset_importsCrashLogsCleansOldHistoryAndBacksUpYesterdayUsage() {
        crashLogsJson = """[{"appVersion":"1.2.0","timeStamp":1700000000000,"error":"Test crash","stackTrace":"trace"}]"""
        uniqueConfigDao.saveMindfulSettings(MindfulSettingsEntity(usageHistoryWeeks = 1))
        uniqueConfigDao.saveNotificationSettings(NotificationSettingsEntity(notificationHistoryWeeks = 1))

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

        appUsageDao.upsertAll(
            listOf(
                AppUsageEntity("com.stale", dateMs = staleMs, screenTimeSec = 100),
                AppUsageEntity("com.recent", dateMs = yesterdayStartMs - 24L * 60L * 60L * 1000L, screenTimeSec = 200),
            )
        )
        notificationDao.insertAll(
            listOf(
                NotificationEntity(key = "stale", packageName = "com.a", timeStampMs = staleMs),
                NotificationEntity(key = "keep", packageName = "com.a", timeStampMs = yesterdayStartMs),
            )
        )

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
            },
        )

        assertEquals(1, crashLogDao.fetchAll().size)
        assertEquals("[]", crashLogsJson)

        val remainingNotifications = notificationDao.fetchInRange(0L, nowMs)
        assertEquals(listOf("keep"), remainingNotifications.map { it.key })

        val yesterdayUsage = appUsageDao.fetchByDate(yesterdayStartMs)
        assertEquals(1, yesterdayUsage.size)
        assertEquals("com.youtube", yesterdayUsage.first().packageName)
        assertEquals(420, yesterdayUsage.first().screenTimeSec)
        assertEquals(1, appUsageDao.fetchInRange(0L, yesterdayStartMs - 1L).size)
        assertTrue(appUsageDao.fetchInRange(0L, staleMs).isEmpty())
    }
}
