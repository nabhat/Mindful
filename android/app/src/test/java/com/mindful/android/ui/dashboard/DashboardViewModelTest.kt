package com.mindful.android.ui.dashboard

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.data.repository.NativeServiceSyncTarget
import com.mindful.android.domain.usage.UsageSortType
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.AppUsageMetrics
import com.mindful.android.models.RestrictionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DashboardViewModelTest {

    @Test
    fun refresh_aggregatesUsageExcludesExcludedAppsAndAppliesFilterAndLimitUpdates() {
        val uniqueConfigDao = FakeUniqueConfigDao().apply {
            saveSharedUniqueData(SharedUniqueDataEntity(excludedApps = listOf("com.launcher")))
        }

        var lastSyncedRestrictions: Map<String, AppRestriction> = emptyMap()
        var lastSyncedBlockedApps: Set<String> = emptySet()

        val syncTarget = object : NativeServiceSyncTarget {
            override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {
                lastSyncedRestrictions = restrictions
            }

            override fun updateInternetBlockedApps(blockedApps: Set<String>) {
                lastSyncedBlockedApps = blockedApps
            }

            override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {}
            override fun updateBedtimeScheduleJson(json: String) {}
            override fun updateWellBeingSettingsJson(json: String) {}
            override fun updateNotificationSettingsJson(json: String) {}
        }

        val restrictionsRepo = AppRestrictionsRepository(FakeAppRestrictionDao(), syncTarget)

        val dataSource = object : DashboardDataSource {
            override fun loadDeviceApps(onResult: (List<AppInfoItem>) -> Unit) {
                onResult(
                    listOf(
                        AppInfoItem("YouTube", "com.youtube", false),
                        AppInfoItem("YouTube Duplicate", "com.youtube", false),
                        AppInfoItem("Instagram", "com.instagram", false),
                        AppInfoItem("Launcher", "com.launcher", true),
                    )
                )
            }

            override fun loadTodaysUsage(onResult: (Map<String, AppUsageMetrics>) -> Unit) {
                onResult(
                    mapOf(
                        "com.youtube" to AppUsageMetrics(screenTimeSec = 1200, mobileDataKb = 100, wifiDataKb = 400),
                        "com.instagram" to AppUsageMetrics(screenTimeSec = 1800, mobileDataKb = 250, wifiDataKb = 50),
                        "com.launcher" to AppUsageMetrics(screenTimeSec = 5000, mobileDataKb = 10, wifiDataKb = 10),
                    )
                )
            }

            override fun loadLaunchCounts(): Map<String, Int> = mapOf("com.instagram" to 9)
            override fun loadShortsScreenTimeMs(): Long = 420_000L
            override fun loadExcludedPackages(): Set<String> =
                uniqueConfigDao.loadSharedUniqueData()?.excludedApps?.toSet() ?: emptySet()

            override fun loadPackageUsageHistory(packageName: String, days: Int): List<AppUsageEntity> =
                if (packageName == "com.youtube") {
                    listOf(
                        AppUsageEntity("com.youtube", dateMs = 200L, screenTimeSec = 600, mobileDataKb = 40, wifiDataKb = 80),
                        AppUsageEntity("com.youtube", dateMs = 100L, screenTimeSec = 300, mobileDataKb = 10, wifiDataKb = 20),
                    )
                } else {
                    emptyList()
                }
        }

        val vm = DashboardViewModel(
            dataSource = dataSource,
            restrictionsRepository = restrictionsRepo,
            runImmediately = true,
        )

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.allApps.count { it.packageName == "com.youtube" })
        assertEquals(3000, state.totalUsage.screenTimeSec)
        assertEquals(800, state.totalUsage.totalDataKb)
        assertEquals(420_000L, state.shortsScreenTimeMs)
        assertEquals(listOf("com.instagram", "com.youtube"), state.filteredApps.map { it.packageName })
        assertEquals(9, state.launchCounts["com.instagram"])

        vm.updateSortType(UsageSortType.NETWORK_USAGE)
        assertEquals(listOf("com.youtube", "com.instagram"), vm.uiState.value.filteredApps.map { it.packageName })

        vm.updateSearchQuery("tube")
        assertEquals(listOf("com.youtube"), vm.uiState.value.filteredApps.map { it.packageName })

        vm.saveAppLimits(
            appPackage = "com.youtube",
            timerSec = 900,
            launchLimit = 4,
            reminderType = ReminderType.TOAST,
            canAccessInternet = false,
        )

        assertEquals(900, vm.uiState.value.restrictions["com.youtube"]?.timerSec)
        assertEquals(900, lastSyncedRestrictions["com.youtube"]?.timerSec)
        assertEquals(setOf("com.youtube"), lastSyncedBlockedApps)

        vm.selectAppForDetails("com.youtube")
        assertEquals("com.youtube", vm.uiState.value.selectedAppPackage)
        assertEquals(listOf(100L, 200L), vm.uiState.value.selectedAppHistory.map { it.dateMs })

        vm.saveAppLimits(
            appPackage = "com.youtube",
            timerSec = 900,
            launchLimit = 4,
            reminderType = ReminderType.TOAST,
            canAccessInternet = false,
            activePeriodStart = 540,
            activePeriodEnd = 1020,
        )
        assertEquals(480, vm.uiState.value.restrictions["com.youtube"]?.periodDurationInMins)

        vm.selectAppForDetails(null)
        assertEquals(null, vm.uiState.value.selectedAppPackage)
        assertEquals(emptyList<AppUsageEntity>(), vm.uiState.value.selectedAppHistory)
    }
}
