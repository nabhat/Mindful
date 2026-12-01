package com.mindful.android.ui.dashboard

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.data.repository.NativeServiceSyncTarget
import com.mindful.android.domain.usage.UsageSortType
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.AppUsageMetrics
import com.mindful.android.models.RestrictionGroup
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DashboardViewModelTest {

    private lateinit var db: MindfulDatabase
    private var lastSyncedRestrictions: Map<String, AppRestriction> = emptyMap()
    private var lastSyncedBlockedApps: Set<String> = emptySet()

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
    fun refresh_aggregatesUsageExcludesExcludedAppsAndAppliesFilterAndLimitUpdates() {
        db.uniqueConfigDao().saveSharedUniqueData(
            SharedUniqueDataEntity(excludedApps = listOf("com.launcher"))
        )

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

        val restrictionsRepo = AppRestrictionsRepository(db.appRestrictionDao(), syncTarget)

        val dataSource = object : DashboardDataSource {
            override fun loadDeviceApps(onResult: (List<AppInfoItem>) -> Unit) {
                onResult(
                    listOf(
                        AppInfoItem("YouTube", "com.youtube", false),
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
                db.uniqueConfigDao().loadSharedUniqueData()?.excludedApps?.toSet() ?: emptySet()
        }

        val vm = DashboardViewModel(
            dataSource = dataSource,
            restrictionsRepository = restrictionsRepo,
            runImmediately = true,
        )

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3000, state.totalUsage.screenTimeSec)
        assertEquals(800, state.totalUsage.totalDataKb)
        assertEquals(420_000L, state.shortsScreenTimeMs)
        assertEquals(listOf("com.instagram", "com.youtube"), state.filteredApps.map { it.packageName })
        assertEquals(9, state.launchCounts["com.instagram"])

        // Filter & sort
        vm.updateSortType(UsageSortType.NETWORK_USAGE)
        assertEquals(listOf("com.youtube", "com.instagram"), vm.uiState.value.filteredApps.map { it.packageName })

        vm.updateSearchQuery("tube")
        assertEquals(listOf("com.youtube"), vm.uiState.value.filteredApps.map { it.packageName })

        // Update single-app limit from UI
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
    }
}
