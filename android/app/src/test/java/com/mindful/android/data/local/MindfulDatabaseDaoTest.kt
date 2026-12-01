package com.mindful.android.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.FocusModeEntity
import com.mindful.android.data.local.entities.FocusProfileEntity
import com.mindful.android.data.local.entities.FocusSessionEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.ReminderType
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MindfulDatabaseDaoTest {

    private lateinit var db: MindfulDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MindfulDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appRestrictionDao_upsertAndFetchAll() {
        val dao = db.appRestrictionDao()
        val item = AppRestrictionEntity(
            appPackage = "com.instagram.android",
            timerSec = 900,
            launchLimit = 5,
            activePeriodStart = 480,
            activePeriodEnd = 1320,
            periodDurationInMins = 840,
            associatedGroupId = 2,
            canAccessInternet = false,
            reminderType = ReminderType.MODAL_SHEET,
        )
        dao.upsert(item)
        dao.upsert(item.copy(timerSec = 1200))

        val all = dao.fetchAll()
        assertEquals(1, all.size)
        assertEquals(1200, all.first().timerSec)
        assertEquals(ReminderType.MODAL_SHEET, all.first().reminderType)
    }

    @Test
    fun appUsageDao_insertsRangeQueriesAndDeletesBeforeCutoff() {
        val dao = db.appUsageDao()
        dao.upsertAll(
            listOf(
                AppUsageEntity("com.a", dateMs = 1000L, screenTimeSec = 120, mobileDataKb = 10, wifiDataKb = 20),
                AppUsageEntity("com.b", dateMs = 2000L, screenTimeSec = 300, mobileDataKb = 30, wifiDataKb = 40),
                AppUsageEntity("com.a", dateMs = 3000L, screenTimeSec = 180, mobileDataKb = 15, wifiDataKb = 25),
            )
        )

        assertEquals(1, dao.fetchByDate(2000L).size)
        assertEquals(3, dao.fetchInRange(1000L, 3000L).size)
        assertEquals(2, dao.fetchForPackageInRange("com.a", 1000L, 3000L).size)

        dao.deleteBefore(2000L)
        val remaining = dao.fetchInRange(0L, 5000L)
        assertEquals(2, remaining.size)
        assertTrue(remaining.all { it.dateMs >= 2000L })
    }

    @Test
    fun restrictionGroupDao_insertsUpdatesAndDeletes() {
        val dao = db.restrictionGroupDao()
        val id = dao.insert(
            RestrictionGroupEntity(
                groupName = "Social",
                timerSec = 1800,
                distractingApps = listOf("com.ig", "com.x"),
            )
        ).toInt()

        val loaded = dao.fetchById(id)
        assertNotNull(loaded)
        assertEquals("Social", loaded?.groupName)

        dao.update(loaded!!.copy(timerSec = 2400))
        assertEquals(2400, dao.fetchById(id)?.timerSec)

        dao.deleteById(id)
        assertNull(dao.fetchById(id))
    }

    @Test
    fun notificationDao_fetchesUnreadMarksReadSearchesAndCleansOld() {
        val dao = db.notificationDao()
        val now = 100_000_000L
        dao.insertAll(
            listOf(
                NotificationEntity(key = "k1", packageName = "com.chat", timeStampMs = now - 10_000L, title = "Alice", content = "Hello", isRead = false),
                NotificationEntity(key = "k2", packageName = "com.chat", timeStampMs = now - 5_000L, title = "Bob", content = "Meeting", isRead = false),
                NotificationEntity(key = "k3", packageName = "com.old", timeStampMs = now - 25 * 60 * 60 * 1000L, title = "Old", content = "Stale", isRead = false),
                NotificationEntity(key = "k4", packageName = "com.read", timeStampMs = now - 1_000L, title = "Done", content = "Already read", isRead = true),
            )
        )

        val unread24h = dao.fetchUnreadSince(now - 24 * 60 * 60 * 1000L)
        assertEquals(listOf("k2", "k1"), unread24h.map { it.key })

        dao.markAsRead(unread24h.map { it.id })
        assertTrue(dao.fetchUnreadSince(now - 24 * 60 * 60 * 1000L).isEmpty())

        assertEquals(1, dao.search("meet").size)

        dao.deleteBefore(now - 20_000L)
        assertEquals(3, dao.fetchInRange(0L, now).size)

        dao.deleteBefore(now - 6_000L)
        assertEquals(listOf("k4", "k2"), dao.fetchInRange(0L, now).map { it.key })
    }

    @Test
    fun focusDao_handlesProfilesSessionsAndAggregates() {
        val dao = db.focusDao()
        dao.upsertProfile(
            FocusProfileEntity(
                sessionType = SessionType.WORK,
                sessionDurationSec = 1500,
                enforceSession = true,
                shouldStartDnd = true,
                distractingApps = listOf("com.youtube"),
            )
        )
        assertEquals(1500, dao.fetchProfile(SessionType.WORK)?.sessionDurationSec)

        val activeId = dao.insertSession(
            FocusSessionEntity(
                type = SessionType.WORK,
                state = SessionState.ACTIVE,
                startDateTimeMs = 10_000L,
                durationSecs = 1500,
            )
        ).toInt()

        val active = dao.fetchLastActiveSession()
        assertNotNull(active)
        assertEquals(activeId, active?.id)

        dao.updateSession(active!!.copy(state = SessionState.SUCCESSFUL, reflection = "Deep work done"))
        assertNull(dao.fetchLastActiveSession())

        dao.insertSession(
            FocusSessionEntity(
                type = SessionType.STUDY,
                state = SessionState.FAILED,
                startDateTimeMs = 20_000L,
                durationSecs = 300,
            )
        )

        assertEquals(1, dao.countByState(SessionState.SUCCESSFUL))
        assertEquals(1800, dao.sumCompletedDurationSec())
        assertEquals(1500, dao.sumCompletedDurationInRangeSec(5_000L, 15_000L))
    }

    @Test
    fun crashLogDao_insertsFetchesDeletesOlderAndClears() {
        val dao = db.crashLogDao()
        dao.insertAll(
            listOf(
                CrashLogEntity(appVersion = "1.2.0", timeStampMs = 100L, error = "Old", stackTrace = "s1"),
                CrashLogEntity(appVersion = "1.2.0", timeStampMs = 200L, error = "New", stackTrace = "s2"),
            )
        )
        assertEquals(listOf("New", "Old"), dao.fetchAll().map { it.error })

        dao.deleteBefore(150L)
        assertEquals(listOf("New"), dao.fetchAll().map { it.error })

        dao.clearAll()
        assertTrue(dao.fetchAll().isEmpty())
    }

    @Test
    fun uniqueConfigDao_savesAndLoadsAllSevenSingletonConfigs() {
        val dao = db.uniqueConfigDao()

        dao.saveMindfulSettings(MindfulSettingsEntity(username = "Alex", usageHistoryWeeks = 6))
        dao.saveParentalControls(ParentalControlsEntity(protectedAccess = true, isInvincibleModeOn = true))
        dao.saveBedtimeSchedule(BedtimeScheduleEntity(isScheduleOn = true, scheduleStartTime = 1380))
        dao.saveFocusMode(FocusModeEntity(sessionType = SessionType.PROGRAMMING, currentStreak = 4))
        dao.saveWellbeing(WellbeingEntity(blockNsfwSites = true, blockedFeatures = listOf(PlatformFeatures.YOUTUBE_SHORTS)))
        dao.saveSharedUniqueData(SharedUniqueDataEntity(excludedApps = listOf("com.android.settings")))
        dao.saveNotificationSettings(NotificationSettingsEntity(storeNonBatchedToo = true, notificationHistoryWeeks = 3))

        assertEquals("Alex", dao.loadMindfulSettings()?.username)
        assertEquals(6, dao.loadMindfulSettings()?.usageHistoryWeeks)
        assertTrue(dao.loadParentalControls()?.protectedAccess == true)
        assertEquals(1380, dao.loadBedtimeSchedule()?.scheduleStartTime)
        assertEquals(4, dao.loadFocusMode()?.currentStreak)
        assertEquals(listOf(PlatformFeatures.YOUTUBE_SHORTS), dao.loadWellbeing()?.blockedFeatures)
        assertEquals(listOf("com.android.settings"), dao.loadSharedUniqueData()?.excludedApps)
        assertEquals(3, dao.loadNotificationSettings()?.notificationHistoryWeeks)
    }
}
