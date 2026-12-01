package com.mindful.android.domain.parental

import com.mindful.android.AppConstants
import com.mindful.android.core.RestrictionSyncPlanner
import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.data.repository.NativeServiceSyncTarget
import com.mindful.android.data.repository.ParentalControlsRepository
import com.mindful.android.data.repository.SettingsBackupCodec
import com.mindful.android.data.repository.WellbeingRepository
import com.mindful.android.data.repository.WellbeingServiceTarget
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HardBlockPolicyTest {

    private val baseNowMs = 1_700_000_000_000L

    @Test
    fun appHardBlock_blocksOutrightForXDaysCannotShortenEarlyAndSyncsWithoutTimer() {
        var syncedRestrictions: Map<String, AppRestriction> = emptyMap()
        val syncTarget = object : NativeServiceSyncTarget {
            override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {
                syncedRestrictions = restrictions
            }
            override fun updateInternetBlockedApps(blockedApps: Set<String>) {}
            override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {}
            override fun updateBedtimeScheduleJson(json: String) {}
            override fun updateWellBeingSettingsJson(json: String) {}
            override fun updateNotificationSettingsJson(json: String) {}
        }
        val repo = AppRestrictionsRepository(FakeAppRestrictionDao(), syncTarget)

        // Lock YouTube outright for 5 days
        val locked = repo.setAppHardBlockDays("com.youtube", days = 5, nowMs = baseNowMs)
        val expectedUntil = baseNowMs + 5 * AppConstants.ONE_DAY_IN_MS
        assertEquals(expectedUntil, locked.hardBlockUntilMs)
        assertTrue(HardBlockPolicy.isActive(locked.hardBlockUntilMs, baseNowMs))

        // Sync planner includes app even though timerSec == 0 and launchLimit == 0
        val partitioned = RestrictionSyncPlanner.partitionRestrictions(
            listOf(locked.toSyncRecord()),
            nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS,
        )
        assertEquals(1, partitioned.activeRestrictions.size)
        assertEquals(expectedUntil, syncedRestrictions["com.youtube"]?.hardBlockUntilMs)

        // Attempting to shorten or clear hard block early (e.g., 0 or 2 days) must keep 5-day expiry
        val attemptedClear = repo.setAppHardBlockDays(
            "com.youtube",
            days = 0,
            nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS,
        )
        assertEquals(expectedUntil, attemptedClear.hardBlockUntilMs)

        val attemptedShorten = repo.setAppHardBlockDays(
            "com.youtube",
            days = 2,
            nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS,
        )
        assertEquals(expectedUntil, attemptedShorten.hardBlockUntilMs)

        // Extending to 10 days from day 1 moves expiry later
        val extended = repo.setAppHardBlockDays(
            "com.youtube",
            days = 10,
            nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS,
        )
        assertEquals(baseNowMs + 11 * AppConstants.ONE_DAY_IN_MS, extended.hardBlockUntilMs)

        // Other apps remain completely editable
        val otherApp = repo.updateAppTimer("com.notes", 600)
        assertEquals(0L, otherApp.hardBlockUntilMs)
        assertEquals(600, otherApp.timerSec)
    }

    @Test
    fun websiteHardBlock_preventsRemovingLockedHostOnlyWhileAllowingOtherSites() {
        val uniqueDao = FakeUniqueConfigDao()
        val repo = WellbeingRepository(
            uniqueConfigDao = uniqueDao,
            serviceTarget = object : WellbeingServiceTarget {
                override fun updateWellBeingSettingsJson(json: String) {}
            },
        )

        val addedLocked = repo.addBlockedWebsite(
            rawInput = "https://www.reddit.com/r/all",
            hardBlockDays = 7,
            nowMs = baseNowMs,
        )
        assertEquals("reddit.com", addedLocked)
        assertNotNull(repo.addBlockedWebsite("news.ycombinator.com", hardBlockDays = 0, nowMs = baseNowMs))

        // Locked host cannot be removed before expiry
        val afterAttempt = repo.removeBlockedWebsite("reddit.com", nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS)
        assertTrue("reddit.com" in afterAttempt.blockedWebsites)

        // Un-locked host CAN still be removed normally
        val afterUnLockedRemoved = repo.removeBlockedWebsite("news.ycombinator.com", nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS)
        assertFalse("news.ycombinator.com" in afterUnLockedRemoved.blockedWebsites)
        assertTrue("reddit.com" in afterUnLockedRemoved.blockedWebsites)

        // After 7 days elapse, locked host becomes removable again
        val afterExpiry = repo.removeBlockedWebsite(
            "reddit.com",
            nowMs = baseNowMs + 7 * AppConstants.ONE_DAY_IN_MS + 1_000L,
        )
        assertFalse("reddit.com" in afterExpiry.blockedWebsites)

        // NSFW hard block prevents toggling OFF until expiry
        repo.lockNsfwSitesForDays(days = 3, nowMs = baseNowMs)
        val stillOn = repo.toggleBlockNsfwSites(nowMs = baseNowMs + AppConstants.ONE_DAY_IN_MS)
        assertTrue(stillOn.blockNsfwSites)
    }

    @Test
    fun selectiveSettingHardLock_locksOnlyChosenSettingWithoutGlobalLock() {
        val uniqueDao = FakeUniqueConfigDao()
        val controlsRepo = ParentalControlsRepository(uniqueDao)

        val locked = controlsRepo.lockSettingForDays(
            setting = HardLockedSetting.WEBSITE_BLOCKING,
            days = 7,
            nowMs = baseNowMs,
        )

        assertTrue(HardBlockPolicy.isSettingLocked(locked, HardLockedSetting.WEBSITE_BLOCKING, baseNowMs + 1000L))
        assertFalse(HardBlockPolicy.isSettingLocked(locked, HardLockedSetting.BEDTIME_SCHEDULE, baseNowMs + 1000L))
        assertFalse(HardBlockPolicy.isSettingLocked(locked, HardLockedSetting.APP_TIMERS, baseNowMs + 1000L))

        // Global Invincible mode is OFF, yet Shorts hard lock specifically locks Shorts edits
        val controlsWithShortsLock = controlsRepo.lockSettingForDays(
            setting = HardLockedSetting.SHORTS_BLOCKING,
            days = 3,
            nowMs = baseNowMs,
        )
        val activeShorts = WellbeingEntity(
            allowedShortsTimeSec = 600,
            blockedFeatures = listOf(PlatformFeatures.YOUTUBE_SHORTS),
        )
        assertTrue(
            InvincibleLockPolicy.isShortsTimerLocked(
                wellbeing = activeShorts,
                controls = controlsWithShortsLock,
                nowMs = baseNowMs + 1000L,
            ),
        )

        // Backup codec round-trips all hard block timestamps cleanly
        val backup = SettingsBackupCodec.encodeBackup(
            settings = com.mindful.android.data.local.entities.MindfulSettingsEntity(),
            controls = controlsWithShortsLock,
            bedtime = com.mindful.android.data.local.entities.BedtimeScheduleEntity(),
            wellbeing = WellbeingEntity(
                blockedWebsites = listOf("reddit.com"),
                siteHardBlockUntilMs = mapOf("reddit.com" to baseNowMs + 50_000L),
                nsfwHardBlockUntilMs = baseNowMs + 90_000L,
            ),
            notificationSettings = com.mindful.android.data.local.entities.NotificationSettingsEntity(),
            sharedData = com.mindful.android.data.local.entities.SharedUniqueDataEntity(),
            appRestrictions = listOf(
                AppRestrictionEntity(
                    appPackage = "com.youtube",
                    hardBlockUntilMs = baseNowMs + 120_000L,
                    reminderType = ReminderType.TOAST,
                ),
            ),
            restrictionGroups = emptyList(),
        )
        val restored = SettingsBackupCodec.decodeBackup(backup)
        assertEquals(baseNowMs + 120_000L, restored.appRestrictions.single().hardBlockUntilMs)
        assertEquals(baseNowMs + 50_000L, restored.wellbeing.siteHardBlockUntilMs["reddit.com"])
        assertEquals(baseNowMs + 90_000L, restored.wellbeing.nsfwHardBlockUntilMs)
        assertEquals(
            baseNowMs + 7 * AppConstants.ONE_DAY_IN_MS,
            restored.controls.hardLockedSettings[HardLockedSetting.WEBSITE_BLOCKING.key],
        )
    }

    @Test
    fun tamperProtectionPolicy_neverBlocksSettingsJustForGrantingAdmin() {
        val uniqueDao = FakeUniqueConfigDao()
        val controlsRepo = ParentalControlsRepository(uniqueDao)

        // Default controls even when Device Admin is granted must NOT block system settings
        val defaults = controlsRepo.loadControls()
        assertFalse(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = defaults,
                nowTodMinutes = 800,
                nowMs = baseNowMs,
            ),
        )

        // Explicitly enabling Settings Uninstall Protection blocks outside 10m uninstall window, allows inside
        val withUninstallProtection = controlsRepo.toggleBlockUninstallInSettings()
        assertTrue(withUninstallProtection.blockUninstallInSettings)
        assertTrue(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = withUninstallProtection,
                nowTodMinutes = 800,
                nowMs = baseNowMs,
            ),
        )
        assertFalse(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = withUninstallProtection.copy(uninstallWindowTime = 795),
                nowTodMinutes = 800,
                nowMs = baseNowMs,
            ),
        )

        // Turning off Uninstall Protection when PARENTAL_CONTROLS isn't hard-locked succeeds
        val disabled = controlsRepo.toggleBlockUninstallInSettings()
        assertFalse(disabled.blockUninstallInSettings)

        // Locking PARENTAL_CONTROLS for 3 days blocks turning off Uninstall Protection and blocks settings
        val enabledAgain = controlsRepo.toggleBlockUninstallInSettings()
        val hardLocked = controlsRepo.lockSettingForDays(HardLockedSetting.PARENTAL_CONTROLS, 3, nowMs = baseNowMs)
        assertTrue(hardLocked.blockUninstallInSettings)
        assertTrue(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = hardLocked,
                nowTodMinutes = hardLocked.uninstallWindowTime,
                nowMs = baseNowMs + 1000L,
            ),
        )
        val attemptedTurnOff = controlsRepo.toggleBlockUninstallInSettings(nowMs = baseNowMs + 1000L)
        assertTrue(attemptedTurnOff.blockUninstallInSettings)
    }

    @Test
    fun activeHardBlock_automaticallyLocksUninstallAndAdminUntilExpiry() {
        val emptyControls = ParentalControlsEntity(blockUninstallInSettings = false)
        val emptyWellbeing = WellbeingEntity()
        val noHardBlockApps = listOf(AppRestrictionEntity(appPackage = "com.youtube", timerSec = 600))

        assertFalse(
            HardBlockPolicy.hasAnyActiveHardBlock(
                controls = emptyControls,
                wellbeing = emptyWellbeing,
                restrictions = noHardBlockApps,
                nowMs = baseNowMs,
            ),
        )
        assertTrue(HardBlockPolicy.canDisableDeviceAdmin(emptyControls, hasActiveHardBlock = false, nowMs = baseNowMs))

        // 1) App X-day hard block triggers active hard-block state -> locks Admin & Settings uninstall
        val appBlocked = listOf(
            AppRestrictionEntity(
                appPackage = "com.instagram",
                hardBlockUntilMs = baseNowMs + 3 * AppConstants.ONE_DAY_IN_MS,
            ),
        )
        assertTrue(
            HardBlockPolicy.hasAnyActiveHardBlock(
                controls = emptyControls,
                wellbeing = emptyWellbeing,
                restrictions = appBlocked,
                nowMs = baseNowMs + 1000L,
            ),
        )
        assertEquals(
            baseNowMs + 3 * AppConstants.ONE_DAY_IN_MS,
            HardBlockPolicy.computeMaxHardBlockUntilMs(emptyControls, emptyWellbeing, appBlocked),
        )
        assertFalse(HardBlockPolicy.canDisableDeviceAdmin(emptyControls, hasActiveHardBlock = true, nowMs = baseNowMs + 1000L))
        assertTrue(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = emptyControls,
                nowTodMinutes = 800,
                nowMs = baseNowMs + 1000L,
                hasActiveHardBlock = true,
            ),
        )

        // 2) Website hard block also triggers active hard-block state
        val siteLockedWellbeing = WellbeingEntity(
            blockedWebsites = listOf("reddit.com"),
            siteHardBlockUntilMs = mapOf("reddit.com" to baseNowMs + 5 * AppConstants.ONE_DAY_IN_MS),
        )
        assertTrue(
            HardBlockPolicy.hasAnyActiveHardBlock(
                controls = emptyControls,
                wellbeing = siteLockedWellbeing,
                restrictions = emptyList(),
                nowMs = baseNowMs + 1000L,
            ),
        )

        // 3) Once expired, uninstall & Admin deactivation unlock automatically
        assertFalse(
            HardBlockPolicy.hasAnyActiveHardBlock(
                controls = emptyControls,
                wellbeing = siteLockedWellbeing,
                restrictions = appBlocked,
                nowMs = baseNowMs + 5 * AppConstants.ONE_DAY_IN_MS + 1L,
            ),
        )
        assertFalse(
            HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = emptyControls,
                nowTodMinutes = 800,
                nowMs = baseNowMs + 5 * AppConstants.ONE_DAY_IN_MS + 1L,
                hasActiveHardBlock = false,
            ),
        )
    }

    @Test
    fun guardedAppsCount_includesActiveHardBlocksAlongsideTimersAndVpn() {
        val restrictions = listOf(
            AppRestrictionEntity(
                appPackage = "com.instagram.android",
                hardBlockUntilMs = baseNowMs + 3 * AppConstants.ONE_DAY_IN_MS,
            ),
            AppRestrictionEntity(
                appPackage = "com.youtube",
                timerSec = 1800,
            ),
            AppRestrictionEntity(
                appPackage = "com.expired.hardblock",
                hardBlockUntilMs = baseNowMs - 1_000L,
            ),
            AppRestrictionEntity(
                appPackage = "com.unguarded.app",
            ),
        )

        assertTrue(HardBlockPolicy.isAppGuarded(restrictions[0], baseNowMs))
        assertTrue(HardBlockPolicy.isAppGuarded(restrictions[1], baseNowMs))
        assertFalse(HardBlockPolicy.isAppGuarded(restrictions[2], baseNowMs))
        assertFalse(HardBlockPolicy.isAppGuarded(restrictions[3], baseNowMs))
        assertEquals(2, HardBlockPolicy.countGuardedApps(restrictions, baseNowMs))
    }

    @Test
    fun summarizeActiveGuards_aggregatesAppWebsiteNsfwAndSettingLocks() {
        val controls = ParentalControlsEntity(
            hardLockedSettings = mapOf(
                HardLockedSetting.WEBSITE_BLOCKING.name to baseNowMs + 2 * AppConstants.ONE_DAY_IN_MS,
                HardLockedSetting.BEDTIME_SCHEDULE.name to baseNowMs - 500L, // expired
            ),
        )
        val wellbeing = WellbeingEntity(
            blockedWebsites = listOf("reddit.com", "news.ycombinator.com"),
            siteHardBlockUntilMs = mapOf("reddit.com" to baseNowMs + 4 * AppConstants.ONE_DAY_IN_MS),
            blockNsfwSites = true,
            nsfwHardBlockUntilMs = baseNowMs + 3 * AppConstants.ONE_DAY_IN_MS,
        )
        val restrictions = listOf(
            AppRestrictionEntity(
                appPackage = "com.instagram",
                hardBlockUntilMs = baseNowMs + AppConstants.ONE_DAY_IN_MS,
            ),
            AppRestrictionEntity(appPackage = "com.youtube", timerSec = 900),
        )

        val summary = HardBlockPolicy.summarizeActiveGuards(controls, wellbeing, restrictions, baseNowMs)
        assertEquals(2, summary.guardedAppsCount)
        assertEquals(1, summary.appHardBlockCount)
        assertEquals(1, summary.siteHardBlockCount)
        assertEquals(2, summary.blockedWebsitesCount)
        assertTrue(summary.nsfwHardLocked)
        assertEquals(1, summary.lockedSettingsCount)
        // 2 guarded apps + 2 blocked websites + 1 NSFW guard + 1 locked setting = 6
        assertEquals(6, summary.totalGuards)
        // 1 app hard block + 1 site hard block + 1 NSFW hard lock + 1 locked setting = 4
        assertEquals(4, summary.totalHardLocks)
    }
}
