package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeCrashLogDao
import com.mindful.android.data.local.FakeRestrictionGroupDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.enums.ReminderType
import com.mindful.android.ui.settings.MindfulThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupAndThemeTest {

    @Test
    fun encodeAndDecodeBackup_roundTripsAllEntitiesAndRejectsCorruptJson() {
        val settings = MindfulSettingsEntity(
            themeMode = AppThemeMode.DARK,
            accentColor = "Teal",
            localeCode = "hi",
            useAmoledDark = true,
            isOnboardingDone = true,
        )
        val controls = ParentalControlsEntity(
            protectedAccess = true,
            isInvincibleModeOn = true,
            invincibleWindowTime = 540,
            includeAppsTimer = true,
            includeBedtimeSchedule = true,
        )
        val bedtime = BedtimeScheduleEntity(
            scheduleStartTime = 1380,
            scheduleEndTime = 420,
            scheduleDurationInMins = 480,
            isScheduleOn = true,
            shouldStartDnd = true,
            distractingApps = listOf("com.youtube"),
        )
        val wellbeing = WellbeingEntity(
            allowedShortsTimeSec = 900,
            blockedFeatures = listOf(PlatformFeatures.YOUTUBE_SHORTS),
            blockNsfwSites = true,
            blockedWebsites = listOf("example.com"),
        )
        val notifications = NotificationSettingsEntity(
            recapType = RecapType.ALL_NOTIFICATIONS,
            storeNonBatchedToo = true,
            batchedApps = listOf("com.whatsapp"),
        )
        val shared = SharedUniqueDataEntity(excludedApps = listOf("com.launcher"))
        val restrictions = listOf(
            AppRestrictionEntity(
                appPackage = "com.youtube",
                timerSec = 1800,
                launchLimit = 5,
                activePeriodStart = 540,
                activePeriodEnd = 1020,
                periodDurationInMins = 480,
                canAccessInternet = false,
                reminderType = ReminderType.MODAL_SHEET,
            ),
        )
        val groups = listOf(
            RestrictionGroupEntity(
                id = 2,
                groupName = "Social",
                timerSec = 1200,
                activePeriodStart = 600,
                activePeriodEnd = 1200,
                periodDurationInMins = 600,
                distractingApps = listOf("com.instagram"),
            ),
        )

        val encoded = SettingsBackupCodec.encodeBackup(
            settings = settings,
            controls = controls,
            bedtime = bedtime,
            wellbeing = wellbeing,
            notificationSettings = notifications,
            sharedData = shared,
            appRestrictions = restrictions,
            restrictionGroups = groups,
        )

        val decoded = SettingsBackupCodec.decodeBackup(encoded)
        assertEquals(settings, decoded.settings)
        assertEquals(controls, decoded.controls)
        assertEquals(bedtime, decoded.bedtime)
        assertEquals(wellbeing, decoded.wellbeing)
        assertEquals(notifications, decoded.notificationSettings)
        assertEquals(shared, decoded.sharedData)
        assertEquals(restrictions, decoded.appRestrictions)
        assertEquals(groups, decoded.restrictionGroups)

        assertThrows(IllegalArgumentException::class.java) {
            SettingsBackupCodec.decodeBackup("{not-valid-backup")
        }
    }

    @Test
    fun repositoryExportImportAndReset_managesFullState() {
        val uniqueDao = FakeUniqueConfigDao()
        val crashDao = FakeCrashLogDao()
        val restrictionDao = FakeAppRestrictionDao()
        val groupDao = FakeRestrictionGroupDao()

        val sourceRepo = SettingsRepository(
            uniqueConfigDao = uniqueDao,
            crashLogDao = crashDao,
            pendingCrashLogStore = object : PendingCrashLogStore {
                override fun readCrashLogsJson(): String = "[]"
                override fun clearCrashLogs() {}
            },
            settingsSyncTarget = object : SettingsServiceTarget {
                override fun updateExcludedAppsJson(json: String) {}
                override fun activateEmergencyPause(): Boolean = false
            },
            appRestrictionDao = restrictionDao,
            restrictionGroupDao = groupDao,
        )

        sourceRepo.setAccentColor("Teal")
        sourceRepo.setLocaleCode("es")
        sourceRepo.markOnboardingDone()
        sourceRepo.toggleExcludedApp("com.launcher")
        restrictionDao.upsert(AppRestrictionEntity(appPackage = "com.youtube", timerSec = 1200))
        groupDao.insert(RestrictionGroupEntity(id = 1, groupName = "Video", timerSec = 900))
        crashDao.insertAll(listOf(CrashLogEntity(appVersion = "1.2.0", timeStampMs = 999L, error = "OOM", stackTrace = "trace")))

        val exportedBackup = sourceRepo.exportBackupJson()
        val crashReport = sourceRepo.buildCrashLogsExportJson(mapOf("model" to "SM_E146B"))
        assertTrue(crashReport.contains("SM_E146B"))
        assertTrue(crashReport.contains("OOM"))

        val targetUniqueDao = FakeUniqueConfigDao()
        val targetRestrictionDao = FakeAppRestrictionDao()
        val targetGroupDao = FakeRestrictionGroupDao()
        val targetRepo = SettingsRepository(
            uniqueConfigDao = targetUniqueDao,
            crashLogDao = FakeCrashLogDao(),
            pendingCrashLogStore = object : PendingCrashLogStore {
                override fun readCrashLogsJson(): String = "[]"
                override fun clearCrashLogs() {}
            },
            settingsSyncTarget = object : SettingsServiceTarget {
                override fun updateExcludedAppsJson(json: String) {}
                override fun activateEmergencyPause(): Boolean = false
            },
            appRestrictionDao = targetRestrictionDao,
            restrictionGroupDao = targetGroupDao,
        )

        targetRepo.importBackupJson(exportedBackup)
        assertEquals("Teal", targetRepo.loadSettings().accentColor)
        assertEquals("es", targetRepo.loadSettings().localeCode)
        assertEquals(listOf("com.launcher"), targetRepo.loadExcludedApps())
        assertEquals(1200, targetRestrictionDao.fetchAll().single().timerSec)
        assertEquals("Video", targetGroupDao.fetchAll().single().groupName)

        targetRepo.resetAllData()
        assertEquals("Sky", targetRepo.loadSettings().accentColor)
        assertEquals("en", targetRepo.loadSettings().localeCode)
        assertTrue(targetRepo.loadExcludedApps().isEmpty())
    }

    @Test
    fun themePalette_exposesDistinctSeedColorsWithSkyDefault() {
        assertEquals(0xFF38BDF8L, MindfulThemePalette.seedColorArgb("Sky"))
        assertEquals(0xFF3F51B5L, MindfulThemePalette.seedColorArgb("Indigo"))
        assertEquals(0xFF009688L, MindfulThemePalette.seedColorArgb("Teal"))
        assertEquals(0xFF38BDF8L, MindfulThemePalette.seedColorArgb("UnknownColor"))
        assertFalse(MindfulThemePalette.presets.isEmpty())
    }
}
