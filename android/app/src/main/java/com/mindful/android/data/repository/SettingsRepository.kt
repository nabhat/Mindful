package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.CrashLogDao
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import org.json.JSONArray
import java.util.Calendar
import java.util.TimeZone

interface SettingsServiceTarget {
    fun updateExcludedAppsJson(json: String)
    fun activateEmergencyPause(): Boolean
}

class ControllerSettingsServiceTarget(
    private val controller: MindfulCoreController,
) : SettingsServiceTarget {
    override fun updateExcludedAppsJson(json: String) =
        controller.updateExcludedApps(json)

    override fun activateEmergencyPause(): Boolean =
        controller.activateEmergencyPause()
}

/**
 * Manages app theme/general preferences, excluded apps, emergency passes, and crash logs.
 */
class SettingsRepository(
    private val uniqueConfigDao: UniqueConfigDao,
    private val crashLogDao: CrashLogDao,
    private val pendingCrashLogStore: PendingCrashLogStore,
    private val settingsSyncTarget: SettingsServiceTarget,
) {
    companion object {
        const val DAILY_EMERGENCY_PASSES = 3
    }

    fun loadSettings(): MindfulSettingsEntity =
        uniqueConfigDao.loadMindfulSettings() ?: MindfulSettingsEntity()

    fun setThemeMode(mode: AppThemeMode): MindfulSettingsEntity =
        saveSettings(loadSettings().copy(themeMode = mode))

    fun toggleAmoledDark(): MindfulSettingsEntity =
        saveSettings(loadSettings().let { it.copy(useAmoledDark = !it.useAmoledDark) })

    fun toggleDynamicColors(): MindfulSettingsEntity =
        saveSettings(loadSettings().let { it.copy(useDynamicColors = !it.useDynamicColors) })

    fun setDefaultHomeTab(tab: DefaultHomeTab): MindfulSettingsEntity =
        saveSettings(loadSettings().copy(defaultHomeTab = tab))

    fun setUsageHistoryWeeks(weeks: Int): MindfulSettingsEntity =
        saveSettings(loadSettings().copy(usageHistoryWeeks = weeks.coerceAtLeast(1)))

    fun markOnboardingDone(): MindfulSettingsEntity =
        saveSettings(loadSettings().copy(isOnboardingDone = true))

    fun loadExcludedApps(): List<String> =
        uniqueConfigDao.loadSharedUniqueData()?.excludedApps ?: emptyList()

    fun toggleExcludedApp(packageName: String): List<String> {
        val current = uniqueConfigDao.loadSharedUniqueData() ?: SharedUniqueDataEntity()
        val next = if (packageName in current.excludedApps) {
            current.excludedApps.filterNot { it == packageName }
        } else {
            current.excludedApps + packageName
        }
        uniqueConfigDao.saveSharedUniqueData(current.copy(excludedApps = next))
        settingsSyncTarget.updateExcludedAppsJson(JSONArray(next).toString())
        return next
    }

    fun getRemainingEmergencyPasses(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        val current = loadSettings()
        val todayMidnightMs = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return if (current.lastEmergencyUsedMs < todayMidnightMs &&
            current.leftEmergencyPasses != DAILY_EMERGENCY_PASSES
        ) {
            saveSettings(current.copy(leftEmergencyPasses = DAILY_EMERGENCY_PASSES)).leftEmergencyPasses
        } else {
            current.leftEmergencyPasses
        }
    }

    fun useEmergencyPass(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val remaining = getRemainingEmergencyPasses(nowMs, timeZone)
        if (remaining <= 0) return false

        val activated = settingsSyncTarget.activateEmergencyPause()
        if (!activated) return false

        val updated = loadSettings().copy(
            leftEmergencyPasses = remaining - 1,
            lastEmergencyUsedMs = nowMs,
        )
        saveSettings(updated)
        return true
    }

    fun loadCrashLogs(): List<CrashLogEntity> {
        importPendingCrashLogs()
        return crashLogDao.fetchAll()
    }

    fun clearCrashLogs() {
        crashLogDao.clearAll()
        pendingCrashLogStore.clearCrashLogs()
    }

    private fun importPendingCrashLogs() {
        val rawJson = pendingCrashLogStore.readCrashLogsJson()
        val parsed = runCatching { JSONArray(rawJson) }.getOrNull() ?: return
        if (parsed.length() == 0) return

        val logs = (0 until parsed.length()).mapNotNull { idx ->
            val obj = parsed.optJSONObject(idx) ?: return@mapNotNull null
            CrashLogEntity(
                appVersion = obj.optString("appVersion", ""),
                timeStampMs = obj.optLong("timeStamp", 0L),
                error = obj.optString("error", ""),
                stackTrace = obj.optString("stackTrace", ""),
            )
        }
        if (logs.isNotEmpty()) {
            crashLogDao.insertAll(logs)
            pendingCrashLogStore.clearCrashLogs()
        }
    }

    private fun saveSettings(entity: MindfulSettingsEntity): MindfulSettingsEntity {
        uniqueConfigDao.saveMindfulSettings(entity)
        return entity
    }
}
