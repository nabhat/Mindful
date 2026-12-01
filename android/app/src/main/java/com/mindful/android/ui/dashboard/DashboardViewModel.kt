package com.mindful.android.ui.dashboard

import android.util.Base64
import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.domain.usage.AppUsageFilter
import com.mindful.android.domain.usage.UsageSortType
import com.mindful.android.enums.ReminderType
import com.mindful.android.helpers.usages.AppsUsageHelper
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar
import java.util.concurrent.Executors

interface DashboardDataSource {
    fun loadDeviceApps(onResult: (List<AppInfoItem>) -> Unit)
    fun loadTodaysUsage(onResult: (Map<String, AppUsageMetrics>) -> Unit)
    fun loadLaunchCounts(): Map<String, Int>
    fun loadShortsScreenTimeMs(): Long
    fun loadExcludedPackages(): Set<String>
    fun loadPackageUsageHistory(packageName: String, days: Int = 7): List<AppUsageEntity> = emptyList()
}

class ControllerDashboardDataSource(
    private val controller: MindfulCoreController,
    private val database: MindfulDatabase,
) : DashboardDataSource {

    override fun loadDeviceApps(onResult: (List<AppInfoItem>) -> Unit) {
        controller.getDeviceAppsInfo { raw ->
            @Suppress("UNCHECKED_CAST")
            val entries = raw as? List<Map<String, Any>> ?: emptyList()
            val items = entries.mapNotNull { map ->
                val pkg = map["packageName"] as? String ?: return@mapNotNull null
                val name = map["appName"] as? String ?: pkg
                val isImpSysApp = map["isImpSysApp"] as? Boolean ?: false
                val iconB64 = map["appIcon"] as? String
                val iconBytes = iconB64?.takeIf { it.isNotEmpty() }?.let {
                    runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()
                }
                AppInfoItem(
                    name = name,
                    packageName = pkg,
                    isImpSysApp = isImpSysApp,
                    iconBytes = iconBytes,
                )
            }
            onResult(items.distinctBy { it.packageName })
        }
    }

    override fun loadTodaysUsage(onResult: (Map<String, AppUsageMetrics>) -> Unit) {
        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        controller.getAppsUsageForInterval(startOfDay, now) { rawList ->
            val result = HashMap<String, AppUsageMetrics>()
            for (entry in rawList) {
                val pkg = entry[AppsUsageHelper.KEY_PACKAGE_NAME] as? String ?: continue
                val screenSec = (entry[AppsUsageHelper.KEY_SCREEN_TIME] as? Number)?.toInt() ?: 0
                val mobileKb = (entry[AppsUsageHelper.KEY_MOBILE_DATA] as? Number)?.toInt() ?: 0
                val wifiKb = (entry[AppsUsageHelper.KEY_WIFI_DATA] as? Number)?.toInt() ?: 0
                result[pkg] = AppUsageMetrics(
                    screenTimeSec = screenSec,
                    mobileDataKb = mobileKb,
                    wifiDataKb = wifiKb,
                )
            }
            onResult(result)
        }
    }

    override fun loadLaunchCounts(): Map<String, Int> = controller.getAppsLaunchCount()

    override fun loadShortsScreenTimeMs(): Long = controller.getShortsScreenTimeMs()

    override fun loadExcludedPackages(): Set<String> =
        database.uniqueConfigDao().loadSharedUniqueData()?.excludedApps?.toSet() ?: emptySet()

    override fun loadPackageUsageHistory(packageName: String, days: Int): List<AppUsageEntity> {
        val endMs = System.currentTimeMillis()
        val startMs = Calendar.getInstance().apply {
            timeInMillis = endMs
            add(Calendar.DAY_OF_YEAR, -(days - 1).coerceAtLeast(0))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return database.appUsageDao().fetchForPackageInRange(packageName, startMs, endMs)
            .sortedBy { it.dateMs }
    }
}

data class DashboardUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppInfoItem> = emptyList(),
    val filteredApps: List<AppInfoItem> = emptyList(),
    val usagesByPackage: Map<String, AppUsageMetrics> = emptyMap(),
    val totalUsage: AppUsageMetrics = AppUsageMetrics(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val shortsScreenTimeMs: Long = 0L,
    val restrictions: Map<String, AppRestrictionEntity> = emptyMap(),
    val selectedAppPackage: String? = null,
    val selectedAppHistory: List<AppUsageEntity> = emptyList(),
    val searchQuery: String = "",
    val sortType: UsageSortType = UsageSortType.SCREEN_USAGE,
    val includeUnused: Boolean = false,
)

class DashboardViewModel(
    private val dataSource: DashboardDataSource,
    private val restrictionsRepository: AppRestrictionsRepository,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        execute {
            val excluded = dataSource.loadExcludedPackages()
            val restrictions = restrictionsRepository.getAllRestrictions()
            val launchCounts = dataSource.loadLaunchCounts()
            val shortsMs = dataSource.loadShortsScreenTimeMs()

            dataSource.loadDeviceApps { rawApps ->
                val apps = rawApps.distinctBy { it.packageName }
                dataSource.loadTodaysUsage { rawUsages ->
                    val filteredUsages = rawUsages.filterKeys { it !in excluded }
                    val total = AppUsageFilter.aggregateUsage(filteredUsages)
                    val current = _uiState.value
                    val filtered = AppUsageFilter.filterAndSort(
                        apps = apps,
                        usages = filteredUsages,
                        sortType = current.sortType,
                        includeUnused = current.includeUnused,
                        query = current.searchQuery,
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            allApps = apps,
                            filteredApps = filtered,
                            usagesByPackage = filteredUsages,
                            totalUsage = total,
                            launchCounts = launchCounts,
                            shortsScreenTimeMs = shortsMs,
                            restrictions = restrictions,
                        )
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredApps = AppUsageFilter.filterAndSort(
                    apps = current.allApps,
                    usages = current.usagesByPackage,
                    sortType = current.sortType,
                    includeUnused = current.includeUnused,
                    query = query,
                ),
            )
        }
    }

    fun updateSortType(sortType: UsageSortType) {
        _uiState.update { current ->
            current.copy(
                sortType = sortType,
                filteredApps = AppUsageFilter.filterAndSort(
                    apps = current.allApps,
                    usages = current.usagesByPackage,
                    sortType = sortType,
                    includeUnused = current.includeUnused,
                    query = current.searchQuery,
                ),
            )
        }
    }

    fun toggleIncludeUnused() {
        _uiState.update { current ->
            val nextInclude = !current.includeUnused
            current.copy(
                includeUnused = nextInclude,
                filteredApps = AppUsageFilter.filterAndSort(
                    apps = current.allApps,
                    usages = current.usagesByPackage,
                    sortType = current.sortType,
                    includeUnused = nextInclude,
                    query = current.searchQuery,
                ),
            )
        }
    }

    fun selectAppForDetails(packageName: String?) {
        if (packageName.isNullOrBlank()) {
            _uiState.update { it.copy(selectedAppPackage = null, selectedAppHistory = emptyList()) }
            return
        }
        _uiState.update { it.copy(selectedAppPackage = packageName) }
        execute {
            val history = dataSource.loadPackageUsageHistory(packageName, days = 7)
                .sortedBy { it.dateMs }
            _uiState.update { current ->
                if (current.selectedAppPackage == packageName) {
                    current.copy(selectedAppHistory = history)
                } else {
                    current
                }
            }
        }
    }

    fun saveAppLimits(
        appPackage: String,
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
        activePeriodStart: Int? = null,
        activePeriodEnd: Int? = null,
    ) {
        execute {
            val saved = restrictionsRepository.saveLimits(
                appPackage = appPackage,
                timerSec = timerSec,
                launchLimit = launchLimit,
                reminderType = reminderType,
                canAccessInternet = canAccessInternet,
                activePeriodStart = activePeriodStart,
                activePeriodEnd = activePeriodEnd,
            )
            _uiState.update { current ->
                current.copy(
                    restrictions = current.restrictions + (appPackage to saved),
                )
            }
        }
    }

    fun setAppHardBlockDays(appPackage: String, days: Int) {
        execute {
            val saved = restrictionsRepository.setAppHardBlockDays(appPackage, days)
            _uiState.update { current ->
                current.copy(
                    restrictions = current.restrictions + (appPackage to saved),
                )
            }
        }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) {
            block()
        } else {
            ioExecutor.execute(block)
        }
    }
}
